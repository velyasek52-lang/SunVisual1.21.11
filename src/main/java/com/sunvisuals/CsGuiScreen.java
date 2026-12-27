package com.sunvisuals;

import com.sunvisuals.core.VisualConfig;
import com.sunvisuals.render.AtmosphereAndTargetRenderer;
import com.sunvisuals.render.CosmeticsRenderer;
import com.sunvisuals.render.KillEffectsRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

public class CsGuiScreen extends Screen {

    private static final String[] MAIN_TABS = {
            "Cosmetics",
            "Kill Effects",
            "Visuals",
            "Atmosphere",
            "Media & Theme"
    };

    private static final String[] TAB_ICONS = {
            "✦", "⚔", "◈", "❄", "♪"
    };

    private static final String[] COSMETICS_SUBTABS = {
            "Крылья", "Нимбы", "Шапки", "ИИ-Петы", "Плащи", "3D-Мечи", "3D-Булавы"
    };

    private static final int[] ACCENT_THEMES = {
            0xFFFF5722, // Солнечный Оранжевый
            0xFF00E5FF, // Неоновый Циан
            0xFFD500F9, // Кибер-Фиолетовый
            0xFF00E676, // Изумрудный
            0xFFFF1744  // Алый
    };

    private static final String[] THEME_NAMES = {
            "Солнечный Оранжевый",
            "Неоновый Циан",
            "Кибер-Фиолетовый",
            "Изумрудный",
            "Алый"
    };

    private int activeTab = 0;
    private int cosmeticSubTab = 0;
    private int scrollOffset = 0;

    private int guiX, guiY;
    private final int guiW = 640;
    private final int guiH = 385;

    public CsGuiScreen() {
        super(Text.literal("SunVisuals ClickGUI"));
    }

    @Override
    protected void init() {
        super.init();
        this.guiX = (this.width - this.guiW) / 2;
        this.guiY = (this.height - this.guiH) / 2;
    }

    @Override
    public void close() {
        SunRender2D.spawnGuiShatter(guiX, guiY, guiW, guiH, VisualConfig.INSTANCE.accentColor);
        super.close();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);
        VisualConfig cfg = VisualConfig.INSTANCE;
        float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;

        // Левый скруглённый сайдбар с иконками + место под маскота снизу
        int sideW = 50;
        int sideX = guiX - sideW - 8;
        SunRender2D.drawRoundedRect(ctx, sideX, guiY, sideW, guiH, 14, 0xF00B0D14);
        SunRender2D.drawRoundedOutline(ctx, sideX, guiY, sideW, guiH, 14, 0x44FFFFFF);

        for (int i = 0; i < MAIN_TABS.length; i++) {
            int iy = guiY + 16 + i * 42;
            boolean sel = (i == activeTab);
            if (sel) {
                SunRender2D.drawRoundedRect(ctx, sideX + 7, iy, sideW - 14, 30, 9, (0xCC << 24) | (cfg.accentColor & 0x00FFFFFF));
            }
            SunFont.drawScaledText(ctx, client, TAB_ICONS[i], sideX + sideW / 2, iy + 10, 1.35f, sel ? 0xFFFFFFFF : 0xFF8C96A8, true);
        }

        // Место под маскота в нижнем уголке сайдбара
        int mascotY = guiY + guiH - 40;
        SunRender2D.drawRoundedRect(ctx, sideX + 7, mascotY, sideW - 14, 30, 9, 0xFF161A26);
        SunRender2D.drawRoundedOutline(ctx, sideX + 7, mascotY, sideW - 14, 30, 9, 0x44FF9E00);
        SunMenus.renderBrightSunLogo(ctx, sideX + sideW / 2, mascotY + 15, 8.0f, time, 1.0f);

        // Просторное скруглённое окно ClickGUI (640x385)
        SunRender2D.drawRoundedRect(ctx, guiX, guiY, guiW, guiH, 15, 0xF20B0D14);
        SunRender2D.drawRoundedOutline(ctx, guiX, guiY, guiW, guiH, 15, (0x77 << 24) | (cfg.accentColor & 0x00FFFFFF));

        SunFont.drawScaledText(ctx, client, "SUNVISUALS  •  " + MAIN_TABS[activeTab].toUpperCase(), guiX + 18, guiY + 12, 1.15f, 0xFFFFFFFF, false);

        boolean showPlayerPreview = (activeTab == 0 || activeTab == 1);
        int contentX = guiX + 12;
        int contentY = guiY + 34;
        int contentW = guiW - 24;
        int contentH = guiH - 46;

        if (showPlayerPreview) {
            int previewW = 185;
            SunRender2D.drawRoundedRect(ctx, contentX, contentY, previewW, contentH, 12, 0xFF080A0F);
            SunRender2D.drawRoundedOutline(ctx, contentX, contentY, previewW, contentH, 12, 0x22FFFFFF);
            renderPlayerPreviewBox(ctx, contentX, contentY, previewW, contentH, mouseX, mouseY, cfg);

            contentX += previewW + 10;
            contentW -= (previewW + 10);
        }

        SunRender2D.drawRoundedRect(ctx, contentX, contentY, contentW, contentH, 12, 0xFF0E1118);
        SunRender2D.drawRoundedOutline(ctx, contentX, contentY, contentW, contentH, 12, 0x22FFFFFF);

        switch (activeTab) {
            case 0 -> renderUnifiedCosmeticsTab(ctx, contentX, contentY, contentW, contentH, cfg);
            case 1 -> renderKillEffectsTab(ctx, contentX, contentY, contentW, contentH, cfg);
            case 2 -> renderUnifiedVisualsTab(ctx, contentX, contentY, contentW, cfg);
            case 3 -> renderAtmosphereTab(ctx, contentX, contentY, contentW, cfg);
            default -> renderMediaAndThemeTab(ctx, contentX, contentY, contentW, cfg);
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    private void renderPlayerPreviewBox(DrawContext ctx, int px, int py, int pw, int ph, int mouseX, int mouseY, VisualConfig cfg) {
        if (client == null || client.player == null) {
            SunFont.drawScaledText(ctx, client, "Зайдите в мир", px + pw / 2, py + ph / 2 - 4, 0.85f, 0xFF7A8599, true);
            return;
        }

        InventoryScreen.drawEntity(ctx, px + 8, py + 16, px + pw - 8, py + ph - 16, 66, 0.0625f, mouseX, mouseY, client.player);

        if (activeTab == 1 && cfg.killEffectsEnabled) {
            float dur = (cfg.killEffectId == 15 || cfg.killEffectId == 16) ? 3500.0f : 2200.0f;
            float prog = (System.currentTimeMillis() % (long) dur) / dur;

            MatrixStack ms = new MatrixStack();
            ms.push();
            ms.translate(px + pw / 2.0f, py + ph - 34.0f, 160.0f);
            ms.scale(30.0f, -30.0f, 30.0f);
            ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(14.0f));
            ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(22.0f));

            VertexConsumerProvider.Immediate imm = client.getBufferBuilders().getEntityVertexConsumers();
            KillEffectsRenderer.renderGuiPreview(ms, imm, cfg.killEffectId, prog);
            imm.draw();
            ms.pop();
        }
    }

    private void renderUnifiedCosmeticsTab(DrawContext ctx, int x, int y, int w, int h, VisualConfig cfg) {
        int subY = y + 8;
        int pillW = (w - 20 - (COSMETICS_SUBTABS.length - 1) * 4) / COSMETICS_SUBTABS.length;
        for (int i = 0; i < COSMETICS_SUBTABS.length; i++) {
            int sx = x + 10 + i * (pillW + 4);
            boolean sel = (i == cosmeticSubTab);
            SunRender2D.drawRoundedRect(ctx, sx, subY, pillW, 20, 6, sel ? cfg.accentColor : 0xFF161A26);
            SunFont.drawScaledText(ctx, client, COSMETICS_SUBTABS[i], sx + pillW / 2, subY + 6, 0.72f, sel ? 0xFFFFFFFF : 0xFFB0B8C8, true);
        }

        String[] names = switch (cosmeticSubTab) {
            case 0 -> CosmeticsRenderer.WINGS_NAMES;
            case 1 -> CosmeticsRenderer.HALO_NAMES;
            case 2 -> CosmeticsRenderer.HAT_NAMES;
            case 3 -> CosmeticsRenderer.AI_PET_NAMES;
            case 4 -> CosmeticsRenderer.CAPE_NAMES;
            case 5 -> new String[]{"1. Солнечный Клинок", "2. Катана", "3. Магическая Коса", "4. Неоновый Меч", "5. Экскалибур", "6. Кристальный Клинок"};
            default -> new String[]{"1. Солнечная Булава", "2. Молот Тора", "3. Кристальная Булава", "4. Неоновый Крушитель", "5. Огненная Палица"};
        };

        int currentSelected = getCosmeticValue(cosmeticSubTab, cfg);
        drawToggleBar(ctx, x + 10, y + 34, w - 20, "Снять предмет этой категории", currentSelected == 0);

        int gridTop = y + 62;
        int cols = 3, gap = 8;
        int cardW = (w - 20 - gap * (cols - 1)) / cols;
        int cardH = 72;

        for (int i = 0; i < names.length; i++) {
            int cx = x + 10 + (i % cols) * (cardW + gap);
            int cy = gridTop + (i / cols) * (cardH + gap) - scrollOffset;
            if (cy + cardH < gridTop || cy > y + h - 4) continue;

            boolean selected = (currentSelected == i + 1);
            SunRender2D.drawRoundedRect(ctx, cx, cy, cardW, cardH, 9, selected ? 0xFF1E2436 : 0xFF141822);
            SunRender2D.drawRoundedOutline(ctx, cx, cy, cardW, cardH, 9, selected ? cfg.accentColor : 0x22FFFFFF);

            if (client != null) {
                MatrixStack ms = new MatrixStack();
                ms.push();
                ms.translate(cx + cardW / 2.0f, cy + 32.0f, 120.0f);
                ms.scale(28.0f, -28.0f, 28.0f);
                ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(15.0f));
                VertexConsumerProvider.Immediate imm = client.getBufferBuilders().getEntityVertexConsumers();
                CosmeticsRenderer.renderCardPreview(ms, imm, cosmeticSubTab, i + 1);
                imm.draw();
                ms.pop();
            }

            SunFont.drawScaledText(ctx, client, names[i], cx + cardW / 2, cy + cardH - 12, 0.72f, selected ? 0xFFFFD54F : 0xFFD0D7E5, true);
        }
    }

    private void renderKillEffectsTab(DrawContext ctx, int x, int y, int w, int h, VisualConfig cfg) {
drawToggleBar(ctx, x + 10, y + 8, w - 20, "Килл-эффекты при убийстве", cfg.killEffectsEnabled);
int gridTop = y + 36;
int cols = 3, gap = 8;
int cardW = (w - 20 - gap * (cols - 1)) / cols;
int cardH = 72;
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
float previewProg = (time * 0.45f) % 1.0f;
for (int i = 0; i < 16; i++) {
int cx = x + 10 + (i % cols) * (cardW + gap);
int cy = gridTop + (i / cols) * (cardH + gap) - scrollOffset;
if (cy + cardH < gridTop || cy > y + h - 4) continue;
boolean selected = (cfg.killEffectId == i + 1);
SunRender2D.drawRoundedRect(ctx, cx, cy, cardW, cardH, 9, selected ? 0xFF1E2436 : 0xFF141822);
SunRender2D.drawRoundedOutline(ctx, cx, cy, cardW, cardH, 9, selected ? cfg.accentColor : 0x22FFFFFF);
if (client != null) {
MatrixStack ms = new MatrixStack();
ms.push();
ms.translate(cx + cardW / 2.0f, cy + cardH - 18.0f, 120.0f);
ms.scale(12.5f, -12.5f, 12.5f);
ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(16.0f));
ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 40.0f));
VertexConsumerProvider.Immediate imm = client.getBufferBuilders().getEntityVertexConsumers();
KillEffectsRenderer.renderGuiPreview(ms, imm, i + 1, previewProg);
imm.draw();
ms.pop();
}
SunFont.drawScaledText(ctx, client, KillEffectsRenderer.EFFECT_NAMES[i], cx + cardW / 2, cy + cardH - 12, 0.72f, selected ? 0xFFFFD54F : 0xFFD0D7E5, true);
}
}
/**
* Вкладка VISUALS: Punchy! 3D-Руки на 1-м месте + чистые названия без скобочек.
*/
private void renderUnifiedVisualsTab(DrawContext ctx, int x, int y, int w, VisualConfig cfg) {
int py = y + 10;
drawToggleBar(ctx, x + 12, py, w - 24, "Punchy! 3D-Руки", cfg.punchyHandsEnabled); py += 26;
String springLabel = cfg.punchySpringStiffness > 1.3f ? "Мощная" : (cfg.punchySpringStiffness < 0.8f ? "Мягкая" : "Стандарт");
drawCycleBar(ctx, x + 12, py, w - 24, "Пружина Punchy!: " + springLabel); py += 26;
drawToggleBar(ctx, x + 12, py, w - 24, "Jump Waves", cfg.jumpWavesEnabled); py += 26;
drawToggleBar(ctx, x + 12, py, w - 24, "Trails", cfg.trailsEnabled); py += 26;
drawToggleBar(ctx, x + 12, py, w - 24, "Hit Particles & Damage", cfg.hitParticlesEnabled); py += 26;
drawToggleBar(ctx, x + 12, py, w - 24, "China Hat", cfg.chinaHatEnabled); py += 26;
drawToggleBar(ctx, x + 12, py, w - 24, "Armor & Totem HUD", cfg.armorTotemHudEnabled); py += 26;
drawToggleBar(ctx, x + 12, py, w - 24, "TargetESP", cfg.targetEspEnabled); py += 26;
drawCycleBar(ctx, x + 12, py, w - 24, "Режим TargetESP: " + AtmosphereAndTargetRenderer.TARGET_ESP_MODES[MathHelper.clamp(cfg.targetEspMode - 1, 0, 6)]); py += 26;
drawToggleBar(ctx, x + 12, py, w - 24, "TargetHUD", cfg.targetHudEnabled);
}
private void renderAtmosphereTab(DrawContext ctx, int x, int y, int w, VisualConfig cfg) {
int py = y + 10;
drawToggleBar(ctx, x + 12, py, w - 24, "Белый снег", cfg.whiteSnowEnabled); py += 28;
drawCycleBar(ctx, x + 12, py, w - 24, "Дальность снега: " + cfg.snowRadius + " блоков"); py += 28;
drawToggleBar(ctx, x + 12, py, w - 24, "Кастомное Небо", cfg.customSkyEnabled); py += 28;
drawCycleBar(ctx, x + 12, py, w - 24, "Пресет неба: " + AtmosphereAndTargetRenderer.SKY_PRESETS[MathHelper.clamp(cfg.skyPreset - 1, 0, 4)]);
}
/**
* Вкладка MEDIA & THEME: только чистые настройки без PS5/Dynamic Island и без скобочек.
*/
private void renderMediaAndThemeTab(DrawContext ctx, int x, int y, int w, VisualConfig cfg) {
int py = y + 10;
drawToggleBar(ctx, x + 12, py, w - 24, "World Lyrics", cfg.worldLyricsEnabled); py += 28;
drawToggleBar(ctx, x + 12, py, w - 24, "Kill Phrases", cfg.killPhrasesEnabled); py += 28;
drawToggleBar(ctx, x + 12, py, w - 24, "Отправлять Kill Phrases в чат", cfg.killPhrasesSendToChat); py += 28;
String phrasePreview = (cfg.selectedPhraseIndex == 0) ? "Случайная фраза" : KillEffectsRenderer.DEFAULT_PHRASES[MathHelper.clamp(cfg.selectedPhraseIndex - 1, 0, KillEffectsRenderer.DEFAULT_PHRASES.length - 1)];
drawCycleBar(ctx, x + 12, py, w - 24, "Активная фраза: " + phrasePreview); py += 28;
int themeIdx = 0;
for (int i = 0; i < ACCENT_THEMES.length; i++) {
if (ACCENT_THEMES[i] == cfg.accentColor) { themeIdx = i; break; }
}
drawCycleBar(ctx, x + 12, py, w - 24, "Акцентная тема клиента: " + THEME_NAMES[themeIdx]);
}
@Override
public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
int maxScroll = (activeTab == 0 || activeTab == 1) ? 180 : 0;
scrollOffset = MathHelper.clamp(scrollOffset - (int) (verticalAmount * 24), 0, maxScroll);
return true;
}
@Override
public boolean mouseClicked(Click click, boolean doubled) {
if (click.button() != 0) return super.mouseClicked(click, doubled);
double mx = click.x(), my = click.y();
VisualConfig cfg = VisualConfig.INSTANCE;
int sideW = 50;
int sideX = guiX - sideW - 8;
for (int i = 0; i < MAIN_TABS.length; i++) {
int iy = guiY + 16 + i * 42;
if (isHov(mx, my, sideX + 5, iy, sideW - 10, 30)) {
activeTab = i;
scrollOffset = 0;
return true;
}
}
boolean showPlayerPreview = (activeTab == 0 || activeTab == 1);
int contentX = guiX + 12 + (showPlayerPreview ? 195 : 0);
int contentY = guiY + 34;
int contentW = guiW - 24 - (showPlayerPreview ? 195 : 0);
int contentH = guiH - 46;
if (activeTab == 0) {
int subY = contentY + 8;
int pillW = (contentW - 20 - (COSMETICS_SUBTABS.length - 1) * 4) / COSMETICS_SUBTABS.length;
for (int i = 0; i < COSMETICS_SUBTABS.length; i++) {
int sx = contentX + 10 + i * (pillW + 4);
if (isHov(mx, my, sx, subY, pillW, 20)) {
cosmeticSubTab = i;
scrollOffset = 0;
return true;
}
}
if (isHov(mx, my, contentX + 10, contentY + 34, contentW - 20, 22)) {
setCosmeticValue(cosmeticSubTab, 0, cfg);
VisualConfig.save();
return true;
}
int maxItems = switch (cosmeticSubTab) {
case 3 -> 4;
case 5 -> 6;
case 6 -> 5;
default -> 15;
};
int gridTop = contentY + 62;
int cols = 3, gap = 8;
int cardW = (contentW - 20 - gap * (cols - 1)) / cols;
int cardH = 72;
for (int i = 0; i < maxItems; i++) {
int cx = contentX + 10 + (i % cols) * (cardW + gap);
int cy = gridTop + (i / cols) * (cardH + gap) - scrollOffset;
if (cy + cardH >= gridTop && cy <= contentY + contentH && isHov(mx, my, cx, cy, cardW, cardH)) {
int cur = getCosmeticValue(cosmeticSubTab, cfg);
setCosmeticValue(cosmeticSubTab, (cur == i + 1) ? 0 : (i + 1), cfg);
VisualConfig.save();
return true;
}
}
} else if (activeTab == 1) {
if (isHov(mx, my, contentX + 10, contentY + 8, contentW - 20, 22)) {
cfg.killEffectsEnabled = !cfg.killEffectsEnabled;
VisualConfig.save();
return true;
}
int gridTop = contentY + 36;
int cols = 3, gap = 8;
int cardW = (contentW - 20 - gap * (cols - 1)) / cols;
int cardH = 72;
for (int i = 0; i < 16; i++) {
int cx = contentX + 10 + (i % cols) * (cardW + gap);
int cy = gridTop + (i / cols) * (cardH + gap) - scrollOffset;
if (cy + cardH >= gridTop && cy <= contentY + contentH && isHov(mx, my, cx, cy, cardW, cardH)) {
cfg.killEffectId = i + 1;
cfg.killEffectsEnabled = true;
VisualConfig.save();
return true;
}
}
} else if (activeTab == 2) {
int py = contentY + 10;
if (isHov(mx, my, contentX + 12, py, contentW - 24, 22)) { cfg.punchyHandsEnabled = !cfg.punchyHandsEnabled; VisualConfig.save(); return true; } py += 26;
if (isHov(mx, my, contentX + 12, py, contentW - 24, 22)) {
cfg.punchySpringStiffness = (cfg.punchySpringStiffness < 0.8f) ? 1.0f : (cfg.punchySpringStiffness < 1.3f ? 1.6f : 0.6f);
VisualConfig.save();
return true;
} py += 26;
if (isHov(mx, my, contentX + 12, py, contentW - 24, 22)) { cfg.jumpWavesEnabled = !cfg.jumpWavesEnabled; VisualConfig.save(); return true; } py += 26;
if (isHov(mx, my, contentX + 12, py, contentW - 24, 22)) { cfg.trailsEnabled = !cfg.trailsEnabled; VisualConfig.save(); return true; } py += 26;
if (isHov(mx, my, contentX + 12, py, contentW - 24, 22)) { cfg.hitParticlesEnabled = !cfg.hitParticlesEnabled; VisualConfig.save(); return true; } py += 26;
if (isHov(mx, my, contentX + 12, py, contentW - 24, 22)) { cfg.chinaHatEnabled = !cfg.chinaHatEnabled; VisualConfig.save(); return true; } py += 26;
if (isHov(mx, my, contentX + 12, py, contentW - 24, 22)) { cfg.armorTotemHudEnabled = !cfg.armorTotemHudEnabled; VisualConfig.save(); return true; } py += 26;
if (isHov(mx, my, contentX + 12, py, contentW - 24, 22)) { cfg.targetEspEnabled = !cfg.targetEspEnabled; VisualConfig.save(); return true; } py += 26;
if (isHov(mx, my, contentX + 12, py, contentW - 24, 22)) { cfg.targetEspMode = (cfg.targetEspMode % 7) + 1; VisualConfig.save(); return true; } py += 26;
if (isHov(mx, my, contentX + 12, py, contentW - 24, 22)) { cfg.targetHudEnabled = !cfg.targetHudEnabled; VisualConfig.save(); return true; }
} else if (activeTab == 3) {
int py = contentY + 10;
if (isHov(mx, my, contentX + 12, py, contentW - 24, 22)) { cfg.whiteSnowEnabled = !cfg.whiteSnowEnabled; VisualConfig.save(); return true; } py += 28;
if (isHov(mx, my, contentX + 12, py, contentW - 24, 22)) {
cfg.snowRadius = (cfg.snowRadius >= 1000) ? 256 : (cfg.snowRadius + 256);
if (cfg.snowRadius > 1000) cfg.snowRadius = 1000;
VisualConfig.save();
return true;
} py += 28;
if (isHov(mx, my, contentX + 12, py, contentW - 24, 22)) { cfg.customSkyEnabled = !cfg.customSkyEnabled; VisualConfig.save(); return true; } py += 28;
if (isHov(mx, my, contentX + 12, py, contentW - 24, 22)) { cfg.skyPreset = (cfg.skyPreset % 5) + 1; VisualConfig.save(); return true; }
} else {
int py = contentY + 10;
if (isHov(mx, my, contentX + 12, py, contentW - 24, 22)) { cfg.worldLyricsEnabled = !cfg.worldLyricsEnabled; VisualConfig.save(); return true; } py += 28;
if (isHov(mx, my, contentX + 12, py, contentW - 24, 22)) { cfg.killPhrasesEnabled = !cfg.killPhrasesEnabled; VisualConfig.save(); return true; } py += 28;
if (isHov(mx, my, contentX + 12, py, contentW - 24, 22)) { cfg.killPhrasesSendToChat = !cfg.killPhrasesSendToChat; VisualConfig.save(); return true; } py += 28;
if (isHov(mx, my, contentX + 12, py, contentW - 24, 22)) { cfg.selectedPhraseIndex = (cfg.selectedPhraseIndex + 1) % (KillEffectsRenderer.DEFAULT_PHRASES.length + 1); VisualConfig.save(); return true; } py += 28;
if (isHov(mx, my, contentX + 12, py, contentW - 24, 22)) {
int idx = 0;
for (int i = 0; i < ACCENT_THEMES.length; i++) {
if (ACCENT_THEMES[i] == cfg.accentColor) { idx = i; break; }
}
cfg.accentColor = ACCENT_THEMES[(idx + 1) % ACCENT_THEMES.length];
cfg.targetEspColor = cfg.accentColor;
VisualConfig.save();
return true;
}
}
return super.mouseClicked(click, doubled);
}
private int getCosmeticValue(int sub, VisualConfig cfg) {
return switch (sub) {
case 0 -> cfg.selectedWings;
case 1 -> cfg.selectedHalo;
case 2 -> cfg.selectedHat;
case 3 -> cfg.selectedPet;
case 4 -> cfg.selectedCape;
case 5 -> cfg.customSwordStyle;
default -> cfg.customMaceStyle;
};
}
private void setCosmeticValue(int sub, int val, VisualConfig cfg) {
switch (sub) {
case 0 -> cfg.selectedWings = val;
case 1 -> cfg.selectedHalo = val;
case 2 -> cfg.selectedHat = val;
case 3 -> cfg.selectedPet = val;
case 4 -> cfg.selectedCape = val;
case 5 -> cfg.customSwordStyle = val;
default -> cfg.customMaceStyle = val;
}
}
private void drawToggleBar(DrawContext ctx, int x, int y, int w, String text, boolean state) {
SunRender2D.drawRoundedRect(ctx, x, y, w, 22, 6, 0xFF151924);
SunFont.drawScaledText(ctx, client, text, x + 10, y + 7, 0.82f, 0xFFE6ECF5, false);
SunRender2D.drawRoundedRect(ctx, x + w - 40, y + 5, 34, 12, 6, state ? VisualConfig.INSTANCE.accentColor : 0xFF343B4C);
SunFont.drawScaledText(ctx, client, state ? "ВКЛ" : "ВЫКЛ", x + w - 23, y + 7, 0.72f, 0xFFFFFFFF, true);
}
private void drawCycleBar(DrawContext ctx, int x, int y, int w, String text) {
SunRender2D.drawRoundedRect(ctx, x, y, w, 22, 6, 0xFF181D2B);
SunRender2D.drawRoundedOutline(ctx, x, y, w, 22, 6, 0x33FF9E00);
SunFont.drawScaledText(ctx, client, text, x + 10, y + 7, 0.82f, 0xFFFFD54F, false);
}
private boolean isHov(double mx, double my, int x, int y, int w, int h) {
return mx >= x && mx <= x + w && my >= y && my <= y + h;
}
@Override
public boolean shouldPause() {
return false;
}
}
