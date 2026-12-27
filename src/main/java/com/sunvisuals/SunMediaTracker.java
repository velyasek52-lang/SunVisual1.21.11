package com.sunvisuals;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sunvisuals.core.VisualConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
            Thread t = new Thread(r, "SunVisuals-UniversalMedia");
            t.setDaemon(true);
            return t;
        });

        executor.scheduleAtFixedRate(SunMediaTracker::pollAllPlayersAndLyrics, 1, 2, TimeUnit.SECONDS);
    }

    /**
     * Универсальный поиск играющей музыки:
     * 1) Windows GlobalSystemMediaTransportControls (Chrome, Edge, Yandex, Opera, Brave, Spotify, Yandex Music, iTunes, VLC и т.д.)
     * 2) Заголовки всех окон браузеров и плееров (SoundCloud Web, YouTube Music, VK, AIMP, Winamp, foobar2000).
     */
    private static void pollAllPlayersAndLyrics() {
        try {
            String os = System.getProperty("os.name", "").toLowerCase();
            if (!os.contains("win")) return;

            String psCommand =
                    "[Console]::OutputEncoding = [System.Text.Encoding]::UTF8; " +
                    "$found = $false; " +
                    "try { " +
                    "  Add-Type -AssemblyName System.Runtime.WindowsRuntime; " +
                    "  $mgr = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime]::RequestAsync().GetAwaiter().GetResult(); " +
                    "  $sessions = $mgr.GetSessions(); " +
                    "  foreach ($s in $sessions) { " +
                    "    $pb = $s.GetPlaybackInfo(); " +
                    "    if ($pb.PlaybackStatus.ToString() -eq 'Playing') { " +
                    "      $info = $s.TryGetMediaPropertiesAsync().GetAwaiter().GetResult(); " +
                    "      if (-not [string]::IsNullOrWhiteSpace($info.Title)) { " +
                    "        $pos = [long]$s.GetTimelineProperties().Position.TotalMilliseconds; " +
                    "        Write-Output ('OK|' + $pos + '|' + $info.Title + '|' + $info.Artist); " +
                    "        $found = $true; break; " +
                    "      } " +
                    "    } " +
                    "  } " +
                    "} catch {} " +
                    "if (-not $found) { " +
                    "  $procs = Get-Process | Where-Object { $_.MainWindowTitle -match ' - ' -or $_.MainWindowTitle -match 'SoundCloud' -or $_.MainWindowTitle -match 'Spotify' -or $_.MainWindowTitle -match 'Яндекс Музыка' }; " +
                    "  foreach ($p in $procs) { " +
                    "    $t = $p.MainWindowTitle -replace ' - Google Chrome$','' -replace ' - Microsoft Edge$','' -replace ' - Яндекс Браузер$','' -replace ' - Opera$','' -replace ' - Brave$','' -replace ' - Mozilla Firefox$','' -replace ' \\| SoundCloud$','' -replace ' — Яндекс Музыка$',''; " +
                    "    if ($t -match ' - ') { " +
                    "      $parts = $t -split ' - ', 2; " +
                    "      Write-Output ('OK|0|' + $parts[1].Trim() + '|' + $parts[0].Trim()); " +
                    "      $found = $true; break; " +
                    "    } " +
                    "  } " +
                    "}";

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
                URI uri = URI.create("https://lrclib.net/api/search?q=" + q);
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
                                String[] lines = first.get("plainLyrics").getAsString().split("\\r?\\n");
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
private static void parseLrcLyrics(String lrc, List out) {
        Pattern p = Pattern.compile("\\[(\\d+):(\\d+(?:\\.\\d+)?)\\](.*)");
for (String line : lrc.split("\r?\n")) {
Matcher m = p.matcher(line.trim());
if (m.find()) {
long min = Long.parseLong(m.group(1));
double sec = Double.parseDouble(m.group(2));
String text = m.group(3).trim();
if (!text.isEmpty()) {
out.add(new LyricLine(min * 60_000L + (long) (sec * 1000.0), text));
}
}
}
}
private static String getActiveLyricText() {
if (!isPlaying || currentTitle.isEmpty()) {
return "♪ SunVisuals — Музыка не запущена ♪";
}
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
/**
* Скруглённый Dynamic Island как на 4-м фото:
* «☀ 18:45  •  121 MS  •  158 FPS  •  0 BPS» (+ название играющего трека).
*/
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
int width = Math.max(w1, w2) + 36;
int height = isPlaying ? 32 : 20;
int screenW = ctx.getScaledWindowWidth();
int x = (screenW - width) / 2;
int y = 6;
SunRender2D.drawRoundedRect(ctx, x, y, width, height, 9, 0xEA0B0D14);
SunRender2D.drawRoundedOutline(ctx, x, y, width, height, 9, (0x88 << 24) | (VisualConfig.INSTANCE.accentColor & 0x00FFFFFF));
// Маленький значок солнца слева
SunMenus.renderBrightSunLogo(ctx, x + 12, y + 10, 4.5f, (System.currentTimeMillis() % 100_000L) / 1000.0f, 1.0f);
SunFont.drawScaledText(ctx, client, statsLine, x + 24, y + 6, 0.85f, 0xFFE6ECF5, false);
if (isPlaying) {
SunFont.drawScaledText(ctx, client, trackLine, x + 24, y + 19, 0.80f, 0xFFFFD54F, false);
}
}
/**
* World Lyrics как на 3-м фото: всегда видимый красивый 3D-текст в небе/над игроком,
* расположен высоко (+2.95 над землёй), чтобы неймтег игрока НИКОГДА не пропадал и не перекрывался!
*/
public static void renderWorldLyrics(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d cameraPos) {
if (!VisualConfig.INSTANCE.worldLyricsEnabled) return;
MinecraftClient client = MinecraftClient.getInstance();
if (client == null || client.player == null || client.textRenderer == null) return;
String lyricLine = getActiveLyricText();
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
float floatY = MathHelper.sin(time * 2.0f) * 0.08f;
float tickDelta = client.getRenderTickCounter().getTickProgress(true);
double wx = MathHelper.lerp(tickDelta, client.player.lastRenderX, client.player.getX());
// Поднято выше стандартного неймтега (+2.95), чтобы неймтег оставался полностью видимым!
double wy = MathHelper.lerp(tickDelta, client.player.lastRenderY, client.player.getY()) + 2.95 + floatY;
double wz = MathHelper.lerp(tickDelta, client.player.lastRenderZ, client.player.getZ());
matrices.push();
matrices.translate(wx - cameraPos.x, wy - cameraPos.y, wz - cameraPos.z);
matrices.multiply(client.gameRenderer.getCamera().getRotation());
float baseScale = 0.032f * VisualConfig.INSTANCE.lyricsScale;
matrices.scale(baseScale, -baseScale, baseScale);
Text lyricText = SunFont.styled(lyricLine);
int textWidth = client.textRenderer.getWidth(lyricText);
float drawX = -textWidth / 2.0f;
Matrix4f mat = matrices.peek().getPositionMatrix();
client.textRenderer.draw(
lyricText,
drawX,
0.0f,
0xFFFFFFFF,
true,
mat,
consumers,
TextRenderer.TextLayerType.NORMAL,
0x55000000,
0xF000F0
);
matrices.pop();
}
}
