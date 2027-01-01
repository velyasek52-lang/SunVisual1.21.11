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
                    "        $tl = $s.GetTimelineProperties(); " +
                    "        $pos = [long]$tl.Position.TotalMilliseconds; " +
                    "        if ($tl.LastUpdatedTime.Year -gt 2000 -and $pos -gt 0) { $pos += [long]([DateTimeOffset]::Now - $tl.LastUpdatedTime).TotalMilliseconds }; " +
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
                    "        $found = $true; break; " +
                    "      } " +
                    "    } " +
                    "  } " +
                    "} catch {}; " +
                    // запасной способ: заголовок окна плеера (Spotify, AIMP, foobar2000)
                    "if (-not $found) { " +
                    "  $w = Get-Process Spotify,AIMP,foobar2000 -ErrorAction SilentlyContinue | Where-Object { $_.MainWindowTitle -like '* - *' } | Select-Object -First 1; " +
                    "  if ($w) { " +
                    "    $t = $w.MainWindowTitle -replace ' \\[foobar2000\\]$', ''; " +
                    "    $p = $t -split ' - ', 2; " +
                    "    Write-Output ('OK|0|' + $p[1] + '|' + $p[0] + '|') " +
                    "  } " +
                    "}";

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
// свой текст: config/sunvisuals/lyrics/<название трека>.lrc
try {
    java.nio.file.Path own = MinecraftClient.getInstance().runDirectory.toPath()
            .resolve("config/sunvisuals/lyrics")
            .resolve(title.replaceAll("[\\\\/:*?\"<>|]", "_").trim() + ".lrc");
    if (java.nio.file.Files.exists(own)) {
        String raw = java.nio.file.Files.readString(own);
        List parsed = new ArrayList();
        parseLrcLyrics(raw, parsed);
        if (parsed.isEmpty()) splitPlainLyrics(raw, parsed);
        synchronized (CURRENT_LYRICS) {
            CURRENT_LYRICS.clear();
            CURRENT_LYRICS.addAll(parsed);
        }
        return;
    }
} catch (Throwable ignored) {
}
if (smartSearch(artist, title)) return;
// ниже старые способы поиска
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
java.util.LinkedHashSet<String> queries = new java.util.LinkedHashSet<>();
queries.add((cleanArtist + " " + cleanTitle).trim());
queries.add(cleanTitle.replace('-', ' ').trim());
int dash = cleanTitle.lastIndexOf('-');
if (dash > 0) queries.add(cleanTitle.substring(0, dash).trim());
for (String query : queries) {
if (query.isEmpty()) continue;
try {
String q = URLEncoder.encode(query, StandardCharsets.UTF_8);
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
for (int r = 0; r != arr.size(); r++) {
JsonObject first = arr.get(r).getAsJsonObject();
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
}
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
// последний запасной вариант: NetEase (неофициальный API)
synchronized (CURRENT_LYRICS) {
    if (CURRENT_LYRICS.size() > 1) return;
}
try {
    String q = URLEncoder.encode((cleanArtist + " " + cleanTitle).trim(), StandardCharsets.UTF_8);
    JsonObject found = getJson("https://music.163.com/api/search/get?type=1&limit=10&s=" + q);
    JsonArray songs = found.getAsJsonObject("result").getAsJsonArray("songs");
    String want = cleanTitle.toLowerCase();
    for (int i = 0; i != songs.size(); i++) {
        JsonObject song = songs.get(i).getAsJsonObject();
        String name = song.get("name").getAsString().toLowerCase();
        // берём только похожие названия, чтобы не подставить чужую песню
        if (name.length() < 3 || !(want.contains(name) || name.contains(want))) continue;
        JsonObject answer = getJson("https://music.163.com/api/song/lyric?lv=1&id=" + song.get("id").getAsLong());
        if (!answer.has("lrc")) continue;
        List parsed = new ArrayList();
        parseLrcLyrics(answer.getAsJsonObject("lrc").get("lyric").getAsString(), parsed);
        parsed.removeIf(o -> ((LyricLine) o).text.matches(".*(作词|作曲|编曲|制作人|纯音乐).*"));
        if (parsed.isEmpty() || !(artist + " - " + title).equals(lastFetchedTrackKey)) continue;
        synchronized (CURRENT_LYRICS) {
            CURRENT_LYRICS.clear();
            CURRENT_LYRICS.addAll(parsed);
        }
        return;
    }
} catch (Throwable ignored) {
}
}, "SunVisuals-Lyrics").start();
}
// убирает мусор вроде (Official Video), slowed, reverb, prod., feat.
private static String tidy(String s) {
    return s.replaceAll("\\(.*?\\)|\\[.*?\\]|【.*?】", " ")
            .replaceAll("(?iu)(official|music video|lyrics?|audio|slowed|speed ?up|sped ?up|reverb|nightcore|bass ?boost(ed)?|премьера|клип|текст песни)", " ")
            .replaceAll("(?iu)\\b(prod|feat|ft)\\b\\.?.*$", " ")
            .replaceAll("\\.(mp3|flac|wav|m4a)$", "")
            .replaceAll("[\\s_]+", " ").trim();
}

private static String key(String s) {
    return tidy(s).toLowerCase().replace('ё', 'е').replaceAll("[^\\p{L}\\p{N}]", "");
}

// перебирает варианты «исполнитель — название» и берёт только совпавшие по названию
private static boolean smartSearch(String artist, String title) {
    java.util.LinkedHashSet<String> pairs = new java.util.LinkedHashSet<>();
    String[] split = title.split("\\s+[-–—|]\\s+", 2);
    String first = artist.split("(?iu),|&| x | feat")[0].replaceAll("(?i) - topic$|vevo$", "").trim();
    if (split.length == 2) {
        pairs.add(tidy(split[0]) + "\t" + tidy(split[1]));
        pairs.add(tidy(split[1]) + "\t" + tidy(split[0]));
    }
    pairs.add(first + "\t" + tidy(title));
    pairs.add("\t" + tidy(title));
    for (String pair : pairs) {
        String[] p = pair.split("\t", -1);
        String want = key(p[1]);
        if (want.length() < 2) continue;
        try {
            String url = "https://lrclib.net/api/search?track_name=" + URLEncoder.encode(p[1], StandardCharsets.UTF_8)
                    + (p[0].isEmpty() ? "" : "&artist_name=" + URLEncoder.encode(p[0], StandardCharsets.UTF_8));
            HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
            conn.setRequestProperty("User-Agent", "SunVisuals-Mod/1.21.11");
            conn.setConnectTimeout(4500);
            conn.setReadTimeout(4500);
            try (InputStreamReader in = new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8)) {
                JsonArray arr = JsonParser.parseReader(in).getAsJsonArray();
                List plain = new ArrayList();
                for (int i = 0; i != arr.size(); i++) {
                    JsonObject o = arr.get(i).getAsJsonObject();
                    if (!o.has("trackName") || !key(o.get("trackName").getAsString()).equals(want)) continue;
                    List parsed = new ArrayList();
                    if (o.has("syncedLyrics") && !o.get("syncedLyrics").isJsonNull()) {
                        parseLrcLyrics(o.get("syncedLyrics").getAsString(), parsed);
                        if (!parsed.isEmpty()) return apply(artist, title, parsed);
                    } else if (plain.isEmpty() && o.has("plainLyrics") && !o.get("plainLyrics").isJsonNull()) {
                        splitPlainLyrics(o.get("plainLyrics").getAsString(), plain);
                    }
                }
                if (!plain.isEmpty()) return apply(artist, title, plain);
            }
        } catch (Throwable ignored) {
        }
    }
    return false;
}

private static boolean apply(String artist, String title, List parsed) {
    synchronized (CURRENT_LYRICS) {
        // пока искали, трек мог смениться
        if ((artist + " - " + title).equals(lastFetchedTrackKey)) {
            CURRENT_LYRICS.clear();
            CURRENT_LYRICS.addAll(parsed);
        }
    }
    return true;
}

private static JsonObject getJson(String url) throws java.io.IOException {
    HttpURLConnection conn = (HttpURLConnection) URI.create(url).toURL().openConnection();
    conn.setRequestProperty("User-Agent", "Mozilla/5.0");
    conn.setRequestProperty("Referer", "https://music.163.com");
    conn.setConnectTimeout(4500);
    conn.setReadTimeout(4500);
    try (InputStreamReader in = new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8)) {
        return JsonParser.parseReader(in).getAsJsonObject();
    }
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
int glowRgb = VisualConfig.INSTANCE.accentColor & 0xFFFFFF;
SunRender2D.drawRoundedRect(ctx, x - 3, y - 3, width + 6, height + 6, 13, 0x14000000 | glowRgb);
SunRender2D.drawRoundedRect(ctx, x - 1, y - 1, width + 2, height + 2, 11, 0x66000000 | glowRgb);
SunRender2D.drawGlassPanel(ctx, x, y, width, height, 10, 0xF20B0D14);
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
private static String shownLine = "", oldLine = "";
    private static long shownAtMs = 0L;
    private static Vec3d oldAnchorPos = null;
    private static final org.joml.Quaternionf anchorRot = new org.joml.Quaternionf();
    private static final org.joml.Quaternionf oldRot = new org.joml.Quaternionf();

    public static void renderWorldLyricsInFrontOfPlayer(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d cameraPos, float tickDelta) {
        if (!VisualConfig.INSTANCE.worldLyricsEnabled || !isPlaying || currentTitle.isEmpty()) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null) return;

        int activeIdx = 0;
        String activeLine;
        long lineMs = 3200L;
        synchronized (CURRENT_LYRICS) {
            if (CURRENT_LYRICS.isEmpty()) return;
            // только «♪ автор — название»: слов нет, в мире ничего не показываем
            if (CURRENT_LYRICS.size() == 1 && ((LyricLine) CURRENT_LYRICS.get(0)).text.startsWith("♪")) return;
            long elapsed = System.currentTimeMillis() - trackStartEstimateMs;
            for (int i = 0; i != CURRENT_LYRICS.size(); i++) {
                if (elapsed >= ((LyricLine) CURRENT_LYRICS.get(i)).timeMs) activeIdx = i;
                else break;
            }
            activeLine = ((LyricLine) CURRENT_LYRICS.get(activeIdx)).text;
            if (activeIdx + 1 < CURRENT_LYRICS.size()) lineMs = ((LyricLine) CURRENT_LYRICS.get(activeIdx + 1)).timeMs - ((LyricLine) CURRENT_LYRICS.get(activeIdx)).timeMs;
        }

        long now = System.currentTimeMillis();
        boolean changed = pinnedAnchorPos == null || activeIdx != pinnedLyricIndex || !lastFetchedTrackKey.equals(pinnedTrackKey);
        if (changed) { // точка задаётся один раз на строку и больше не двигается
            if (changed) {
                oldLine = shownLine;
                oldAnchorPos = pinnedAnchorPos;
                oldRot.set(anchorRot);
                anchorRot.set(client.gameRenderer.getCamera().getRotation());
                shownLine = activeLine;
                shownAtMs = now;
            }
            pinnedLyricIndex = activeIdx;
            pinnedTrackKey = lastFetchedTrackKey;
            Vec3d look = client.player.getRotationVec(tickDelta).normalize();
            pinnedAnchorPos = cameraPos.add(look.multiply(3.2)).add(0.0, 0.15, 0.0);
        }
        float age = (now - shownAtMs) / 1000.0f;

        int accent = VisualConfig.INSTANCE.accentColor & 0xFFFFFF;

        // уход строки: буквы по очереди взлетают, тают и превращаются в кристаллики
        if (age < 1.9f && oldAnchorPos != null && !oldLine.isEmpty()) {
            for (int side = 0; side != 2; side++) {
            List chunks = splitChunks(oldLine);
            java.util.Random rnd = new java.util.Random(oldLine.hashCode());
            int letter = 0;
            for (int c = 0; c != chunks.size(); c++) {
                String chunk = (String) chunks.get(c);
                int width = client.textRenderer.getWidth(bold(chunk));
                pushChunk(matrices, oldRot, oldAnchorPos, cameraPos, c, chunks.size(), chunkScale(width), side == 1);
                float x = -width * 0.5f;
                for (int i = 0; i < chunk.length(); ) {
                    int cp = chunk.codePointAt(i);
                    i += Character.charCount(cp);
                    Text glyph = bold(new String(Character.toChars(cp)));
                    int gw = client.textRenderer.getWidth(glyph);
                    float t = MathHelper.clamp((age - letter * 0.035f) / 1.1f, 0.0f, 1.0f);
                    float ease = t * t * (3.0f - 2.0f * t);
                    float drift = (rnd.nextFloat() - 0.5f) * 24.0f;
                    float lift = 14.0f + rnd.nextFloat() * 18.0f;

                    // сама буква тает
                    float gx = x + drift * ease;
                    float gy = -4.0f - lift * ease;
                    int alpha = (int) (255 * (1.0f - ease));
                    drawLyric(matrices, consumers, client, glyph, gx + 0.8f, gy, alpha / 4, accent);
                    drawLyric(matrices, consumers, client, glyph, gx - 0.8f, gy, alpha / 4, accent);
                    drawLyric(matrices, consumers, client, glyph, gx, gy + 0.8f, alpha / 5, accent);
                    drawLyric(matrices, consumers, client, glyph, gx, gy - 0.8f, alpha / 5, accent);
                    // вспышка белым в начале, потом уход в цвет клиента
                    drawLyric(matrices, consumers, client, glyph, gx, gy, alpha, mix(accent, MathHelper.clamp(1.0f - ease * 1.5f, 0.0f, 1.0f)));

                    // искры кружатся вокруг и гаснут
                    float spark = MathHelper.sin(t * 3.1416f);
                    for (int j = 0; j != 3; j++) {
                        float ang = rnd.nextFloat() * 6.2832f + t * 4.0f;
                        float radius = (6.0f + rnd.nextFloat() * 16.0f) * ease;
                        drawLyric(matrices, consumers, client, Text.literal(j == 0 ? "✦" : "·"),
                                gx + MathHelper.cos(ang) * radius, gy + MathHelper.sin(ang) * radius,
                                (int) (230 * spark), j == 1 ? 0xFFFFFF : mix(accent, 0.3f));
                    }
                    x += gw;
                    letter++;
                }
                matrices.pop();
            }
            }
        }

        // куски строки появляются по очереди и остаются до её конца
        List chunks = splitChunks(activeLine);
        float window = MathHelper.clamp(lineMs / 1000.0f, 0.9f, 6.0f) * 0.65f;
        for (int side = 0; side != 2; side++) {
        int before = 0;
        for (int c = 0; c != chunks.size(); c++) {
            String chunk = (String) chunks.get(c);
            float local = age - (oldLine.isEmpty() ? 0.0f : 0.25f) - window * before / Math.max(1, activeLine.length());
            before += chunk.length() + 1;
            if (local <= 0.0f) continue;

            float p = Math.min(1.0f, local / 0.35f);
            float k = p - 1.0f;
            float pop = 1.0f + 2.7f * k * k * k + 1.7f * k * k; // лёгкий отскок
            Text txt = bold(chunk);
            int width = client.textRenderer.getWidth(txt);
            pushChunk(matrices, anchorRot, pinnedAnchorPos, cameraPos, c, chunks.size(), chunkScale(width) * (0.6f + 0.4f * pop), side == 1);

            float x = -width * 0.5f;
            float y = -4.0f + (1.0f - p) * 8.0f + MathHelper.sin(now % 100000L / 450.0f + c * 2.0f) * 0.9f;
            float pulse = 0.85f + 0.15f * MathHelper.sin(now % 100000L / 300.0f + c);

            // мягкое свечение: копии текста чуть позади
            matrices.push();
            matrices.translate(0.0f, 0.0f, -0.15f);
            float[] radius = {0.6f, 1.3f, 2.2f, 3.2f};
            int[] strength = {46, 28, 17, 11};
            for (int ring = 0; ring != 4; ring++) {
                for (int d = 0; d != 16; d++) {
                    float ang = d * 0.3927f + ring * 0.19f;
                    drawLyric(matrices, consumers, client, txt, x + MathHelper.cos(ang) * radius[ring], y + MathHelper.sin(ang) * radius[ring],
                            (int) (strength[ring] * p * pulse), mix(accent, ring == 0 ? 0.25f : 0.0f));
                }
            }
            matrices.pop();
            drawLyric(matrices, consumers, client, txt, x, y, (int) (255 * p), mix(accent, 0.75f));
            matrices.pop();
        }
        }
    }

    // по два слова в куске, не больше четырёх кусков
    private static List splitChunks(String line) {
        String[] words = line.trim().split("\\s+");
        int per = Math.max(2, (words.length + 3) / 4);
        List out = new ArrayList();
        for (int i = 0; i < words.length; i += per) {
            out.add(String.join(" ", java.util.Arrays.copyOfRange(words, i, Math.min(words.length, i + per))));
        }
        return out;
    }

    private static Text bold(String s) {
        return SunFont.styled(s).copy().formatted(net.minecraft.util.Formatting.BOLD);
    }

    private static float chunkScale(int width) {
        return Math.min(1.35f, 100.0f / Math.max(1, width));
    }

    // смешивает цвет с белым: 0 = цвет клиента, 1 = белый
    private static int mix(int rgb, float white) {
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        r += (int) ((255 - r) * white);
        g += (int) ((255 - g) * white);
        b += (int) ((255 - b) * white);
        return (r << 16) | (g << 8) | b;
    }

    private static void pushChunk(MatrixStack matrices, org.joml.Quaternionf rotation, Vec3d pos, Vec3d cameraPos, int index, int total, float scale, boolean back) {
        float[][] slots = {{-58, 12}, {56, -10}, {-40, 38}, {58, 30}};
        float sx = total == 1 ? 0 : slots[index % 4][0];
        float sy = total == 1 ? 0 : slots[index % 4][1];
        matrices.push();
        matrices.translate(pos.x - cameraPos.x, pos.y - cameraPos.y, pos.z - cameraPos.z);
        matrices.multiply(rotation);
        matrices.translate(sx * 0.025f, -sy * 0.025f, 0.0f);
        float tilt = total == 1 ? 0.0f : (sx < 0 ? 12.0f : -12.0f);
        matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotationDegrees(tilt));
        // вторая копия смотрит назад, чтобы строку было видно с обратной стороны
        if (back) matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotationDegrees(180.0f));
        float s = 0.025f * scale;
        matrices.scale(s, -s, s);
    }

    private static void drawLyric(MatrixStack matrices, VertexConsumerProvider consumers, MinecraftClient client, Text text, float x, float y, int alpha, int rgb) {
        if (alpha < 8) return;
        client.textRenderer.draw(text, x, y, (MathHelper.clamp(alpha, 0, 255) << 24) | rgb, false, matrices.peek().getPositionMatrix(), consumers, TextRenderer.TextLayerType.NORMAL, 0, 0xF000F0);
    }
}
