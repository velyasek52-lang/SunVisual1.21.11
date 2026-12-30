package com.sunvisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageInputStream;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;

public class SunAnimatedBg {

    private static final Identifier GIF_RES = Identifier.of("sunvisuals", "textures/gui/sunvisuals_bg.gif");

    private static final List<Identifier> FRAME_IDS = new ArrayList<>();
    private static final List<Integer> FRAME_DELAYS_MS = new ArrayList<>();
    private static int totalDurationMs = 0;
    private static int gifWidth = 1280;
    private static int gifHeight = 720;

    private static boolean loadAttempted = false;
    private static boolean loadedReady = false;

    public static void ensureLoaded() {
        if (loadAttempted) return;
        loadAttempted = true;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.getResourceManager() == null) return;

        try {
            Optional<Resource> resOpt = client.getResourceManager().getResource(GIF_RES);
            if (resOpt.isEmpty()) return;

            try (InputStream is = resOpt.get().getInputStream();
                 ImageInputStream iis = ImageIO.createImageInputStream(is)) {

                Iterator<ImageReader> readers = ImageIO.getImageReadersByFormatName("gif");
                if (!readers.hasNext()) return;

                ImageReader reader = readers.next();
                reader.setInput(iis, false);

                int numFrames = reader.getNumImages(true);
                if (numFrames <= 0) return;

                BufferedImage master = null;
                Graphics2D masterG = null;

                for (int i = 0; i < numFrames; i++) {
                    BufferedImage rawFrame = reader.read(i);
                    int delayMs = 40;
                    String disposal = "none";
                    int fx = 0, fy = 0;

                    try {
                        IIOMetadata meta = reader.getImageMetadata(i);
                        IIOMetadataNode root = (IIOMetadataNode) meta.getAsTree("javax_imageio_gif_image_1.0");
                        IIOMetadataNode gce = (IIOMetadataNode) root.getElementsByTagName("GraphicControlExtension").item(0);
                        if (gce != null) {
                            int d = Integer.parseInt(gce.getAttribute("delayTime")) * 10;
                            if (d >= 16) delayMs = d;
                            disposal = gce.getAttribute("disposalMethod");
                        }
                        IIOMetadataNode imgDesc = (IIOMetadataNode) root.getElementsByTagName("ImageDescriptor").item(0);
                        if (imgDesc != null) {
                            fx = Integer.parseInt(imgDesc.getAttribute("imageLeftPosition"));
                            fy = Integer.parseInt(imgDesc.getAttribute("imageTopPosition"));
                        }
                    } catch (Exception ignored) {
                    }

                    if (master == null) {
                        gifWidth = rawFrame.getWidth();
                        gifHeight = rawFrame.getHeight();
                        master = new BufferedImage(gifWidth, gifHeight, BufferedImage.TYPE_INT_ARGB);
                        masterG = master.createGraphics();
                    }

                    masterG.drawImage(rawFrame, fx, fy, null);

                    NativeImage ni = new NativeImage(NativeImage.Format.RGBA, gifWidth, gifHeight, false);
                    for (int y = 0; y < gifHeight; y++) {
                        for (int x = 0; x < gifWidth; x++) {
                            int c = master.getRGB(x, y);
                            if (x > 0 && x < gifWidth - 1 && y > 0 && y < gifHeight - 1) {
                                int cL = master.getRGB(x - 1, y);
                                int cR = master.getRGB(x + 1, y);
                                int cU = master.getRGB(x, y - 1);
                                int cD = master.getRGB(x, y + 1);
                                int r = (((c >> 16) & 0xFF) * 4 + ((cL >> 16) & 0xFF) + ((cR >> 16) & 0xFF) + ((cU >> 16) & 0xFF) + ((cD >> 16) & 0xFF)) >> 3;
                                int g = (((c >> 8) & 0xFF) * 4 + ((cL >> 8) & 0xFF) + ((cR >> 8) & 0xFF) + ((cU >> 8) & 0xFF) + ((cD >> 8) & 0xFF)) >> 3;
                                int b = ((c & 0xFF) * 4 + (cL & 0xFF) + (cR & 0xFF) + (cU & 0xFF) + (cD & 0xFF)) >> 3;
                                c = (0xFF << 24) | (r << 16) | (g << 8) | b;
                            }
                            ni.setColorArgb(x, y, c);
                        }
                    }

                    Identifier frameTexId = Identifier.of("sunvisuals", "gif_bg_frame_" + i);
                    final int frameIdx = i;
                    NativeImageBackedTexture dynTex = new NativeImageBackedTexture(() -> "gif_bg_" + frameIdx, ni);
                                       dynTex.setFilter(true, false);
                    client.getTextureManager().registerTexture(frameTexId, dynTex);

                    FRAME_IDS.add(frameTexId);
                    FRAME_DELAYS_MS.add(delayMs);
                    totalDurationMs += delayMs;

                    if ("restoreToBackgroundColor".equals(disposal)) {
                        masterG.clearRect(fx, fy, rawFrame.getWidth(), rawFrame.getHeight());
                    }
                }

                if (masterG != null) masterG.dispose();
                reader.dispose();
                loadedReady = !FRAME_IDS.isEmpty() && totalDurationMs > 0;
            }
        } catch (Throwable e) {
            e.printStackTrace();
        }
    }

    public static void render(DrawContext ctx, int screenW, int screenH, int alpha) {
        ensureLoaded();
        int a = MathHelper.clamp(alpha, 0, 255);
        if (a <= 2) return;

        if (!loadedReady) {
            ctx.fillGradient(0, 0, screenW, screenH, (a << 24) | 0x090B10, (a << 24) | 0x131622);
            return;
        }

        long now = System.currentTimeMillis() % totalDurationMs;
        int acc = 0;
        int chosen = 0;
        for (int i = 0; i < FRAME_DELAYS_MS.size(); i++) {
            acc += FRAME_DELAYS_MS.get(i);
            if (now < acc) {
                chosen = i;
                break;
            }
        }

        Identifier tex = FRAME_IDS.get(chosen);
        int tint = (a << 24) | 0x00FFFFFF;
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, tex, 0, 0, 0.0f, 0.0f, screenW, screenH, gifWidth, gifHeight, gifWidth, gifHeight, tint);
    }
}
