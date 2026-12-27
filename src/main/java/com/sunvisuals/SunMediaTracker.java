package com.sunvisuals;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sunvisuals.core.VisualConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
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
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SunMediaTracker {

    private static volatile String currentTitle = "SunVisuals";
    private static volatile String currentArtist = "Ожидание трека...";
    private static volatile boolean isPlaying = false;
    private static volatile String lastFetchedTrackKey = "";

    private static final List<LyricLine> CURRENT_LYRICS = new ArrayList<>();
    private static volatile long trackStartEstimateMs = System.currentTimeMillis();

    private static float islandExpandAnim = 0.0f;
    private static long lastFrameNs = System.nanoTime();
    private static boolean trackerStarted = false;

    private record LyricLine(long timeMs, String text) {}

    public static void init() {
        if (trackerStarted) return;
        trackerStarted = true;

        ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "SunVisuals-MediaLyrics");
            t.setDaemon(true);
            return t;
        });

        executor.scheduleAtFixedRate(SunMediaTracker::pollSystemMediaAndLyrics, 1, 2, TimeUnit.SECONDS);
    }

    private static void pollSystemMediaAndLyrics() {
        try {
            String os = System.getProperty("os.name", "").toLowerCase();
            if (!os.contains("win")) return;

            String psCommand =
                    "[Console]::OutputEncoding = [System.Text.Encoding]::UTF8; " +
                    "Add-Type -AssemblyName System.Runtime.WindowsRuntime; " +
                    "$mgr = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime]::RequestAsync().GetAwaiter().GetResult(); " +
                    "$session = $mgr.GetCurrentSession(); " +
                    "if ($session -ne $null) { " +
                    "  $info = $session.TryGetMediaPropertiesAsync().GetAwaiter().GetResult(); " +
                    "  $pb = $session.GetPlaybackInfo(); " +
                    "  $tl = $session.GetTimelineProperties(); " +
                    "  $posMs = [long]$tl.Position.TotalMilliseconds; " +
                    "  Write-Output ($pb.PlaybackStatus.ToString() + '|' + $posMs + '|' + $info.Title + '|' + $info.Artist); " +
                    "}";

            ProcessBuilder pb = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-Command", psCommand);
            pb.redirectErrorStream(true);
            Process process = pb.start();

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line = reader.readLine();
                if (line != null && line.contains("|")) {
                    String[] parts = line.split("\\|", 4);
                    if (parts.length >= 4) {
                        isPlaying = "Playing".equalsIgnoreCase(parts[0].trim());
                        long posMs = 0L;
                        try { posMs = Long.parseLong(parts[1].trim()); } catch (NumberFormatException ignored) {}
                        String title = parts[2].trim();
                        String artist = parts[3].trim();

                        if (!title.isEmpty()) {
                            currentTitle = title;
                            currentArtist = artist.isEmpty() ? "Unknown" : artist;
                            if (posMs > 0) {
                                trackStartEstimateMs = System.currentTimeMillis() - posMs;
                            }

                            String trackKey = currentArtist + " - " + currentTitle;
                            if (!trackKey.equals(lastFetchedTrackKey)) {
                                lastFetchedTrackKey = trackKey;
                                trackStartEstimateMs = System.currentTimeMillis() - posMs;
                                fetchRealLyricsAsync(currentArtist, currentTitle);
                            }
                        }
                    }
                } else {
                    isPlaying = false;
                }
            }
            process.waitFor(1500, TimeUnit.MILLISECONDS);
        } catch (Throwable ignored) {
        }
    }

    /**
     * Загружает реальный текст песни (синхронизированный LRC или обычный) через бесплатный API lrclib.net.
     */
    private static void fetchRealLyricsAsync(String artist, String title) {
        new Thread(() -> {
            try {
                String q = URLEncoder.encode(artist + " " + title, StandardCharsets.UTF_8);
                URI uri = URI.create("https://lrclib.net" + q);
                HttpURLConnection conn = (HttpURLConnection) uri.toURL().openConnection();
                conn.setRequestProperty("User-Agent", "SunVisuals-Minecraft-Mod/1.21.11");
                conn.setConnectTimeout(4000);
                conn.setReadTimeout(4000);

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
                                String synced = first.get("syncedLyrics").getAsString();
                                parseLrcLyrics(synced, parsed);
                            } else if (first.has("plainLyrics") && !first.get("plainLyrics").isJsonNull()) {
                                String plain = first.get("plainLyrics").getAsString();
                                String[] lines = plain.split("\\r?\\n");
                                long t = 0L;
                                for (String s : lines) {
                                    if (!s.trim().isEmpty()) {
                                        parsed.add(new LyricLine(t, s.trim()));
                                        t += 3200L;
                                    }
                                }
                            }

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

            synchronized (CURRENT_LYRICS) {
                CURRENT_LYRICS.clear();
                CURRENT_LYRICS.add(new LyricLine(0L, "♪ " + artist + " — " + title + " ♪"));
            }
        }, "SunVisuals-LyricsFetcher").start();
    }

    private static void parseLrcLyrics(String lrc, List<LyricLine> out) {
        Pattern p = Pattern.compile("\\[(\\d+):(\\d+(?:\\.\\d+)?)\\](.*)");
        for (String line : lrc.split("\\r?\\n")) {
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
        if (!isPlaying) {
            return "♪ Музыка на паузе ♪";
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

    public static void renderDynamicIsland(DrawContext ctx, MinecraftClient client) {
        if (!VisualConfig.INSTANCE.dynamicIslandEnabled || client == null || client.textRenderer == null) return;

        long now = System.nanoTime();
        float dt = MathHelper.clamp((now - lastFrameNs) / 1_000_000_000.0f, 0.0f, 0.1f);
        lastFrameNs = now;

        float targetExpand = isPlaying ? 1.0f : 0.0f;
        islandExpandAnim = MathHelper.lerp(MathHelper.clamp(dt * 8.0f, 0.0f, 1.0f), islandExpandAnim, targetExpand);

int screenW = ctx.getScaledWindowWidth();
String displayTitle = isPlaying ? currentTitle : "Сейчас ничего не играет";
String displayArtist = isPlaying ? currentArtist : "SunVisuals Media";
int textW = Math.max(SunFont.getWidth(client, displayTitle), SunFont.getWidth(client, displayArtist));
int baseWidth = MathHelper.clamp(textW + 58, 136, 270);
int width = (int) MathHelper.lerp(islandExpandAnim, 128, baseWidth);
int height = (int) MathHelper.lerp(islandExpandAnim, 22, 32);
int x = (screenW - width) / 2;
int y = 6;
int bgCol = 0xEA0B0D14;
int borderCol = isPlaying ? VisualConfig.INSTANCE.accentColor : 0x55FFFFFF;
fillRoundedBox(ctx, x, y, width, height, bgCol);
drawBorderBox(ctx, x, y, width, height, borderCol);
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
int eqX = x + 10;
int eqCenterY = y + height / 2;
for (int i = 0; i < 5; i++) {
float wave = isPlaying
? (0.35f + 0.65f * Math.abs(MathHelper.sin(time * 7.5f + i * 1.3f)))
: 0.2f;
int barH = Math.max(3, (int) (wave * (height - 10)));
int barCol = (i % 2 == 0) ? VisualConfig.INSTANCE.accentColor : 0xFFFFD54F;
ctx.fill(eqX + i * 4, eqCenterY - barH / 2, eqX + i * 4 + 2, eqCenterY + barH / 2, barCol);
}
int textX = eqX + 26;
if (islandExpandAnim > 0.3f) {
SunFont.drawText(ctx, client, trimText(client, displayTitle, width - 44), textX, y + 6, 0xFFFFFFFF);
SunFont.drawScaledText(ctx, client, trimText(client, displayArtist, width - 44), textX, y + 18, 0.85f, 0xFFB0B8C8, false);
} else {
SunFont.drawText(ctx, client, "Нет трека", textX, y + 7, 0xFF9AA3B2);
}
}
/**
* World Lyrics: выводит текущую строчку текста песни в 3D-мире над игроком!
*/
public static void renderWorldLyrics(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d cameraPos) {
if (!VisualConfig.INSTANCE.worldLyricsEnabled) return;
MinecraftClient client = MinecraftClient.getInstance();
if (client == null || client.player == null || client.textRenderer == null) return;
String lyricLine = getActiveLyricText();
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
float floatY = MathHelper.sin(time * 2.2f) * 0.07f;
float tickDelta = client.getRenderTickCounter().getTickProgress(true);
double wx = MathHelper.lerp(tickDelta, client.player.lastRenderX, client.player.getX());
double wy = MathHelper.lerp(tickDelta, client.player.lastRenderY, client.player.getY()) + 2.48 + floatY;
double wz = MathHelper.lerp(tickDelta, client.player.lastRenderZ, client.player.getZ());
matrices.push();
matrices.translate(wx - cameraPos.x, wy - cameraPos.y, wz - cameraPos.z);
matrices.multiply(client.gameRenderer.getCamera().getRotation());
float baseScale = 0.025f * VisualConfig.INSTANCE.lyricsScale;
matrices.scale(baseScale, -baseScale, baseScale);
Text lyricText = SunFont.styled(lyricLine);
int textWidth = client.textRenderer.getWidth(lyricText);
float drawX = -textWidth / 2.0f;
Matrix4f mat = matrices.peek().getPositionMatrix();
client.textRenderer.draw(
lyricText,
drawX,
0.0f,
0xFFFFE082,
true,
mat,
consumers,
TextRenderer.TextLayerType.SEE_THROUGH,
0x77000000,
0xF000F0
);
matrices.pop();
}
private static String trimText(MinecraftClient client, String text, int maxWidth) {
if (SunFont.getWidth(client, text) <= maxWidth) return text;
StringBuilder sb = new StringBuilder();
for (int i = 0; i < text.length(); i++) {
if (SunFont.getWidth(client, sb.toString() + "...") >= maxWidth) break;
sb.append(text.charAt(i));
}
return sb + "...";
}
private static void fillRoundedBox(DrawContext ctx, int x, int y, int w, int h, int color) {
ctx.fill(x + 2, y, x + w - 2, y + h, color);
ctx.fill(x, y + 2, x + 2, y + h - 2, color);
ctx.fill(x + w - 2, y + 2, x + w, y + h - 2, color);
}
private static void drawBorderBox(DrawContext ctx, int x, int y, int w, int h, int color) {
ctx.fill(x + 2, y, x + w - 2, y + 1, color);
ctx.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
ctx.fill(x, y + 2, x + 1, y + h - 2, color);
ctx.fill(x + w - 1, y + 2, x + w, y + h - 2, color);
}
}
