package com.sunvisuals;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sunvisuals.core.VisualConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.util.math.MathHelper;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class SunMediaTracker {

    private static volatile String currentTitle = "";
    private static volatile String currentArtist = "";
    private static volatile boolean isPlaying = false;
    private static volatile String lastFetchedTrackKey = "";

    private static final List<LyricLine> CURRENT_LYRICS = new ArrayList<>();
    private static volatile long trackStartEstimateMs = System.currentTimeMillis();
    private static boolean trackerStarted = false;

    private record LyricLine(long timeMs, String text) {}

    public static void init() {
        if (trackerStarted) return;
        trackerStarted = true;

        ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "SunVisuals-MediaWinRT");
            t.setDaemon(true);
            return t;
        });

        executor.scheduleAtFixedRate(SunMediaTracker::pollWinRtMedia, 1, 2, TimeUnit.SECONDS);
    }

    /**
     * Надёжное чтение WinRT GlobalSystemMediaTransportControls с явной загрузкой контракта Windows 10/11.
     */
    private static void pollWinRtMedia() {
        try {
            String os = System.getProperty("os.name", "").toLowerCase();
            if (!os.contains("win")) return;

            String psCommand =
                    "[Console]::OutputEncoding = [System.Text.Encoding]::UTF8; " +
                    "try { " +
                    "  [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime] | Out-Null; " +
                    "  Add-Type -AssemblyName System.Runtime.WindowsRuntime; " +
                    "  $asTaskGeneric = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]; " +
                    "  function Await($WinRtTask, $ResultType) { " +
                    "    $asTask = $asTaskGeneric.MakeGenericMethod($ResultType); " +
                    "    $netTask = $asTask.Invoke($null, @($WinRtTask)); " +
                    "    $netTask.Wait(1500) | Out-Null; " +
                    "    return $netTask.Result; " +
                    "  } " +
                    "  $mgr = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]); " +
                    "  $sessions = $mgr.GetSessions(); " +
                    "  foreach ($s in $sessions) { " +
                    "    $pb = $s.GetPlaybackInfo(); " +
                    "    if ($pb.PlaybackStatus.ToString() -eq 'Playing') { " +
                    "      $info = Await ($s.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties]); " +
                    "      if (-not [string]::IsNullOrWhiteSpace($info.Title)) { " +
                    "        $pos = [long]$s.GetTimelineProperties().Position.TotalMilliseconds; " +
                    "        Write-Output ('OK|' + $pos + '|' + $info.Title + '|' + $info.Artist); " +
                    "        break; " +
                    "      } " +
                    "    } " +
                    "  } " +
                    "} catch {}";

            ProcessBuilder pb = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-Command", psCommand);
            pb.redirectErrorStream(true);
            Process process = pb.start();

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line = reader.readLine();
                if (line != null && line.startsWith("OK|")) {
                    String[] parts = line.split("\\|", 4);
                    if (parts.length >= 4 && !parts[2].trim().isEmpty()) {
                        isPlaying = true;
                        long posMs = 0L;
                        try { posMs = Long.parseLong(parts[1].trim()); } catch (NumberFormatException ignored) {}
                        String title = parts[2].trim();
                        String artist = parts[3].trim();

                        currentTitle = title;
                        currentArtist = artist.isEmpty() ? "Music" : artist;
                        if (posMs > 0) {
                            trackStartEstimateMs = System.currentTimeMillis() - posMs;
                        }

                        String trackKey = currentArtist + " - " + currentTitle;
                        if (!trackKey.equals(lastFetchedTrackKey)) {
                            lastFetchedTrackKey = trackKey;
                            trackStartEstimateMs = System.currentTimeMillis() - posMs;
                            fetchRealLyricsAsync(currentArtist, currentTitle);
                        }
                        process.waitFor(1200, TimeUnit.MILLISECONDS);
                        return;
                    }
                }
            }
            isPlaying = false;
            process.waitFor(1200, TimeUnit.MILLISECONDS);
        } catch (Throwable ignored) {
        }
    }

    private static void fetchRealLyricsAsync(String artist, String title) {
        new Thread(() -> {
            try {
                String cleanTitle = title.replaceAll("\\(.*?\\)|\\[.*?\\]", "").trim();
                String q = URLEncoder.encode(artist + " " + cleanTitle, StandardCharsets.UTF_8);
                URI uri = URI.create("https://lrclib.net" + q);
                HttpURLConnection conn = (HttpURLConnection) uri.toURL().openConnection();
                conn.setRequestProperty("User-Agent", "SunVisuals-Mod/1.21.11");
                conn.setConnectTimeout(4500);
                conn.setReadTimeout(4500);

                if (conn.getResponseCode() == 200) {
                    try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                        StringBuilder sb = new StringBuilder();
                        String l;
                        while ((l = br.readLine()) != null) sb.append(l);

                        JsonArray arr = JsonParser.parseString(sb.toString()).getAsJsonArray();
                        if (!arr.isEmpty()) {
                            JsonObject first = arr.get(0).getAsJsonObject();
                            List<LyricLine> parsed = new ArrayList<>();

                            if (first.has("syncedLyrics") && !first.get("syncedLyrics").isJsonNull()) {
                                parseLrcLyrics(first.get("syncedLyrics").getAsString(), parsed);
                            } else if (first.has("plainLyrics") && !first.get("plainLyrics").isJsonNull()) {
                                String[] lines = first.get("plainLyrics").getAsString().split("\n");
                                long t = 0L;
                                for (String s : lines) {
                                    if (!s.trim().isEmpty()) {
                                        parsed.add(new LyricLine(t, s.trim()));
                                        t += 3000L;
                                    }
                                }
                            }

                            if (!parsed.isEmpty()) {
                                synchronized (CURRENT_LYRICS) {
                                    CURRENT_LYRICS.clear();
                                    CURRENT_LYRICS.addAll(parsed);
                                }
                                return;
                            }
                        }
                    }
                }
            } catch (Throwable ignored) {
            }

            synchronized (CURRENT_LYRICS) {
                CURRENT_LYRICS.clear();
                CURRENT_LYRICS.add(new LyricLine(0L, "♪ " + artist + " — " + title + " ♪"));
            }
        }, "SunVisuals-Lyrics").start();
    }

    private static void parseLrcLyrics(String lrc, List<LyricLine> out) {
        for (String line : lrc.split("\n")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("[") && trimmed.contains("]")) {
                int closeIdx = trimmed.indexOf(']');
                String timePart = trimmed.substring(1, closeIdx);
                String text = trimmed.substring(closeIdx + 1).trim();
                String[] parts = timePart.split(":");
                if (parts.length == 2 && !text.isEmpty()) {
                    try {
                        long min = Long.parseLong(parts[0].trim());
                        double sec = Double.parseDouble(parts[1].trim());
                        out.add(new LyricLine(min * 60_000L + (long) (sec * 1000.0), text));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
    }

    private static String getActiveLyricText() {
        if (!isPlaying || currentTitle.isEmpty()) return "";
        synchronized (CURRENT_LYRICS) {
            if (CURRENT_LYRICS.isEmpty()) {
return "♪ " + currentArtist + " — " + currentTitle + " ♪";
}
long elapsed = System.currentTimeMillis() - trackStartEstimateMs;
String active = CURRENT_LYRICS.get(0).text;
for (LyricLine line : CURRENT_LYRICS) {
if (elapsed >= line.timeMs) {
active = line.text;
} else {
break;
}
}
return active;
}
}
public static void renderDynamicIsland(DrawContext ctx, MinecraftClient client) {
if (!VisualConfig.INSTANCE.dynamicIslandEnabled || client == null || client.textRenderer == null) return;
String timeStr = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
int fps = client.getCurrentFps();
int ping = 0;
double bps = 0.0;
if (client.player != null) {
double dx = client.player.getX() - client.player.lastRenderX;
double dz = client.player.getZ() - client.player.lastRenderZ;
bps = Math.sqrt(dx * dx + dz * dz) * 20.0;
if (client.getNetworkHandler() != null) {
PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(client.player.getUuid());
if (entry != null) ping = entry.getLatency();
}
}
String statsLine = String.format("%s   •   %d MS   •   %d FPS   •   %.1f BPS", timeStr, ping, fps, bps);
String trackLine = isPlaying ? ("♪  " + currentArtist + " — " + currentTitle) : "";
int w1 = SunFont.getWidth(client, statsLine);
int w2 = isPlaying ? SunFont.getWidth(client, trackLine) : 0;
int width = Math.max(w1, w2) + 28;
int height = isPlaying ? 32 : 20;
int screenW = ctx.getScaledWindowWidth();
int x = (VisualConfig.INSTANCE.dynamicIslandX >= 0) ? VisualConfig.INSTANCE.dynamicIslandX : ((screenW - width) / 2);
int y = (VisualConfig.INSTANCE.dynamicIslandY >= 0) ? VisualConfig.INSTANCE.dynamicIslandY : 8;
SunRender2D.drawGlassPanel(ctx, x, y, width, height, 10, 0xE60B0D14);
SunFont.drawScaledText(ctx, client, statsLine, x + 14, y + 6, 0.85f, 0xFFE6ECF5, false);
if (isPlaying) {
SunFont.drawScaledText(ctx, client, trackLine, x + 14, y + 19, 0.80f, 0xFFFFD54F, false);
}
}
public static void renderScreenLyrics(DrawContext ctx, MinecraftClient client) {
if (!VisualConfig.INSTANCE.worldLyricsEnabled || client == null || client.player == null) return;
boolean editingChat = (client.currentScreen instanceof net.minecraft.client.gui.screen.ChatScreen);
String lyricLine = getActiveLyricText();
if (lyricLine.isEmpty()) {
if (editingChat) lyricLine = "♪ World Lyrics (Preview) ♪";
else return;
}
int sw = ctx.getScaledWindowWidth();
int sh = ctx.getScaledWindowHeight();
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
float swayY = MathHelper.sin(time * 2.5f) * 1.4f;
int tw = SunFont.getWidth(client, lyricLine);
int boxW = tw + 26;
int bx = (VisualConfig.INSTANCE.lyricsX >= 0) ? VisualConfig.INSTANCE.lyricsX : ((sw - boxW) / 2);
int by = (VisualConfig.INSTANCE.lyricsY >= 0) ? VisualConfig.INSTANCE.lyricsY : (int) (sh - 56 + swayY);
SunRender2D.drawGlassPanel(ctx, bx, by, boxW, 18, 8, 0xC80B0D14);
SunFont.drawScaledText(ctx, client, lyricLine, bx + boxW / 2, by + 5, 0.90f, 0xFFFFE082, true);
}
}
