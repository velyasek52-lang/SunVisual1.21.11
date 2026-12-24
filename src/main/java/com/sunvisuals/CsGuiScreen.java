package com.sunvisuals;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.awt.Color;
import java.io.File;

public class CsGuiScreen extends Screen {
    private int activeTab = 0;
    private int cosmeticSubTab = 0;
    private int scrollOffset = 0, maxScroll = 0, dragOffX = 0, dragOffY = 0;
    private boolean draggingHud = false, draggingKeys = false, typingProfile = false, typingPhrase = false;
    private String newProfileName = "";
    private float previewYaw = 25.0f;
    private boolean draggingPreview = false;

    private static final int WIN_W = 720;
    private static final int WIN_H = 450;
    private static final int SIDEBAR_W = 138;

    public CsGuiScreen() {
        super(Text.literal("SunVisuals CS-GUI"));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        if (maxScroll > 0) {
            scrollOffset = MathHelper.clamp(scrollOffset - (int) (v * 26), 0, maxScroll);
            return true;
        }
        return super.mouseScrolled(mx, my, h, v);
    }

    @Override
    public boolean charTyped(CharInput input) {
        char chr = (char) input.codepoint();
        if (typingProfile) {
            if ((Character.isLetterOrDigit(chr) || chr == '_' || chr == '-') && 18 > newProfileName.length()) {
                newProfileName += chr;
            }
            return true;
        }
        if (typingPhrase) {
            if (chr >= 32 && 64 > SunVisualsClient.cfg.killSayCustom.length()) {
                SunVisualsClient.cfg.killSayCustom += chr;
            }
            return true;
        }
        return super.charTyped(input);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int k = input.key();
        if (typingProfile) {
            if (k == GLFW.GLFW_KEY_BACKSPACE && !newProfileName.isEmpty()) {
                newProfileName = newProfileName.substring(0, newProfileName.length() - 1);
            } else if (k == GLFW.GLFW_KEY_ENTER && !newProfileName.isEmpty()) {
                SunVisualsClient.saveConfig(new File(SunVisualsClient.PROFILES_DIR, newProfileName + ".json"));
                SunVisualsClient.activeProfileName = newProfileName;
                newProfileName = "";
                typingProfile = false;
            } else if (k == GLFW.GLFW_KEY_ESCAPE) {
                typingProfile = false;
            }
            return true;
        }
        if (typingPhrase) {
            if (k == GLFW.GLFW_KEY_BACKSPACE && !SunVisualsClient.cfg.killSayCustom.isEmpty()) {
                SunVisualsClient.cfg.killSayCustom = SunVisualsClient.cfg.killSayCustom.substring(0, SunVisualsClient.cfg.killSayCustom.length() - 1);
            } else if (k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_ESCAPE) {
                typingPhrase = false;
                save();
            }
            return true;
        }
        if (k == GLFW.GLFW_KEY_ESCAPE || k == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            save();
            this.client.setScreen(null);
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int mx = (int) click.x(), my = (int) click.y();
        var cfg = SunVisualsClient.cfg;

        if (click.button() == 0) {
            if (cfg.targetHud && inside(mx, my, cfg.hudX, cfg.hudY, 166, 46)) {
                draggingHud = true;
                dragOffX = mx - cfg.hudX;
                dragOffY = my - cfg.hudY;
                return true;
            }
            if (cfg.keystrokes && inside(mx, my, cfg.keysX, cfg.keysY, 75, 92)) {
                draggingKeys = true;
                dragOffX = mx - cfg.keysX;
                dragOffY = my - cfg.keysY;
                return true;
            }
        }

        int wx = this.width / 2 - WIN_W / 2;
        int wy = this.height / 2 - WIN_H / 2;

        if (inside(mx, my, wx + WIN_W - 28, wy + 10, 18, 18)) {
            save();
            this.client.setScreen(null);
            return true;
        }

        for (int t = 0; 8 > t; t++) {
            if (inside(mx, my, wx + 12, wy + 52 + t * 37, SIDEBAR_W - 12, 30)) {
                activeTab = t;
                scrollOffset = 0;
                typingProfile = false;
                typingPhrase = false;
                return true;
            }
        }

        int cx = wx + SIDEBAR_W + 16;
        int cw = WIN_W - SIDEBAR_W - 30;
        int cyStart = wy + 36;
        int cyEnd = wy + WIN_H - 16;

        if (!inside(mx, my, cx, cyStart, cw, cyEnd - cyStart)) return super.mouseClicked(click, doubled);

        if (activeTab == 2) {
            int leftPanelW = 162;
            int gridX = cx + leftPanelW + 10;
            int gridW = cw - leftPanelW - 10;

            if (inside(mx, my, cx, cyStart + 32, leftPanelW, 175)) {
                draggingPreview = true;
                dragOffX = mx;
                return true;
            }

            if (inside(mx, my, cx, cyStart, leftPanelW, 26)) {
                cfg.cosmeticsEnabled = !cfg.cosmeticsEnabled;
                save();
                return true;
            }

            int subW = (leftPanelW - 4) / 2;
            for (int s = 0; 4 > s; s++) {
                int sx = cx + (s % 2) * (subW + 4);
                int sy = cyStart + 214 + (s / 2) * 26;
                if (inside(mx, my, sx, sy, subW, 22)) {
                    cosmeticSubTab = s;
                    scrollOffset = 0;
                    return true;
                }
            }

            int colModeY = cyStart + 272;
            if (inside(mx, my, cx, colModeY, leftPanelW, 24)) {
                if (cosmeticSubTab == 0) cfg.wingColorMode = (cfg.wingColorMode + 1) % 3;
                else if (cosmeticSubTab == 1) cfg.hatColorMode = (cfg.hatColorMode + 1) % 3;
                else if (cosmeticSubTab == 2) cfg.capeColorMode = (cfg.capeColorMode + 1) % 3;
                else cfg.petColorMode = (cfg.petColorMode + 1) % 3;
                save();
                return true;
            }

            int palY = colModeY + 30;
            for (int i = 0; SunVisualsClient.SWATCH_COLORS.length > i; i++) {
                int sx = cx + (i % 4) * 41;
                int sy = palY + (i / 4) * 24;
                if (inside(mx, my, sx, sy, 36, 20)) {
                    int chosen = SunVisualsClient.SWATCH_COLORS[i];
                    if (cosmeticSubTab == 0) { cfg.wingColorMode = 1; cfg.wingCustomColor = chosen; }
                    else if (cosmeticSubTab == 1) { cfg.hatColorMode = 1; cfg.hatCustomColor = chosen; }
                    else if (cosmeticSubTab == 2) { cfg.capeColorMode = 1; cfg.capeCustomColor = chosen; }
                    else { cfg.petColorMode = 1; cfg.petCustomColor = chosen; }
                    save();
                    return true;
                }
            }

            String[] items = switch (cosmeticSubTab) {
                case 0 -> SunGeoEngine.GEO_WING_NAMES;
                case 1 -> SunGeoEngine.GEO_HAT_NAMES;
                case 2 -> SunGeoEngine.GEO_CAPE_NAMES;
                default -> SunGeoEngine.GEO_PET_NAMES;
            };
            int cols = 3;
            int gap = 8;
            int cardW = (gridW - gap * (cols - 1)) / cols;
            int cardH = 86;
            for (int i = 0; items.length > i; i++) {
                int col = i % cols;
                int row = i / cols;
                int bx = gridX + col * (cardW + gap);
                int by = cyStart - scrollOffset + row * (cardH + gap);
                if (inside(mx, my, bx, by, cardW, cardH)) {
                    if (cosmeticSubTab == 0) cfg.wingType = i;
                    else if (cosmeticSubTab == 1) cfg.hatType = i;
                    else if (cosmeticSubTab == 2) cfg.capeType = i;
                    else cfg.petType = i;
                    save();
                    return true;
                }
            }
            return true;
        }

        if (activeTab == 3) {
            if (inside(mx, my, cx, cyStart, 165, 24)) {
                cfg.killEffectColorMode = (cfg.killEffectColorMode + 1) % 3;
                save();
                return true;
            }
            if (inside(mx, my, cx + 172, cyStart, 130, 24)) {
                cfg.killEffectSounds = !cfg.killEffectSounds;
                save();
                return true;
            }
            if (inside(mx, my, cx + 308, cyStart, cw - 308, 24) && this.client.player != null && cfg.killEffectType > 0) {
                float yawRad = (float) Math.toRadians(this.client.player.getYaw());
                int keCol = SunModels3D.resolvePartColor(cfg.killEffectColorMode, cfg.killEffectCustomColor, SunVisualsClient.getAccentColor(), 0.0f);
                SunModels3D.killAnims.add(new SunModels3D.KillAnim(
                        this.client.player.getX() - Math.sin(yawRad) * 3.5, this.client.player.getY(), this.client.player.getZ() + Math.cos(yawRad) * 3.5,
                        this.client.player.getX(), this.client.player.getY(), this.client.player.getZ(),
                        1.8f, 0.6f, this.client.player.getYaw(), this.client.player, cfg.killEffectType, System.currentTimeMillis(), keCol));
                if (cfg.killEffectSounds) SunVisualsClient.playEffectSpecificSound(this.client, cfg.killEffectType);
                return true;
            }

            int row2Y = cyStart + 30;
for (int i = 0; SunVisualsClient.SWATCH_COLORS.length > i; i++) {
if (inside(mx, my, cx + i * 26, row2Y, 22, 18)) {
cfg.killEffectColorMode = 1;
cfg.killEffectCustomColor = SunVisualsClient.SWATCH_COLORS[i];
save();
return true;
}
}
int sliderX = cx + 216;
int sliderW = cw - 216;
if (inside(mx, my, sliderX, row2Y, sliderW, 18)) {
cfg.killEffectScale = 0.6f + MathHelper.clamp((mx - sliderX) / (float) sliderW, 0.0f, 1.0f) * 1.1f;
save();
return true;
}
int gridStartY = cyStart + 56;
int cols = 3;
int gap = 8;
int cardW = (cw - gap * (cols - 1)) / cols;
int cardH = 84;
for (int i = 0; SunModels3D.KILL_EFFECT_NAMES.length > i; i++) {
int col = i % cols;
int row = i / cols;
int bx = cx + col * (cardW + gap);
int by = gridStartY - scrollOffset + row * (cardH + gap);
if (by + cardH >= gridStartY && cyEnd >= by && inside(mx, my, bx, by, cardW, cardH)) {
if (cfg.killEffectType == 15 && i == 15) {
cfg.shahedColorMode = (cfg.shahedColorMode + 1) % SunModels3D.SHAHED_COLORS.length;
} else {
cfg.killEffectType = i;
}
save();
return true;
}
}
return true;
}
int y = cyStart - scrollOffset;
if (activeTab == 0) {
if (checkToggle(mx, my, cx, y, cw)) { cfg.watermark = !cfg.watermark; save(); return true; } y += 30;
if (checkToggle(mx, my, cx, y, cw)) { cfg.customHotbar = !cfg.customHotbar; save(); return true; } y += 30;
if (checkToggle(mx, my, cx, y, cw)) { cfg.targetHud = !cfg.targetHud; save(); return true; } y += 30;
if (checkToggle(mx, my, cx, y, cw)) { cfg.keystrokes = !cfg.keystrokes; save(); return true; } y += 30;
if (checkToggle(mx, my, cx, y, cw)) { cfg.keystrokesCps = !cfg.keystrokesCps; save(); return true; } y += 30;
if (checkToggle(mx, my, cx, y, cw)) { cfg.customCrosshair = !cfg.customCrosshair; save(); return true; } y += 30;
if (checkToggle(mx, my, cx, y, cw)) { cfg.hitMarkers = !cfg.hitMarkers; save(); return true; } y += 30;
if (checkToggle(mx, my, cx, y, cw)) { cfg.jumpCircles = !cfg.jumpCircles; save(); return true; } y += 30;
if (checkToggle(mx, my, cx, y, cw)) { cfg.jumpCircleStyle = (cfg.jumpCircleStyle + 1) % SunModels3D.JUMP_CIRCLE_NAMES.length; save(); return true; } y += 30;
if (checkToggle(mx, my, cx, y, cw)) { cfg.playerTrails = !cfg.playerTrails; save(); return true; } y += 30;
if (checkToggle(mx, my, cx, y, cw)) { cfg.chinaHat = !cfg.chinaHat; save(); return true; } y += 30;
if (checkToggle(mx, my, cx, y, cw)) { cfg.chinaHatStyle = (cfg.chinaHatStyle + 1) % SunModels3D.CHINA_HAT_NAMES.length; save(); return true; } y += 30;
if (checkToggle(mx, my, cx, y, cw)) { cfg.auraRings = !cfg.auraRings; save(); return true; } y += 30;
if (checkToggle(mx, my, cx, y, cw)) { cfg.targetEspStyle = (cfg.targetEspStyle + 1) % SunModels3D.TARGET_ESP_NAMES.length; save(); return true; }
} else if (activeTab == 1) {
if (checkToggle(mx, my, cx, y, cw)) { cfg.atmosphereEnabled = !cfg.atmosphereEnabled; save(); return true; } y += 30;
if (checkToggle(mx, my, cx, y, cw)) { cfg.worldLyrics = !cfg.worldLyrics; save(); return true; } y += 30;
if (checkToggle(mx, my, cx, y, cw)) { cfg.customSkyMode = (cfg.customSkyMode + 1) % SunModels3D.CUSTOM_SKY_NAMES.length; save(); return true; } y += 30;
if (checkToggle(mx, my, cx, y, cw)) { cfg.atmosphereWeatherMode = (cfg.atmosphereWeatherMode + 1) % SunVisualsClient.ATMO_WEATHER_NAMES.length; save(); return true; } y += 30;
if (checkToggle(mx, my, cx, y, cw)) { cfg.snowOnBlocks = !cfg.snowOnBlocks; save(); return true; } y += 30;
if (checkToggle(mx, my, cx, y, cw)) { cfg.fogEnabled = !cfg.fogEnabled; save(); return true; } y += 30;
if (checkToggle(mx, my, cx, y, cw)) { cfg.fogColorMode = (cfg.fogColorMode + 1) % 2; save(); return true; } y += 30;
int swIdx = handleColorSwatchClick(mx, my, cx, y);
if (swIdx >= 0) { cfg.fogColorMode = 1; cfg.fogCustomColor = SunVisualsClient.SWATCH_COLORS[swIdx]; save(); return true; } y += 27;
if (inside(mx, my, cx + 145, y, cw - 155, 22)) { cfg.fogAlpha = MathHelper.clamp((mx - (cx + 145)) / (float) (cw - 155), 0.1f, 1.0f); save(); return true; } y += 30;
if (checkToggle(mx, my, cx, y, cw)) { cfg.timePreset = (cfg.timePreset + 1) % SunVisualsClient.TIME_NAMES.length; save(); return true; } y += 30;
if (checkToggle(mx, my, cx, y, cw)) { cfg.fullbright = !cfg.fullbright; save(); return true; }
} else if (activeTab == 4) {
if (checkToggle(mx, my, cx, y, cw)) { cfg.killSayEnabled = !cfg.killSayEnabled; save(); return true; } y += 32;
if (checkToggle(mx, my, cx, y, cw)) {
cfg.killSayPreset = (cfg.killSayPreset + 1) % SunVisualsClient.KILL_PHRASE_PRESETS.length;
cfg.killSayCustom = SunVisualsClient.KILL_PHRASE_PRESETS[cfg.killSayPreset];
save();
return true;
}
y += 32;
if (inside(mx, my, cx, y, cw, 28)) { typingPhrase = true; return true; }
} else if (activeTab == 5) {
if (checkToggle(mx, my, cx, y, cw)) { cfg.autoSprint = !cfg.autoSprint; save(); return true; } y += 30;
if (checkToggle(mx, my, cx, y, cw)) { cfg.damageIndicator = !cfg.damageIndicator; save(); return true; } y += 30;
if (checkToggle(mx, my, cx, y, cw)) { cfg.hitParticles = !cfg.hitParticles; save(); return true; } y += 30;
if (checkToggle(mx, my, cx, y, cw)) { cfg.entityEsp = !cfg.entityEsp; save(); return true; } y += 30;
if (checkToggle(mx, my, cx, y, cw)) { cfg.lowFire = !cfg.lowFire; save(); return true; } y += 30;
if (checkToggle(mx, my, cx, y, cw)) { cfg.noHurtCam = !cfg.noHurtCam; save(); return true; } y += 30;
if (checkToggle(mx, my, cx, y, cw)) { cfg.aiPetType = (cfg.aiPetType + 1) % SunVisualsClient.AI_PET_NAMES.length; save(); return true; } y += 30;
if (checkToggle(mx, my, cx, y, cw)) { cfg.optimizeVisuals = !cfg.optimizeVisuals; save(); return true; }
} else if (activeTab == 6) {
if (checkToggle(mx, my, cx, y, cw)) { cfg.themeMode = (cfg.themeMode + 1) % 3; save(); return true; } y += 32;
for (int i = 0; SunVisualsClient.PRESET_COLORS.length > i; i++) {
if (inside(mx, my, cx + (i % 2) * (cw / 2 + 3), y + (i / 2) * 32, cw / 2 - 4, 26)) {
cfg.themeMode = 0;
cfg.presetIndex = i;
save();
return true;
}
}
y += 100;
if (inside(mx, my, cx, y, cw, 20)) {
cfg.themeMode = 1;
cfg.customHue = MathHelper.clamp((mx - cx) / (float) cw, 0.0f, 1.0f);
save();
return true;
}
} else if (activeTab == 7) {
if (inside(mx, my, cx, y, cw - 86, 26)) { typingProfile = true; return true; }
if (inside(mx, my, cx + cw - 80, y, 80, 26)) {
String name = newProfileName.isEmpty() ? "profile_" + (System.currentTimeMillis() % 1000) : newProfileName;
SunVisualsClient.saveConfig(new File(SunVisualsClient.PROFILES_DIR, name + ".json"));
SunVisualsClient.activeProfileName = name;
newProfileName = "";
typingProfile = false;
return true;
}
y += 36;
File[] files = SunVisualsClient.PROFILES_DIR.listFiles((dir, name) -> name.endsWith(".json"));
if (files != null) {
for (File f : files) {
if (inside(mx, my, cx, y, cw - 108, 25)) {
SunVisualsClient.loadConfig(f);
save();
SunVisualsClient.activeProfileName = f.getName().replace(".json", "");
return true;
}
if (inside(mx, my, cx + cw - 102, y, 48, 25)) {
SunVisualsClient.saveConfig(f);
SunVisualsClient.activeProfileName = f.getName().replace(".json", "");
return true;
}
if (inside(mx, my, cx + cw - 50, y, 50, 25)) {
f.delete();
if (SunVisualsClient.activeProfileName.equals(f.getName().replace(".json", ""))) {
SunVisualsClient.activeProfileName = "default";
}
return true;
}
y += 29;
}
}
}
return super.mouseClicked(click, doubled);
}
private int handleColorSwatchClick(int mx, int my, int cx, int y) {
for (int i = 0; SunVisualsClient.SWATCH_COLORS.length > i; i++) {
if (inside(mx, my, cx + 6 + i * 32, y, 25, 20)) return i;
}
return -1;
}
@Override
public boolean mouseReleased(Click click) {
if (draggingHud || draggingKeys || draggingPreview) {
draggingHud = false;
draggingKeys = false;
draggingPreview = false;
save();
}
return super.mouseReleased(click);
}
@Override
public void mouseMoved(double mx, double my) {
var cfg = SunVisualsClient.cfg;
if (draggingPreview) {
previewYaw += (float) (mx - dragOffX) * 0.8f;
dragOffX = (int) mx;
}
if (draggingHud) {
cfg.hudX = MathHelper.clamp((int) mx - dragOffX, 4, this.width - 170);
cfg.hudY = MathHelper.clamp((int) my - dragOffY, 4, this.height - 50);
}
if (draggingKeys) {
cfg.keysX = MathHelper.clamp((int) mx - dragOffX, 4, this.width - 80);
cfg.keysY = MathHelper.clamp((int) my - dragOffY, 4, this.height - 95);
}
super.mouseMoved(mx, my);
}
private void save() {
SunVisualsClient.saveConfig(SunVisualsClient.MAIN_CONFIG_FILE);
}
private boolean checkToggle(int mx, int my, int x, int y, int w) {
return inside(mx, my, x, y, w, 25);
}
private boolean inside(int mx, int my, int x, int y, int w, int h) {
return mx >= x && x + w >= mx && my >= y && y + h >= my;
}
@Override
public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
int accent = SunVisualsClient.getAccentColor() | 0xFF000000;
var cfg = SunVisualsClient.cfg;
ctx.fill(0, 0, this.width, this.height, 0x85050609);
int wx = this.width / 2 - WIN_W / 2;
int wy = this.height / 2 - WIN_H / 2;
SunVisualsClient.drawSmoothRect(ctx, wx - 1, wy - 1, WIN_W + 2, WIN_H + 2, 16, SunModels3D.withAlpha(110, accent));
SunVisualsClient.drawSmoothRect(ctx, wx, wy, WIN_W, WIN_H, 15, 0xF40A0B10);
SunVisualsClient.drawSmoothRect(ctx, wx + 8, wy + 8, SIDEBAR_W, WIN_H - 16, 12, 0xF50E1017);
String[] tabNames = {"Visuals", "Atmosphere", "Cosmetics", "Kill Effects", "Phrases", "Misc", "Themes", "Configs"};
SunVisualsClient.drawCleanText(ctx, this.client, "SunVisuals  •  " + tabNames[activeTab], wx + SIDEBAR_W + 18, wy + 13, 0xFFFFFFFF, false);
SunVisualsClient.drawCleanText(ctx, this.client, "✕", wx + WIN_W - 22, wy + 13, 0xFF94A3B8, false);
SunModels3D.drawPlayerBadge2D(ctx, wx + 16, wy + 15, 24, accent);
SunVisualsClient.drawCleanText(ctx, this.client, "SunVisuals", wx + 46, wy + 18, 0xFFFFFFFF, false);
SunVisualsClient.drawCleanText(ctx, this.client, "1.21.11", wx + 46, wy + 30, accent, false);
for (int t = 0; tabNames.length > t; t++) {
int ty = wy + 52 + t * 37;
boolean sel = (activeTab == t);
SunVisualsClient.drawSmoothRect(ctx, wx + 12, ty, SIDEBAR_W - 12, 30, 10, sel ? accent : 0xFF141722);
SunVisualsClient.drawCleanText(ctx, this.client, tabNames[t], wx + 24, ty + 11, sel ? 0xFF000000 : 0xFFCBD5E1, false);
}
int footY = wy + WIN_H - 46;
SunVisualsClient.drawSmoothRect(ctx, wx + 12, footY, SIDEBAR_W - 12, 34, 10, 0xFF131620);
String userName = (this.client.player != null) ? this.client.player.getName().getString() : this.client.getSession().getUsername();
SunVisualsClient.drawCleanText(ctx, this.client, this.client.textRenderer.trimToWidth(userName, SIDEBAR_W - 26), wx + 20, footY + 7, 0xFFFFFFFF, false);
SunVisualsClient.drawCleanText(ctx, this.client, "CFG: " + this.client.textRenderer.trimToWidth(SunVisualsClient.activeProfileName, SIDEBAR_W - 48), wx + 20, footY + 20, accent, false);
int cx = wx + SIDEBAR_W + 16;
int cw = WIN_W - SIDEBAR_W - 30;
int cyStart = wy + 36;
int cyEnd = wy + WIN_H - 16;
int viewH = cyEnd - cyStart;
if (activeTab == 2) {
renderCosmeticsShowcase(ctx, cx, cyStart, cw, viewH, mouseX, mouseY, accent);
return;
}
if (activeTab == 3) {
renderKillEffectsGrid(ctx, cx, cyStart, cw, viewH, mouseX, mouseY, accent);
return;
}
ctx.enableScissor(cx - 2, cyStart, cx + cw + 4, cyEnd);
int y = cyStart - scrollOffset;
int startY = y;
if (activeTab == 0) {
drawToggle(ctx, cx, y, cw, "Dynamic Island (Островок)", cfg.watermark, accent); y += 30;
drawToggle(ctx, cx, y, cw, "Custom Hotbar (Чёрный хотбар)", cfg.customHotbar, accent); y += 30;
drawToggle(ctx, cx, y, cw, "Target HUD", cfg.targetHud, accent); y += 30;
drawToggle(ctx, cx, y, cw, "Keystrokes (WASD)", cfg.keystrokes, accent); y += 30;
drawToggle(ctx, cx, y, cw, "Счётчик CPS в Keystrokes", cfg.keystrokesCps, accent); y += 30;
drawToggle(ctx, cx, y, cw, "Кастомный прицел", cfg.customCrosshair, accent); y += 30;
drawToggle(ctx, cx, y, cw, "Хитмаркеры при ударе", cfg.hitMarkers, accent); y += 30;
drawToggle(ctx, cx, y, cw, "Jump Circles (3D-круги прыжка)", cfg.jumpCircles, accent); y += 30;
drawCycle(ctx, cx, y, cw, "Стиль круга", SunModels3D.JUMP_CIRCLE_NAMES[cfg.jumpCircleStyle], accent); y += 30;
drawToggle(ctx, cx, y, cw, "3D Trails (Шлейф за игроком)", cfg.playerTrails, accent); y += 30;
drawToggle(ctx, cx, y, cw, "China Hat (3D-нимб)", cfg.chinaHat, accent); y += 30;
drawCycle(ctx, cx, y, cw, "Стиль China Hat", SunModels3D.CHINA_HAT_NAMES[cfg.chinaHatStyle], accent); y += 30;
drawToggle(ctx, cx, y, cw, "Aura Rings (Орбиты)", cfg.auraRings, accent); y += 30;
drawCycle(ctx, cx, y, cw, "Target ESP", SunModels3D.TARGET_ESP_NAMES[cfg.targetEspStyle], accent); y += 30;
} else if (activeTab == 1) {
drawToggle(ctx, cx, y, cw, "Модуль Атмосферы", cfg.atmosphereEnabled, accent); y += 30;
drawToggle(ctx, cx, y, cw, "WorldLyrics (Слова трека в мире)", cfg.worldLyrics, accent); y += 30;
drawCycle(ctx, cx, y, cw, "Небо и 3D-Облака", SunModels3D.CUSTOM_SKY_NAMES[cfg.customSkyMode], accent); y += 30;
drawCycle(ctx, cx, y, cw, "Погода", SunVisualsClient.ATMO_WEATHER_NAMES[cfg.atmosphereWeatherMode], accent); y += 30;
drawToggle(ctx, cx, y, cw, "Текстура снега на блоках", cfg.snowOnBlocks, accent); y += 30;
drawToggle(ctx, cx, y, cw, "Независимый 3D-Туман", cfg.fogEnabled, accent); y += 30;
drawCycle(ctx, cx, y, cw, "Цвет тумана", cfg.fogColorMode == 0 ? "Как тема" : "Свой цвет", accent); y += 30;
drawColorSwatches(ctx, cx, y, cfg.fogCustomColor, cfg.fogColorMode == 1); y += 27;
drawSliderRow(ctx, cx, y, cw, "Плотность тумана", cfg.fogAlpha, accent); y += 30;
drawCycle(ctx, cx, y, cw, "Время суток", SunVisualsClient.TIME_NAMES[cfg.timePreset], accent); y += 30;
drawToggle(ctx, cx, y, cw, "Fullbright (Ночное зрение)", cfg.fullbright, accent); y += 30;
} else if (activeTab == 4) {
drawToggle(ctx, cx, y, cw, "Фразы после килла (AutoGG)", cfg.killSayEnabled, accent); y += 32;
drawCycle(ctx, cx, y, cw, "Пресет фразы", SunVisualsClient.KILL_PHRASE_PRESETS[cfg.killSayPreset], accent); y += 32;
SunVisualsClient.drawSmoothRect(ctx, cx, y, cw, 28, 11, typingPhrase ? 0xFF1E2233 : 0xFF131620);
String phraseDisplay = "Текст AutoGG: " + cfg.killSayCustom + (typingPhrase ? "|" : "");
SunVisualsClient.drawCleanText(ctx, this.client, this.client.textRenderer.trimToWidth(phraseDisplay, cw - 20), cx + 12, y + 10, 0xFFFFFFFF, false);
y += 36;
SunVisualsClient.drawCleanText(ctx, this.client, "Подсказка: кликни на поле выше, чтобы изменить текст (%player% = ник убитого)", cx + 6, y, 0xFF94A3B8, false);
y += 20;
} else if (activeTab == 5) {
drawToggle(ctx, cx, y, cw, "AutoSprint (Авто-бег)", cfg.autoSprint, accent); y += 30;
drawToggle(ctx, cx, y, cw, "Индикатор урона (-HP)", cfg.damageIndicator, accent); y += 30;
drawToggle(ctx, cx, y, cw, "Частицы при ударе", cfg.hitParticles, accent); y += 30;
drawToggle(ctx, cx, y, cw, "Entity ESP (Подсветка)", cfg.entityEsp, accent); y += 30;
drawToggle(ctx, cx, y, cw, "Low Fire (Без огня)", cfg.lowFire, accent); y += 30;
drawToggle(ctx, cx, y, cw, "No Hurt Cam (Без тряски)", cfg.noHurtCam, accent); y += 30;
drawCycle(ctx, cx, y, cw, "AI Питомец", SunVisualsClient.AI_PET_NAMES[cfg.aiPetType], accent); y += 30;
drawToggle(ctx, cx, y, cw, "Оптимизация 3D-шейдеров", cfg.optimizeVisuals, accent); y += 30;
} else if (activeTab == 6) {
String mName = cfg.themeMode == 0 ? "Пресет" : (cfg.themeMode == 1 ? "Свой цвет" : "RGB Перелив");
drawCycle(ctx, cx, y, cw, "Режим темы", mName, accent); y += 32;
for (int i = 0; SunVisualsClient.PRESET_COLORS.length > i; i++) {
int bx = cx + (i % 2) * (cw / 2 + 3);
int by = y + (i / 2) * 32;
boolean active = (cfg.themeMode == 0 && cfg.presetIndex == i);
SunVisualsClient.drawSmoothRect(ctx, bx, by, cw / 2 - 4, 26, 11, active ? (SunVisualsClient.PRESET_COLORS[i] | 0xFF000000) : 0xFF131620);
SunVisualsClient.drawCleanText(ctx, this.client, SunVisualsClient.PRESET_NAMES[i], bx + 12, by + 9, active ? 0xFF000000 : 0xFFE2E8F0, false);
}
y += 100;
for (int px = 0; cw > px; px += 4) {
ctx.fill(cx + px, y, cx + px + 4, y + 17, Color.HSBtoRGB(px / (float) cw, 0.85f, 1.0f) | 0xFF000000);
}
SunVisualsClient.drawSmoothRect(ctx, cx + (int) (cfg.customHue * (cw - 6)), y - 2, 6, 21, 3, 0xFFFFFFFF);
y += 26;
} else if (activeTab == 7) {
SunVisualsClient.drawSmoothRect(ctx, cx, y, cw - 86, 26, 11, typingProfile ? 0xFF1E2233 : 0xFF131620);
String profLabel = newProfileName.isEmpty() && !typingProfile ? "Имя нового профиля..." : newProfileName + (typingProfile ? "|" : "");
SunVisualsClient.drawCleanText(ctx, this.client, profLabel, cx + 12, y + 9, 0xFF94A3B8, false);
SunVisualsClient.drawSmoothRect(ctx, cx + cw - 80, y, 80, 26, 11, accent);
SunVisualsClient.drawCleanText(ctx, this.client, "Создать", cx + cw - 40, y + 9, 0xFF000000, true);
y += 36;
File[] files = SunVisualsClient.PROFILES_DIR.listFiles((dir, name) -> name.endsWith(".json"));
if (files != null) {
for (File f : files) {
String pName = f.getName().replace(".json", "");
boolean isAct = pName.equals(SunVisualsClient.activeProfileName);
SunVisualsClient.drawSmoothRect(ctx, cx, y, cw - 108, 25, 10, isAct ? 0xFF1B2030 : 0xFF131620);
SunVisualsClient.drawCleanText(ctx, this.client, pName, cx + 12, y + 8, isAct ? accent : 0xFFE2E8F0, false);
SunVisualsClient.drawSmoothRect(ctx, cx + cw - 102, y, 48, 25, 10, 0xFF1E2433);
SunVisualsClient.drawCleanText(ctx, this.client, "Save", cx + cw - 78, y + 8, 0xFFFFFFFF, true);
SunVisualsClient.drawSmoothRect(ctx, cx + cw - 50, y, 50, 25, 10, 0xFF3F151D);
SunVisualsClient.drawCleanText(ctx, this.client, "Del", cx + cw - 25, y + 8, 0xFFFCA5A5, true);
y += 29;
}
}
}
int totalContentH = y - startY;
maxScroll = Math.max(0, totalContentH - viewH + 12);
ctx.disableScissor();
drawScrollbar(ctx, wx + WIN_W - 8, cyStart, viewH, totalContentH, accent);
}
private void renderCosmeticsShowcase(DrawContext ctx, int cx, int cy, int cw, int viewH, int mouseX, int mouseY, int accent) {
var cfg = SunVisualsClient.cfg;
int leftW = 162;
int gridX = cx + leftW + 10;
int gridW = cw - leftW - 10;
drawToggle(ctx, cx, cy, leftW, "3D Cosmetics", cfg.cosmeticsEnabled, accent);
int boxY = cy + 32;
int boxH = 175;
SunVisualsClient.drawSmoothRect(ctx, cx, boxY, leftW, boxH, 12, 0xFF0E1017);
if (this.client.player != null) {
try {
InventoryScreen.drawEntity(ctx, cx + 10, boxY + 10, cx + leftW - 10, boxY + boxH - 18, 56, 0.0625f, mouseX, mouseY, this.client.player);
} catch (Throwable ignored) {}
}
SunVisualsClient.drawCleanText(ctx, this.client, "Покрути модель мышкой", cx + leftW / 2, boxY + boxH - 13, 0xFF64748B, true);
String[] subNames = {"Крылья", "Шляпа", "Плащ", "Питомец"};
int subW = (leftW - 4) / 2;
for (int s = 0; 4 > s; s++) {
int sx = cx + (s % 2) * (subW + 4);
int sy = cy + 214 + (s / 2) * 26;
boolean sel = (cosmeticSubTab == s);
SunVisualsClient.drawSmoothRect(ctx, sx, sy, subW, 22, 8, sel ? accent : 0xFF141722);
SunVisualsClient.drawCleanText(ctx, this.client, subNames[s], sx + subW / 2, sy + 7, sel ? 0xFF000000 : 0xFFCBD5E1, true);
}
int curMode = switch (cosmeticSubTab) {
case 0 -> cfg.wingColorMode;
case 1 -> cfg.hatColorMode;
case 2 -> cfg.capeColorMode;
default -> cfg.petColorMode;
};
int curCustom = switch (cosmeticSubTab) {
case 0 -> cfg.wingCustomColor;
case 1 -> cfg.hatCustomColor;
case 2 -> cfg.capeCustomColor;
default -> cfg.petCustomColor;
};
int colModeY = cy + 272;
SunVisualsClient.drawSmoothRect(ctx, cx, colModeY, leftW, 24, 9, 0xFF131620);
SunVisualsClient.drawCleanText(ctx, this.client, "Цвет: " + SunVisualsClient.COLOR_MODES[curMode], cx + leftW / 2, colModeY + 8, accent, true);
int palY = colModeY + 30;
for (int i = 0; SunVisualsClient.SWATCH_COLORS.length > i; i++) {
int sx = cx + (i % 4) * 41;
int sy = palY + (i / 4) * 24;
int c = SunVisualsClient.SWATCH_COLORS[i] | 0xFF000000;
if (curMode == 1 && c == (curCustom | 0xFF000000)) {
SunVisualsClient.drawSmoothRect(ctx, sx - 2, sy - 2, 40, 24, 6, 0xFFFFFFFF);
}
SunVisualsClient.drawSmoothRect(ctx, sx, sy, 36, 20, 5, c);
}
String[] items = switch (cosmeticSubTab) {
case 0 -> SunGeoEngine.GEO_WING_NAMES;
case 1 -> SunGeoEngine.GEO_HAT_NAMES;
case 2 -> SunGeoEngine.GEO_CAPE_NAMES;
default -> SunGeoEngine.GEO_PET_NAMES;
};
int selectedIdx = switch (cosmeticSubTab) {
case 0 -> cfg.wingType;
case 1 -> cfg.hatType;
case 2 -> cfg.capeType;
default -> cfg.petType;
};
ctx.enableScissor(gridX - 2, cy, gridX + gridW + 2, cy + viewH);
int cols = 3;
int gap = 8;
int cardW = (gridW - gap * (cols - 1)) / cols;
int cardH = 86;
for (int i = 0; items.length > i; i++) {
int col = i % cols;
int row = i / cols;
int bx = gridX + col * (cardW + gap);
int by = cy - scrollOffset + row * (cardH + gap);
boolean sel = (i == selectedIdx);
boolean hov = inside(mouseX, mouseY, bx, by, cardW, cardH);
if (sel) {
SunVisualsClient.drawSmoothRect(ctx, bx - 1, by - 1, cardW + 2, cardH + 2, 12, accent);
}
SunVisualsClient.drawSmoothRect(ctx, bx, by, cardW, cardH, 11, sel ? 0xFF1A151E : (hov ? 0xFF171A26 : 0xFF11131B));
int badgeCol = (i == 0) ? 0xFF475569 : (sel ? accent : SunModels3D.blendColor(accent, 0xFFFFFFFF, 0.35f) | 0xFF000000);
SunModels3D.drawPlayerBadge2D(ctx, bx + cardW / 2 - 16, by + 12, 32, badgeCol);
String title = this.client.textRenderer.trimToWidth(items[i], cardW - 10);
SunVisualsClient.drawCleanText(ctx, this.client, title, bx + cardW / 2, by + 54, sel ? 0xFFFFFFFF : 0xFFCBD5E1, true);
SunVisualsClient.drawCleanText(ctx, this.client, sel ? "ВЫБРАНО" : ("#" + i), bx + cardW / 2, by + 68, sel ? accent : 0xFF64748B, true);
}
int rows = (items.length + cols - 1) / cols;
int totalH = rows * (cardH + gap);
maxScroll = Math.max(0, totalH - viewH + 8);
ctx.disableScissor();
drawScrollbar(ctx, cx + cw + 4, cy, viewH, totalH, accent);
}
private void renderKillEffectsGrid(DrawContext ctx, int cx, int cy, int cw, int viewH, int mouseX, int mouseY, int accent) {
var cfg = SunVisualsClient.cfg;
SunVisualsClient.drawSmoothRect(ctx, cx, cy, 165, 24, 9, 0xFF131620);
SunVisualsClient.drawCleanText(ctx, this.client, "Цвет: " + SunVisualsClient.COLOR_MODES[cfg.killEffectColorMode], cx + 82, cy + 8, accent, true);
SunVisualsClient.drawSmoothRect(ctx, cx + 172, cy, 130, 24, 9, cfg.killEffectSounds ? 0xFF18221D : 0xFF131620);
SunVisualsClient.drawCleanText(ctx, this.client, "Звуки: " + (cfg.killEffectSounds ? "ВКЛ" : "ВЫКЛ"), cx + 237, cy + 8, cfg.killEffectSounds ? 0xFF34D399 : 0xFF94A3B8, true);
SunVisualsClient.drawSmoothRect(ctx, cx + 308, cy, cw - 308, 24, 9, accent);
SunVisualsClient.drawCleanText(ctx, this.client, "Тест Kill-анимации", cx + 308 + (cw - 308) / 2, cy + 8, 0xFF000000, true);
int row2Y = cy + 30;
for (int i = 0; SunVisualsClient.SWATCH_COLORS.length > i; i++) {
int sx = cx + i * 26;
int c = SunVisualsClient.SWATCH_COLORS[i] | 0xFF000000;
if (cfg.killEffectColorMode == 1 && c == (cfg.killEffectCustomColor | 0xFF000000)) {
SunVisualsClient.drawSmoothRect(ctx, sx - 2, row2Y - 2, 26, 22, 5, 0xFFFFFFFF);
}
SunVisualsClient.drawSmoothRect(ctx, sx, row2Y, 22, 18, 4, c);
}
int sliderX = cx + 216;
int sliderW = cw - 216;
SunVisualsClient.drawSmoothRect(ctx, sliderX, row2Y, sliderW, 18, 8, 0xFF131620);
float ratio = MathHelper.clamp((cfg.killEffectScale - 0.6f) / 1.1f, 0.0f, 1.0f);
SunVisualsClient.drawSmoothRect(ctx, sliderX + 2, row2Y + 2, Math.max(8, (int) ((sliderW - 4) * ratio)), 14, 6, accent);
SunVisualsClient.drawCleanText(ctx, this.client, String.format("Размер: %.1fx", cfg.killEffectScale), sliderX + sliderW / 2, row2Y + 5, 0xFFFFFFFF, true);
int gridY = cy + 56;
int gridH = viewH - 56;
ctx.enableScissor(cx - 2, gridY, cx + cw + 2, gridY + gridH);
int cols = 3;
int gap = 8;
int cardW = (cw - gap * (cols - 1)) / cols;
int cardH = 84;
for (int i = 0; SunModels3D.KILL_EFFECT_NAMES.length > i; i++) {
int col = i % cols;
int row = i / cols;
int bx = cx + col * (cardW + gap);
int by = gridY - scrollOffset + row * (cardH + gap);
boolean sel = (i == cfg.killEffectType);
boolean hov = inside(mouseX, mouseY, bx, by, cardW, cardH);
if (sel) {
SunVisualsClient.drawSmoothRect(ctx, bx - 1, by - 1, cardW + 2, cardH + 2, 12, accent);
}
SunVisualsClient.drawSmoothRect(ctx, bx, by, cardW, cardH, 11, sel ? 0xFF1A151E : (hov ? 0xFF171A26 : 0xFF11131B));
int iconCol = (i == 0) ? 0xFF475569 : (sel ? accent : SunModels3D.blendColor(accent, 0xFF38BDF8, (i % 4) * 0.25f) | 0xFF000000);
SunModels3D.drawPlayerBadge2D(ctx, bx + cardW / 2 - 15, by + 10, 30, iconCol);
String rawName = SunModels3D.KILL_EFFECT_NAMES[i].replaceFirst("^\\d+\\.\\s*", "");
String title = this.client.textRenderer.trimToWidth(rawName, cardW - 12);
SunVisualsClient.drawCleanText(ctx, this.client, title, bx + cardW / 2, by + 48, sel ? 0xFFFFFFFF : 0xFFCBD5E1, true);
String sub = (i == 15 && sel) ? ("Цвет: " + (cfg.shahedColorMode == 0 ? "Чёрный" : "Белый")) : (sel ? "АКТИВЕН" : "Нажми для выбора");
SunVisualsClient.drawCleanText(ctx, this.client, sub, bx + cardW / 2, by + 64, sel ? accent : 0xFF64748B, true);
}
int rows = (SunModels3D.KILL_EFFECT_NAMES.length + cols - 1) / cols;
int totalH = rows * (cardH + gap);
maxScroll = Math.max(0, totalH - gridH + 8);
ctx.disableScissor();
drawScrollbar(ctx, cx + cw + 4, gridY, gridH, totalH, accent);
}
private void drawScrollbar(DrawContext ctx, int x, int y, int viewH, int totalH, int accent) {
if (maxScroll <= 0) return;
int trackH = viewH - 6;
int thumbH = Math.max(24, (int) ((viewH / (float) totalH) * trackH));
int thumbY = y + 3 + (int) ((scrollOffset / (float) maxScroll) * (trackH - thumbH));
SunVisualsClient.drawSmoothRect(ctx, x, y + 3, 3, trackH, 2, 0xFF1A1E2B);
SunVisualsClient.drawSmoothRect(ctx, x, thumbY, 3, thumbH, 2, accent);
}
private void drawColorSwatches(DrawContext ctx, int x, int y, int selectedCol, boolean customActive) {
for (int i = 0; SunVisualsClient.SWATCH_COLORS.length > i; i++) {
int sx = x + 6 + i * 32;
int c = SunVisualsClient.SWATCH_COLORS[i] | 0xFF000000;
if (customActive && c == (selectedCol | 0xFF000000)) {
SunVisualsClient.drawSmoothRect(ctx, sx - 2, y - 2, 29, 24, 6, 0xFFFFFFFF);
}
SunVisualsClient.drawSmoothRect(ctx, sx, y, 25, 20, 5, c);
}
}
private void drawSliderRow(DrawContext ctx, int x, int y, int w, String label, float ratio, int accent) {
int solidAccent = accent | 0xFF000000;
SunVisualsClient.drawSmoothRect(ctx, x, y, w, 25, 11, 0xFF131620);
SunVisualsClient.drawCleanText(ctx, this.client, label, x + 12, y + 9, 0xFFE2E8F0, false);
int barX = x + 145;
int barW = w - 155;
SunVisualsClient.drawSmoothRect(ctx, barX, y + 9, barW, 6, 3, 0xFF1F2433);
SunVisualsClient.drawSmoothRect(ctx, barX, y + 9, Math.max(6, (int) (barW * ratio)), 6, 3, solidAccent);
}
private void drawToggle(DrawContext ctx, int x, int y, int w, String label, boolean state, int accent) {
int solidAccent = accent | 0xFF000000;
SunVisualsClient.drawSmoothRect(ctx, x, y, w, 25, 11, 0xFF131620);
SunVisualsClient.drawCleanText(ctx, this.client, label, x + 12, y + 9, 0xFFE2E8F0, false);
int pillX = x + w - 38;
int pillY = y + 6;
SunVisualsClient.drawSmoothRect(ctx, pillX, pillY, 28, 13, 6, state ? solidAccent : 0xFF232838);
SunVisualsClient.drawSmoothRect(ctx, state ? pillX + 15 : pillX + 2, pillY + 2, 9, 9, 4, state ? 0xFF000000 : 0xFF94A3B8);
}
private void drawCycle(DrawContext ctx, int x, int y, int w, String label, String value, int accent) {
int solidAccent = accent | 0xFF000000;
SunVisualsClient.drawSmoothRect(ctx, x, y, w, 25, 11, 0xFF131620);
SunVisualsClient.drawCleanText(ctx, this.client, label, x + 12, y + 9, 0xFFE2E8F0, false);
int maxValW = w - SunFont.getWidth(this.client, label) - 36;
String safeVal = this.client.textRenderer.trimToWidth(value, Math.max(60, maxValW));
SunVisualsClient.drawCleanText(ctx, this.client, safeVal, x + w - SunFont.getWidth(this.client, safeVal) - 12, y + 9, solidAccent, false);
}
}
