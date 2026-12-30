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
            String cleanTitle = title.replaceAll("\\(.*?\\)|\\[.*?\\]", "").trim();
            String cleanArtist = artist.split(",|feat\\.|ft\\.")[0].trim();

            // 1. Поиск на lrclib.net
            try {
                String q = URLEncoder.encode(cleanArtist + " " + cleanTitle, StandardCharsets.UTF_8);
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
                                splitPlainLyrics(first.get("plainLyrics").getAsString(), parsed);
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

            // 2. Резервный поиск на lyrics.ovh
            try {
                String aEnc = URLEncoder.encode(cleanArtist, StandardCharsets.UTF_8).replace("+", "%20");
                String tEnc = URLEncoder.encode(cleanTitle, StandardCharsets.UTF_8).replace("+", "%20");
                URI uri = URI.create("https://lyrics.ovh" + aEnc + "/" + tEnc);
                HttpURLConnection conn = (HttpURLConnection) uri.toURL().openConnection();
                conn.setConnectTimeout(4000);
                conn.setReadTimeout(4000);

                if (conn.getResponseCode() == 200) {
                    try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                        StringBuilder sb = new StringBuilder();
                        String l;
                        while ((l = br.readLine()) != null) sb.append(l);
                        JsonObject obj = JsonParser.parseString(sb.toString()).getAsJsonObject();
                        if (obj.has("lyrics") && !obj.get("lyrics").isJsonNull()) {
                            List<LyricLine> parsed = new ArrayList<>();
                            splitPlainLyrics(obj.get("lyrics").getAsString(), parsed);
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
CURRENT_LYRICS.add(new LyricLine(0L, artist + " — " + title));
}
}, "SunVisuals-Lyrics").start();
}
private static void splitPlainLyrics(String raw, List out) {
String[] lines = raw.split("\n");
long t = 0L;
for (String s : lines) {
if (!s.trim().isEmpty()) {
out.add(new LyricLine(t, s.trim()));
t += 3200L;
}
}
}
private static void parseLrcLyrics(String lrc, List out) {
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
/**
* Единый Dynamic Island: объединяет Watermark (SUNVISUALS • Ник) и статистику.
* Когда играет музыка — скрывает MS • FPS • BPS и показывает Артист — Название (без символа ♪)!
*/
public static void renderDynamicIsland(DrawContext ctx, MinecraftClient client) {
if (!VisualConfig.INSTANCE.dynamicIslandEnabled || client == null || client.textRenderer == null) return;
String nick = SunMenus.getDisplayNickname(client);
String prefix = "SUNVISUALS  •  " + nick;
String rightPart;
int rightColor;
if (isPlaying && !currentTitle.isEmpty()) {
rightPart = currentArtist + " — " + currentTitle;
rightColor = 0xFFFFD54F;
} else {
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
rightPart = String.format("%s  •  %d MS  •  %d FPS  •  %.1f BPS", timeStr, ping, fps, bps);
rightColor = 0xFFE6ECF5;
}
String fullLine = prefix + "   |   " + rightPart;
int width = SunFont.getWidth(client, fullLine) + 26;
int height = 20;
int screenW = ctx.getScaledWindowWidth();
int x = (VisualConfig.INSTANCE.dynamicIslandX >= 0) ? VisualConfig.INSTANCE.dynamicIslandX : ((screenW - width) / 2);
int y = (VisualConfig.INSTANCE.dynamicIslandY >= 0) ? VisualConfig.INSTANCE.dynamicIslandY : 8;
SunRender2D.drawGlassPanel(ctx, x, y, width, height, 10, 0xE60B0D14);
// Новогодняя гирлянда сверху на Dynamic Island
if (VisualConfig.INSTANCE.holidayGarlandEnabled) {
int[] bulbCols = {0xFFFF1744, 0xFFFFEA00, 0xFF00E5FF, 0xFF00E676, 0xFFD500F9};
long step = System.currentTimeMillis() / 380L;
int count = Math.max(4, (width - 20) / 18);
for (int i = 0; i < count; i++) {
int bx = x + 12 + i * 18;
int by = y + height - 2;
int c = bulbCols[(int) ((i + step) % bulbCols.length)];
ctx.fill(bx, by, bx + 3, by + 2, c);
}
}
int curX = x + 13;
SunFont.drawScaledText(ctx, client, prefix, curX, y + 6, 0.84f, VisualConfig.INSTANCE.accentColor, false);
curX += (int) (SunFont.getWidth(client, prefix) * 0.84f);
SunFont.drawScaledText(ctx, client, "   |   ", curX, y + 6, 0.84f, 0xFF6E778A, false);
curX += (int) (SunFont.getWidth(client, "   |   ") * 0.84f);
SunFont.drawScaledText(ctx, client, rightPart, curX, y + 6, 0.84f, rightColor, false);
}
/**
* Настоящий 3D World Lyrics по куплетам впереди взгляда игрока с плавным появлением и затуханием!
*/
public static void renderWorldLyricsInFrontOfPlayer(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d cameraPos, float tickDelta) {
if (!VisualConfig.INSTANCE.worldLyricsEnabled || !isPlaying || currentTitle.isEmpty()) return;
MinecraftClient client = MinecraftClient.getInstance();
if (client == null || client.player == null) return;
String activeLine;
String nextLine = "";
float lineProgress = 0.5f;
synchronized (CURRENT_LYRICS) {
if (CURRENT_LYRICS.isEmpty()) return;
long elapsed = System.currentTimeMillis() - trackStartEstimateMs;
int activeIdx = 0;
for (int i = 0; i < CURRENT_LYRICS.size(); i++) {
if (elapsed >= CURRENT_LYRICS.get(i).timeMs) {
activeIdx = i;
} else {
break;
}
}
LyricLine cur = CURRENT_LYRICS.get(activeIdx);
activeLine = cur.text;
long lineAge = Math.max(0L, elapsed - cur.timeMs);
long lineDur = (activeIdx + 1 < CURRENT_LYRICS.size())
? Math.max(800L, CURRENT_LYRICS.get(activeIdx + 1).timeMs - cur.timeMs)
: 3200L;
lineProgress = MathHelper.clamp(lineAge / (float) lineDur, 0.0f, 1.0f);
if (activeIdx + 1 < CURRENT_LYRICS.size()) {
nextLine = CURRENT_LYRICS.get(activeIdx + 1).text;
}
}
// Плавное проявление (fade-in) и плавное растворение (fade-out) строки куплета
float alphaF;
if (lineProgress < 0.16f) alphaF = lineProgress / 0.16f;
else if (lineProgress > 0.82f) alphaF = (1.0f - lineProgress) / 0.18f;
else alphaF = 1.0f;
int alpha = MathHelper.clamp((int) (alphaF * 255.0f), 8, 255);
if (alpha <= 10) return;
// Позиция в 3D-мире строго впереди игрока (на 3.6 блока вперёд по направлению взгляда)
Vec3d look = client.player.getRotationVec(tickDelta);
Vec3d horizLook = new Vec3d(look.x, 0.0, look.z);
if (horizLook.lengthSquared() < 0.001) horizLook = new Vec3d(0.0, 0.0, 1.0);
else horizLook = horizLook.normalize();
float riseY = (lineProgress - 0.5f) * 0.28f;
Vec3d worldPos = client.player.getEyePos()
.add(horizLook.multiply(3.6))
.add(0.0, 0.35 + riseY, 0.0);
matrices.push();
matrices.translate(worldPos.x - cameraPos.x, worldPos.y - cameraPos.y, worldPos.z - cameraPos.z);
matrices.multiply(client.gameRenderer.getCamera().getRotation());
matrices.scale(0.026f, -0.026f, 0.026f);
Text mainTxt = SunFont.styled(activeLine);
float tw = client.textRenderer.getWidth(mainTxt) * 0.5f;
int col = (alpha << 24) | 0x00FFF59D;
client.textRenderer.draw(mainTxt, -tw, 0.0f, col, true, matrices.peek().getPositionMatrix(), consumers, TextRenderer.TextLayerType.SEE_THROUGH, 0, 0xF000F0);
if (!nextLine.isEmpty()) {
int subA = MathHelper.clamp((int) (alphaF * 135.0f), 8, 135);
Text subTxt = SunFont.styled(nextLine);
float sw2 = client.textRenderer.getWidth(subTxt) * 0.5f;
client.textRenderer.draw(subTxt, -sw2, 13.0f, (subA << 24) | 0x00B0B8C8, true, matrices.peek().getPositionMatrix(), consumers, TextRenderer.TextLayerType.SEE_THROUGH, 0, 0xF000F0);
}
matrices.pop();
}
}
