package com.sunvisuals;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sunvisuals.core.VisualConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class SunMediaTracker {

    private static volatile String currentTitle = "";
    private static volatile String currentArtist = "";
    private static volatile boolean isPlaying = false;
    private static volatile String lastFetchedTrackKey = "";

    private static final Identifier COVER_TEX_ID = Identifier.of("sunvisuals", "dynamic_island_cover");
    private static volatile boolean hasCoverTexture = false;
    private static volatile String pendingCoverBase64 = null;

    private static final List CURRENT_LYRICS = new ArrayList();
    private static volatile long trackStartEstimateMs = System.currentTimeMillis();
    private static boolean trackerStarted = false;

    private static int pinnedLyricIndex = -1;
    private static String pinnedTrackKey = "";
    private static Vec3d pinnedAnchorPos = null;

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
                    "  [Windows.Storage.Streams.DataReader,Windows.Storage.Streams,ContentType=WindowsRuntime] | Out-Null; " +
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
                    "        $b64 = ''; " +
                    "        if ($info.Thumbnail -ne $null) { " +
                    "          try { " +
                    "            $stream = Await ($info.Thumbnail.OpenReadAsync()) ([Windows.Storage.Streams.IRandomAccessStreamWithContentType]); " +
                    "            $sz = [uint32]$stream.Size; " +
                    "            if ($sz -gt 0 -and $sz -lt 524288) { " +
                    "              $reader = New-Object Windows.Storage.Streams.DataReader($stream.GetInputStreamAt(0)); " +
                    "              Await ($reader.LoadAsync($sz)) ([uint32]) | Out-Null; " +
                    "              $bytes = New-Object byte[] $sz; " +
                    "              $reader.ReadBytes($bytes); " +
                    "              $b64 = [Convert]::ToBase64String($bytes); " +
                    "            } " +
                    "          } catch {} " +
                    "        } " +
                    "        Write-Output ('OK|' + $pos + '|' + $info.Title + '|' + $info.Artist + '|' + $b64); " +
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
                    String[] parts = line.split("\\|", 5);
                    if (parts.length >= 4 && !parts[2].trim().isEmpty()) {
                        isPlaying = true;
                        long posMs = 0L;
                        try { posMs = Long.parseLong(parts[1].trim()); } catch (NumberFormatException ignored) {}
                        String title = parts[2].trim();
                        String artist = parts[3].trim();
                        String coverB64 = (parts.length >= 5) ? parts[4].trim() : "";

                        currentTitle = title;
                        currentArtist = artist.isEmpty() ? "" : artist;
                        if (posMs > 0) {
                            trackStartEstimateMs = System.currentTimeMillis() - posMs;
                        }

                        String trackKey = currentArtist + " - " + currentTitle;
                        if (!trackKey.equals(lastFetchedTrackKey)) {
                            lastFetchedTrackKey = trackKey;
                            pinnedLyricIndex = -1;
                            pinnedAnchorPos = null;
                            hasCoverTexture = false;
                            if (!coverB64.isEmpty()) {
                                pendingCoverBase64 = coverB64;
                            }
                            trackStartEstimateMs = System.currentTimeMillis() - posMs;
                            synchronized (CURRENT_LYRICS) {
                                CURRENT_LYRICS.clear();
                                String displayHeader = currentArtist.isEmpty() ? currentTitle : (currentArtist + " — " + currentTitle);
                                CURRENT_LYRICS.add(new LyricLine(0L, "♪ " + displayHeader));
                            }
                            fetchRealLyricsAsync(currentArtist, currentTitle);
                        } else if (!hasCoverTexture && !coverB64.isEmpty() && pendingCoverBase64 == null) {
                            pendingCoverBase64 = coverB64;
                        }
                        process.waitFor(1200, TimeUnit.MILLISECONDS);
                        return;
                    }
                }
            }
            isPlaying = false;
            hasCoverTexture = false;
            process.waitFor(1200, TimeUnit.MILLISECONDS);
        } catch (Throwable ignored) {
        }
    }

    private static void uploadPendingCoverIfNeeded(MinecraftClient client) {
        String b64 = pendingCoverBase64;
        if (b64 == null || client == null) return;
        pendingCoverBase64 = null;

        try {
            byte[] raw = Base64.getDecoder().decode(b64);
            BufferedImage src = ImageIO.read(new ByteArrayInputStream(raw));
            if (src == null) return;

            int sz = 32;
            BufferedImage scaled = new BufferedImage(sz, sz, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = scaled.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(src, 0, 0, sz, sz, null);
            g.dispose();

            NativeImage ni = new NativeImage(NativeImage.Format.RGBA, sz, sz, false);
            for (int y = 0; y != sz; y++) {
                for (int x = 0; x != sz; x++) {
                    ni.setColorArgb(x, y, scaled.getRGB(x, y));
                }
}
client.getTextureManager().registerTexture(COVER_TEX_ID, new NativeImageBackedTexture(() -> "island_cover", ni));
hasCoverTexture = true;
} catch (Throwable ignored) {
}
}
private static String stripBrackets(String s) {
if (s == null) return "";
String res = s;
int p1 = res.indexOf('(');
if (p1 > 0) res = res.substring(0, p1);
int p2 = res.indexOf('[');
if (p2 > 0) res = res.substring(0, p2);
return res.trim();
}
private static void fetchRealLyricsAsync(String artist, String title) {
new Thread(() -> {
String cleanTitle = stripBrackets(title);
String cleanArtist = artist.split(",")[0].trim();
// 1. Точный запрос к LRCLIB
if (!cleanArtist.isEmpty() && !cleanTitle.isEmpty()) {
try {
String aEnc = URLEncoder.encode(cleanArtist, StandardCharsets.UTF_8);
String tEnc = URLEncoder.encode(cleanTitle, StandardCharsets.UTF_8);
String urlStr = "https://" + "lrclib.net" + "/api/get?artist_name=" + aEnc + "&track_name=" + tEnc;
HttpURLConnection conn = (HttpURLConnection) URI.create(urlStr).toURL().openConnection();
conn.setRequestProperty("User-Agent", "SunVisuals-Mod/1.21.11");
conn.setConnectTimeout(4500);
conn.setReadTimeout(4500);
if (conn.getResponseCode() == 200) {
try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
StringBuilder sb = new StringBuilder();
String l;
while ((l = br.readLine()) != null) sb.append(l);
JsonObject obj = JsonParser.parseString(sb.toString()).getAsJsonObject();
List parsed = new ArrayList();
if (obj.has("syncedLyrics") && !obj.get("syncedLyrics").isJsonNull()) {
parseLrcLyrics(obj.get("syncedLyrics").getAsString(), parsed);
} else if (obj.has("plainLyrics") && !obj.get("plainLyrics").isJsonNull()) {
splitPlainLyrics(obj.get("plainLyrics").getAsString(), parsed);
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
} catch (Throwable ignored) {
}
}
// 2. Поиск по строке через LRCLIB Search
try {
String q = URLEncoder.encode((cleanArtist + " " + cleanTitle).trim(), StandardCharsets.UTF_8);
String urlStr = "https://" + "lrclib.net" + "/api/search?q=" + q;
HttpURLConnection conn = (HttpURLConnection) URI.create(urlStr).toURL().openConnection();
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
List parsed = new ArrayList();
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
// 3. Резервный поиск через Lyrics.ovh
if (!cleanArtist.isEmpty()) {
try {
String aEnc = URLEncoder.encode(cleanArtist, StandardCharsets.UTF_8).replace("+", "%20");
String tEnc = URLEncoder.encode(cleanTitle, StandardCharsets.UTF_8).replace("+", "%20");
String urlStr = "https://" + "api.lyrics.ovh" + "/v1/" + aEnc + "/" + tEnc;
HttpURLConnection conn = (HttpURLConnection) URI.create(urlStr).toURL().openConnection();
conn.setConnectTimeout(4000);
conn.setReadTimeout(4000);
if (conn.getResponseCode() == 200) {
try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
StringBuilder sb = new StringBuilder();
String l;
while ((l = br.readLine()) != null) sb.append(l);
JsonObject obj = JsonParser.parseString(sb.toString()).getAsJsonObject();
if (obj.has("lyrics") && !obj.get("lyrics").isJsonNull()) {
List parsed = new ArrayList();
splitPlainLyrics(obj.get("lyrics").getAsString(), parsed);
if (!parsed.isEmpty()) {
synchronized (CURRENT_LYRICS) {
CURRENT_LYRICS.clear();
CURRENT_LYRICS.addAll(parsed);
}
}
}
}
}
} catch (Throwable ignored) {
}
}
}, "SunVisuals-Lyrics").start();
}
private static void splitPlainLyrics(String raw, List out) {
String[] lines = raw.split("\n");
long t = 0L;
for (int i = 0; i != lines.length; i++) {
String s = lines[i];
if (!s.trim().isEmpty()) {
out.add(new LyricLine(t, s.trim()));
t += 2800L;
}
}
}
private static void parseLrcLyrics(String lrc, List out) {
String[] lines = lrc.split("\n");
for (int i = 0; i != lines.length; i++) {
String trimmed = lines[i].trim();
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
public static void renderDynamicIsland(DrawContext ctx, MinecraftClient client) {
if (!VisualConfig.INSTANCE.dynamicIslandEnabled || client == null || client.textRenderer == null) return;
uploadPendingCoverIfNeeded(client);
String nick = SunMenus.getDisplayNickname(client);
String prefix = "SUNVISUALS • " + nick;
String rightPart;
int rightColor;
boolean playingNow = isPlaying && !currentTitle.isEmpty();
if (playingNow) {
String shortTitle = stripBrackets(currentTitle);
if (shortTitle.isEmpty()) shortTitle = currentTitle;
if (shortTitle.length() > 28) shortTitle = shortTitle.substring(0, 26) + "..";
rightPart = shortTitle;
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
rightPart = String.format("%s • %d MS • %d FPS • %.1f BPS", timeStr, ping, fps, bps);
rightColor = 0xFFE6ECF5;
}
float scale = 0.82f;
int coverSpace = playingNow ? 18 : 0;
int width = (int) (SunFont.getWidth(client, prefix + " | " + rightPart) * scale) + 22 + coverSpace;
int height = 20;
int screenW = ctx.getScaledWindowWidth();
int x = (VisualConfig.INSTANCE.dynamicIslandX >= 0) ? VisualConfig.INSTANCE.dynamicIslandX : ((screenW - width) / 2);
int y = (VisualConfig.INSTANCE.dynamicIslandY >= 0) ? VisualConfig.INSTANCE.dynamicIslandY : 8;
SunRender2D.drawGlassPanel(ctx, x, y, width, height, 9, 0xE60B0D14);
if (VisualConfig.INSTANCE.holidayGarlandEnabled) {
int[] bulbCols = {0xFFFF1744, 0xFFFFEA00, 0xFF00E5FF, 0xFF00E676, 0xFFD500F9};
long step = System.currentTimeMillis() / 380L;
int count = Math.max(4, (width - 18) / 16);
for (int i = 0; i != count; i++) {
int bx = x + 10 + i * 16;
int by = y + height - 2;
int c = bulbCols[(int) ((i + step) % bulbCols.length)];
ctx.fill(bx, by, bx + 3, by + 2, c);
}
}
int curX = x + 10;
if (playingNow) {
int covX = x + 6;
int covY = y + 3;
int covSz = 14;
if (hasCoverTexture) {
ctx.drawTexture(RenderPipelines.GUI_TEXTURED, COVER_TEX_ID, covX, covY, 0.0f, 0.0f, covSz, covSz, 32, 32, 32, 32, 0xFFFFFFFF);
} else {
SunRender2D.drawRoundedRect(ctx, covX, covY, covSz, covSz, 4, VisualConfig.INSTANCE.accentColor);
SunRender2D.drawRoundedRect(ctx, covX + 5, covY + 5, 4, 4, 2, 0xFF0B0D14);
}
curX += 16;
}
SunFont.drawScaledText(ctx, client, prefix, curX, y + 6, scale, VisualConfig.INSTANCE.accentColor, false);
curX += (int) (SunFont.getWidth(client, prefix) * scale);
SunFont.drawScaledText(ctx, client, " | ", curX, y + 6, scale, 0xFF6E778A, false);
curX += (int) (SunFont.getWidth(client, " | ") * scale);
SunFont.drawScaledText(ctx, client, rightPart, curX, y + 6, scale, rightColor, false);
}
public static void renderWorldLyricsInFrontOfPlayer(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d cameraPos, float tickDelta) {
if (!VisualConfig.INSTANCE.worldLyricsEnabled || !isPlaying || currentTitle.isEmpty()) return;
MinecraftClient client = MinecraftClient.getInstance();
if (client == null || client.player == null) return;
int activeIdx = 0;
String activeLine;
String nextLine = "";
float lineProgress;
synchronized (CURRENT_LYRICS) {
if (CURRENT_LYRICS.isEmpty()) return;
long elapsed = System.currentTimeMillis() - trackStartEstimateMs;
for (int i = 0; i != CURRENT_LYRICS.size(); i++) {
LyricLine item = (LyricLine) CURRENT_LYRICS.get(i);
if (elapsed >= item.timeMs) {
activeIdx = i;
} else {
break;
}
}
LyricLine cur = (LyricLine) CURRENT_LYRICS.get(activeIdx);
activeLine = cur.text;
long lineAge = Math.max(0L, elapsed - cur.timeMs);
long lineDur = (activeIdx + 1 != CURRENT_LYRICS.size())
? Math.max(900L, ((LyricLine) CURRENT_LYRICS.get(activeIdx + 1)).timeMs - cur.timeMs)
: 3200L;
lineProgress = MathHelper.clamp(lineAge / (float) lineDur, 0.0f, 1.0f);
if (activeIdx + 1 != CURRENT_LYRICS.size()) {
nextLine = ((LyricLine) CURRENT_LYRICS.get(activeIdx + 1)).text;
}
}
if (pinnedAnchorPos == null || activeIdx != pinnedLyricIndex || !lastFetchedTrackKey.equals(pinnedTrackKey) || pinnedAnchorPos.squaredDistanceTo(cameraPos) > 120.0) {
pinnedLyricIndex = activeIdx;
pinnedTrackKey = lastFetchedTrackKey;
Vec3d look = client.player.getRotationVec(tickDelta).normalize();
pinnedAnchorPos = cameraPos.add(look.multiply(3.2)).add(0.0, 0.15, 0.0);
}
float alphaF;
if (lineProgress <= 0.18f) {
float t = lineProgress / 0.18f;
alphaF = t * t * (3.0f - 2.0f * t);
} else if (lineProgress >= 0.80f) {
float t = (1.0f - lineProgress) / 0.20f;
alphaF = t * t * (3.0f - 2.0f * t);
} else {
alphaF = 1.0f;
}
int alpha = MathHelper.clamp((int) (alphaF * 255.0f), 25, 255);
float riseY = lineProgress * 0.45f;
Vec3d worldPos = pinnedAnchorPos.add(0.0, riseY, 0.0);
matrices.push();
matrices.translate(worldPos.x - cameraPos.x, worldPos.y - cameraPos.y, worldPos.z - cameraPos.z);
matrices.multiply(client.gameRenderer.getCamera().getRotation());
matrices.scale(0.025f, -0.025f, 0.025f);
Text mainTxt = SunFont.styled(activeLine);
float tw = client.textRenderer.getWidth(mainTxt) * 0.5f;
int col = (alpha << 24) | 0x00FFF59D;
client.textRenderer.draw(mainTxt, -tw, 0.0f, col, true, matrices.peek().getPositionMatrix(), consumers, TextRenderer.TextLayerType.NORMAL, 0x44000000, 0xF000F0);
if (!nextLine.isEmpty()) {
int subA = MathHelper.clamp((int) (alphaF * 170.0f), 20, 170);
Text subTxt = SunFont.styled(nextLine);
float sw2 = client.textRenderer.getWidth(subTxt) * 0.5f;
client.textRenderer.draw(subTxt, -sw2, 13.0f, (subA << 24) | 0x00D0D8E8, true, matrices.peek().getPositionMatrix(), consumers, TextRenderer.TextLayerType.NORMAL, 0x33000000, 0xF000F0);
}
matrices.pop();
}
}
