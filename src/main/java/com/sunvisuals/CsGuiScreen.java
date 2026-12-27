package com.sunvisuals;

import com.sunvisuals.core.VisualConfig;
import com.sunvisuals.render.AtmosphereAndTargetRenderer;
import com.sunvisuals.render.CosmeticsRenderer;
import com.sunvisuals.render.HandsAndWeaponsRenderer;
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

    // 5 основных категорий в левом боковом сайдбаре (как на 2-м фото)
    private static final String[] MAIN_TABS = {
            "Cosmetics",
            "Kill Effects",
            "Visuals",
            "Atmosphere",
            "Media & HUD"
    };

    private static final String[] TAB_ICONS = {
            "✦", "⚔", "◈", "❄", "♪"
    };

    // Подвкладки внутри единой вкладки Cosmetics
    private static final String[] COSMETICS_SUBTABS = {
            "Крылья", "Нимбы", "Шапки", "ИИ-Петы", "Плащи", "3D-Мечи", "3D-Булавы"
    };

    private int activeTab = 0;
    private int cosmeticSubTab = 0;
    private int scrollOffset = 0;

    private int guiX, guiY;
    private final int guiW = 550;
    private final int guiH = 335;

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
        // При закрытии ClickGUI запускаем разлёт окна на ~150 вращающихся осколков!
        SunRender2D.spawnGuiShatter(guiX, guiY, guiW, guiH, VisualConfig.INSTANCE.accentColor);
        super.close();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);
        VisualConfig cfg = VisualConfig.INSTANCE;
        float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;

        // 1. Узкий боковой сайдбар слева (в стиле 2-го фото) + маскот в нижнем уголке
        int sideW = 46;
        int sideX = guiX - sideW - 6;
        SunRender2D.drawRoundedRect(ctx, sideX, guiY, sideW, guiH, 12, 0xF00B0D14);
        SunRender2D.drawRoundedOutline(ctx, sideX, guiY, sideW, guiH, 12, 0x44FFFFFF);

        for (int i = 0; i < MAIN_TABS.length; i++) {
            int iy = guiY + 14 + i * 38;
            boolean sel = (i == activeTab);
            if (sel) {
                SunRender2D.drawRoundedRect(ctx, sideX + 6, iy, sideW - 12, 28, 8, (0xCC << 24) | (cfg.accentColor & 0x00FFFFFF));
            }
            SunFont.drawScaledText(ctx, client, TAB_ICONS[i], sideX + sideW / 2, iy + 9, 1.25f, sel ? 0xFFFFFFFF : 0xFF8C96A8, true);
        }

        // Место под ИИ-маскота в нижнем уголке сайдбара
        int mascotY = guiY + guiH - 36;
        SunRender2D.drawRoundedRect(ctx, sideX + 6, mascotY, sideW - 12, 28, 8, 0xFF161A26);
        SunRender2D.drawRoundedOutline(ctx, sideX + 6, mascotY, sideW - 12, 28, 8, 0x44FF9E00);
        SunMenus.renderBrightSunLogo(ctx, sideX + sideW / 2, mascotY + 14, 7.5f, time, 1.0f);

        // 2. Основное скруглённое окно ClickGUI
        SunRender2D.drawRoundedRect(ctx, guiX, guiY, guiW, guiH, 14, 0xF20B0D14);
        SunRender2D.drawRoundedOutline(ctx, guiX, guiY, guiW, guiH, 14, (0x77 << 24) | (cfg.accentColor & 0x00FFFFFF));

        // Верхняя шапка (без лишнего логотипа, чистый стиль)
        SunFont.drawScaledText(ctx, client, "SUNVISUALS  •  " + MAIN_TABS[activeTab].toUpperCase(), guiX + 16, guiY + 11, 1.05f, 0xFFFFFFFF, false);
        SunFont.drawScaledText(ctx, client, "[ESC — Закрыть]", guiX + guiW - 92, guiY + 12, 0.78f, 0xFF7A8599, false);

        // 3. 3D-превью игрока показываем ТОЛЬКО во вкладках Cosmetics (0) и Kill Effects (1)!
        boolean showPlayerPreview = (activeTab == 0 || activeTab == 1);
        int contentX = guiX + 10;
        int contentY = guiY + 30;
        int contentW = guiW - 20;
        int contentH = guiH - 40;

        if (showPlayerPreview) {
            int previewW = 158;
            SunRender2D.drawRoundedRect(ctx, contentX, contentY, previewW, contentH, 10, 0xFF080A0F);
            SunRender2D.drawRoundedOutline(ctx, contentX, contentY, previewW, contentH, 10, 0x22FFFFFF);
            renderPlayerPreviewBox(ctx, contentX, contentY, previewW, contentH, mouseX, mouseY, cfg);

            contentX += previewW + 8;
            contentW -= (previewW + 8);
        }

        SunRender2D.drawRoundedRect(ctx, contentX, contentY, contentW, contentH, 10, 0xFF0E1118);
        SunRender2D.drawRoundedOutline(ctx, contentX, contentY, contentW, contentH, 10, 0x22FFFFFF);

        switch (activeTab) {
            case 0 -> renderUnifiedCosmeticsTab(ctx, contentX, contentY, contentW, contentH, cfg);
            case 1 -> renderKillEffectsTab(ctx, contentX, contentY, contentW, contentH, cfg);
            case 2 -> renderUnifiedVisualsTab(ctx, contentX, contentY, contentW, cfg);
            case 3 -> renderAtmosphereTab(ctx, contentX, contentY, contentW, cfg);
            default -> renderMediaAndHudTab(ctx, contentX, contentY, contentW, cfg);
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    private void renderPlayerPreviewBox(DrawContext ctx, int px, int py, int pw, int ph, int mouseX, int mouseY, VisualConfig cfg) {
        if (client == null || client.player == null) {
            SunFont.drawScaledText(ctx, client, "Зайдите в мир", px + pw / 2, py + ph / 2 - 4, 0.78f, 0xFF7A8599, true);
            return;
        }

        // Живой игрок в центре окна превью
        InventoryScreen.drawEntity(ctx, px + 6, py + 18, px + pw - 6, py + ph - 18, 56, 0.0625f, mouseX, mouseY, client.player);

        // В Cosmetics подсвечиваем, что надето; в Kill Effects — крутим превью выбранного эффекта (Шахед, Варден, Цепи и т.д.)
        if (activeTab == 0) {
            SunFont.drawScaledText(ctx, client, "3D-Превью Cosmetics", px + pw / 2, py + ph - 14, 0.72f, 0xFFFFD54F, true);
        } else if (activeTab == 1 && cfg.killEffectsEnabled) {
            float dur = (cfg.killEffectId == 15 || cfg.killEffectId == 16) ? 3500.0f : 2200.0f;
            float prog = (System.currentTimeMillis() % (long) dur) / dur;

            MatrixStack ms = new MatrixStack();
            ms.push();
            ms.translate(px + pw / 2.0f, py + ph - 32.0f, 160.0f);
            ms.scale(26.0f, -26.0f, 26.0f);
            ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(14.0f));
            ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(22.0f));

            VertexConsumerProvider.Immediate imm = client.getBufferBuilders().getEntityVertexConsumers();
            KillEffectsRenderer.renderGuiPreview(ms, imm, cfg.killEffectId, prog);
            imm.draw();
            ms.pop();

            SunFont.drawScaledText(ctx, client, KillEffectsRenderer.EFFECT_NAMES[cfg.killEffectId - 1], px + pw / 2, py + ph - 14, 0.72f, 0xFFFFD54F, true);
        }
    }

    /**
     * 1. ЕДИНАЯ ВКЛАДКА COSMETICS (Крылья, Нимбы, Шапки/Ушки, 4 ИИ-Пета, Плащи, 3D-Мечи, 3D-Булавы)
     */
    private void renderUnifiedCosmeticsTab(DrawContext ctx, int x, int y, int w, int h, VisualConfig cfg) {
        // Верхняя скруглённая панель подвкладок
        int subY = y + 6;
        int pillW = (w - 16 - (COSMETICS_SUBTABS.length - 1) * 3) / COSMETICS_SUBTABS.length;
        for (int i = 0; i < COSMETICS_SUBTABS.length; i++) {
            int sx = x + 8 + i * (pillW + 3);
            boolean sel = (i == cosmeticSubTab);
            SunRender2D.drawRoundedRect(ctx, sx, subY, pillW, 18, 5, sel ? cfg.accentColor : 0xFF161A26);
            SunFont.drawScaledText(ctx, client, COSMETICS_SUBTABS[i], sx + pillW / 2, subY + 5, 0.65f, sel ? 0xFFFFFFFF : 0xFFB0B8C8, true);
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
        drawToggleBar(ctx, x + 8, y + 28, w - 16, "Снять предмет этой категории (Ваниль / Выкл)", currentSelected == 0);

        int gridTop = y + 52;
        int cols = 3, gap = 6;
        int cardW = (w - 16 - gap * (cols - 1)) / cols;
        int cardH = 62;

        for (int i = 0; i < names.length; i++) {
            int cx = x + 8 + (i % cols) * (cardW + gap);
            int cy = gridTop + (i / cols) * (cardH + gap) - scrollOffset;
            if (cy + cardH < gridTop || cy > y + h - 4) continue;

            boolean selected = (currentSelected == i + 1);
            SunRender2D.drawRoundedRect(ctx, cx, cy, cardW, cardH, 8, selected ? 0xFF1E2436 : 0xFF141822);
            SunRender2D.drawRoundedOutline(ctx, cx, cy, cardW, cardH, 8, selected ? cfg.accentColor : 0x22FFFFFF);

            if (client != null) {
                MatrixStack ms = new MatrixStack();
                ms.push();
                ms.translate(cx + cardW / 2.0f, cy + 28.0f, 120.0f);
                ms.scale(25.0f, -25.0f, 25.0f);
                ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(15.0f));
VertexConsumerProvider.Immediate imm = client.getBufferBuilders().getEntityVertexConsumers();
CosmeticsRenderer.renderCardPreview(ms, imm, cosmeticSubTab, i + 1);
imm.draw();
ms.pop();
}
SunFont.drawScaledText(ctx, client, names[i], cx + cardW / 2, cy + cardH - 11, 0.66f, selected ? 0xFFFFD54F : 0xFFD0D7E5, true);
}
}
/**
* 2. ВКЛАДКА KILL EFFECTS (16 эффектов с 3D-превью)
*/
private void renderKillEffectsTab(DrawContext ctx, int x, int y, int w, int h, VisualConfig cfg) {
drawToggleBar(ctx, x + 8, y + 6, w - 16, "Килл-эффекты при убийстве (мобы и игроки)", cfg.killEffectsEnabled);
int gridTop = y + 30;
int cols = 3, gap = 6;
int cardW = (w - 16 - gap * (cols - 1)) / cols;
int cardH = 62;
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
float previewProg = (time * 0.45f) % 1.0f;
for (int i = 0; i < 16; i++) {
int cx = x + 8 + (i % cols) * (cardW + gap);
int cy = gridTop + (i / cols) * (cardH + gap) - scrollOffset;
if (cy + cardH < gridTop || cy > y + h - 4) continue;
boolean selected = (cfg.killEffectId == i + 1);
SunRender2D.drawRoundedRect(ctx, cx, cy, cardW, cardH, 8, selected ? 0xFF1E2436 : 0xFF141822);
SunRender2D.drawRoundedOutline(ctx, cx, cy, cardW, cardH, 8, selected ? cfg.accentColor : 0x22FFFFFF);
if (client != null) {
MatrixStack ms = new MatrixStack();
ms.push();
ms.translate(cx + cardW / 2.0f, cy + cardH - 16.0f, 120.0f);
ms.scale(11.0f, -11.0f, 11.0f);
ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(16.0f));
ms.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 40.0f));
VertexConsumerProvider.Immediate imm = client.getBufferBuilders().getEntityVertexConsumers();
KillEffectsRenderer.renderGuiPreview(ms, imm, i + 1, previewProg);
imm.draw();
ms.pop();
}
SunFont.drawScaledText(ctx, client, KillEffectsRenderer.EFFECT_NAMES[i], cx + cardW / 2, cy + cardH - 11, 0.66f, selected ? 0xFFFFD54F : 0xFFD0D7E5, true);
}
}
/**
* 3. ЕДИНАЯ ВКЛАДКА VISUALS (Волны при прыжке, Шлейфы, Урон, China Hat, Броня/Тотемы, Punchy!, 7 режимов TargetESP, TargetHUD)
*/
private void renderUnifiedVisualsTab(DrawContext ctx, int x, int y, int w, VisualConfig cfg) {
int py = y + 8;
drawToggleBar(ctx, x + 8, py, w - 16, "Jump Waves (Многослойные волны при прыжке)", cfg.jumpWavesEnabled); py += 24;
drawToggleBar(ctx, x + 8, py, w - 16, "Trails (Светящийся шлейф за игроком)", cfg.trailsEnabled); py += 24;
drawToggleBar(ctx, x + 8, py, w - 16, "Hit Particles & Damage Popups (Искры и урон при ударе)", cfg.hitParticlesEnabled); py += 24;
drawToggleBar(ctx, x + 8, py, w - 16, "China Hat (Переливающаяся конусная шляпа)", cfg.chinaHatEnabled); py += 24;
drawToggleBar(ctx, x + 8, py, w - 16, "Armor & Totem HUD (Скруглённый индикатор тотемов)", cfg.armorTotemHudEnabled); py += 24;
drawToggleBar(ctx, x + 8, py, w - 16, "Punchy! 3D-Руки (Пружинная физика и инерция удара)", cfg.punchyHandsEnabled); py += 24;
drawToggleBar(ctx, x + 8, py, w - 16, "TargetESP (Подсветка атакуемой цели в 3D-мире)", cfg.targetEspEnabled); py += 24;
drawCycleBar(ctx, x + 8, py, w - 16, "Режим TargetESP: " + AtmosphereAndTargetRenderer.TARGET_ESP_MODES[MathHelper.clamp(cfg.targetEspMode - 1, 0, 6)]); py += 24;
drawToggleBar(ctx, x + 8, py, w - 16, "Скруглённый TargetHUD (Полоска HP цели на экране)", cfg.targetHudEnabled);
}
/**
* 4. ВКЛАДКА ATMOSPHERE (Снег на 1000 блоков без пещер + Панорамное небо)
*/
private void renderAtmosphereTab(DrawContext ctx, int x, int y, int w, VisualConfig cfg) {
int py = y + 8;
drawToggleBar(ctx, x + 8, py, w - 16, "Белый снег до горизонта (без пещер и травы)", cfg.whiteSnowEnabled); py += 26;
drawCycleBar(ctx, x + 8, py, w - 16, "Дальность снега: " + cfg.snowRadius + " блоков (до 1000)"); py += 26;
drawToggleBar(ctx, x + 8, py, w - 16, "Кастомное панорамное Небо со звёздами", cfg.customSkyEnabled); py += 26;
drawCycleBar(ctx, x + 8, py, w - 16, "Пресет неба: " + AtmosphereAndTargetRenderer.SKY_PRESETS[MathHelper.clamp(cfg.skyPreset - 1, 0, 4)]);
}
/**
* 5. ВКЛАДКА MEDIA & HUD (Dynamic Island, World Lyrics, Kill Phrases, PS5-меню)
*/
private void renderMediaAndHudTab(DrawContext ctx, int x, int y, int w, VisualConfig cfg) {
int py = y + 8;
drawToggleBar(ctx, x + 8, py, w - 16, "Dynamic Island (Время • MS • FPS • BPS + Музыка)", cfg.dynamicIslandEnabled); py += 25;
drawToggleBar(ctx, x + 8, py, w - 16, "World Lyrics (Слова песни над игроком, без перекрытия ника)", cfg.worldLyricsEnabled); py += 25;
drawToggleBar(ctx, x + 8, py, w - 16, "Kill Phrases (Красивые фразы после убийства)", cfg.killPhrasesEnabled); py += 25;
drawToggleBar(ctx, x + 8, py, w - 16, "Отправлять Kill Phrases в общий чат", cfg.killPhrasesSendToChat); py += 25;
String phrasePreview = (cfg.selectedPhraseIndex == 0) ? "Случайная фраза" : KillEffectsRenderer.DEFAULT_PHRASES[MathHelper.clamp(cfg.selectedPhraseIndex - 1, 0, KillEffectsRenderer.DEFAULT_PHRASES.length - 1)];
drawCycleBar(ctx, x + 8, py, w - 16, "Активная фраза: " + phrasePreview); py += 25;
drawToggleBar(ctx, x + 8, py, w - 16, "PS5-меню выбора миров и серверов", cfg.ps5MenusEnabled);
}
@Override
public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
int maxScroll = (activeTab == 0 || activeTab == 1) ? 160 : 0;
scrollOffset = MathHelper.clamp(scrollOffset - (int) (verticalAmount * 22), 0, maxScroll);
return true;
}
@Override
public boolean mouseClicked(Click click, boolean doubled) {
if (click.button() != 0) return super.mouseClicked(click, doubled);
double mx = click.x(), my = click.y();
VisualConfig cfg = VisualConfig.INSTANCE;
// Клик по иконкам левого бокового сайдбара
int sideW = 46;
int sideX = guiX - sideW - 6;
for (int i = 0; i < MAIN_TABS.length; i++) {
int iy = guiY + 14 + i * 38;
if (isHov(mx, my, sideX + 4, iy, sideW - 8, 28)) {
activeTab = i;
scrollOffset = 0;
return true;
}
}
boolean showPlayerPreview = (activeTab == 0 || activeTab == 1);
int contentX = guiX + 10 + (showPlayerPreview ? 166 : 0);
int contentY = guiY + 30;
int contentW = guiW - 20 - (showPlayerPreview ? 166 : 0);
int contentH = guiH - 40;
if (activeTab == 0) {
// Подвкладки внутри Cosmetics
int subY = contentY + 6;
int pillW = (contentW - 16 - (COSMETICS_SUBTABS.length - 1) * 3) / COSMETICS_SUBTABS.length;
for (int i = 0; i < COSMETICS_SUBTABS.length; i++) {
int sx = contentX + 8 + i * (pillW + 3);
if (isHov(mx, my, sx, subY, pillW, 18)) {
cosmeticSubTab = i;
scrollOffset = 0;
return true;
}
}
if (isHov(mx, my, contentX + 8, contentY + 28, contentW - 16, 20)) {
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
int gridTop = contentY + 52;
int cols = 3, gap = 6;
int cardW = (contentW - 16 - gap * (cols - 1)) / cols;
int cardH = 62;
for (int i = 0; i < maxItems; i++) {
int cx = contentX + 8 + (i % cols) * (cardW + gap);
int cy = gridTop + (i / cols) * (cardH + gap) - scrollOffset;
if (cy + cardH >= gridTop && cy <= contentY + contentH && isHov(mx, my, cx, cy, cardW, cardH)) {
int cur = getCosmeticValue(cosmeticSubTab, cfg);
setCosmeticValue(cosmeticSubTab, (cur == i + 1) ? 0 : (i + 1), cfg);
VisualConfig.save();
return true;
}
}
} else if (activeTab == 1) {
if (isHov(mx, my, contentX + 8, contentY + 6, contentW - 16, 20)) {
cfg.killEffectsEnabled = !cfg.killEffectsEnabled;
VisualConfig.save();
return true;
}
int gridTop = contentY + 30;
int cols = 3, gap = 6;
int cardW = (contentW - 16 - gap * (cols - 1)) / cols;
int cardH = 62;
for (int i = 0; i < 16; i++) {
int cx = contentX + 8 + (i % cols) * (cardW + gap);
int cy = gridTop + (i / cols) * (cardH + gap) - scrollOffset;
if (cy + cardH >= gridTop && cy <= contentY + contentH && isHov(mx, my, cx, cy, cardW, cardH)) {
cfg.killEffectId = i + 1;
cfg.killEffectsEnabled = true;
VisualConfig.save();
return true;
}
}
} else if (activeTab == 2) {
int py = contentY + 8;
if (isHov(mx, my, contentX + 8, py, contentW - 16, 20)) { cfg.jumpWavesEnabled = !cfg.jumpWavesEnabled; VisualConfig.save(); return true; } py += 24;
if (isHov(mx, my, contentX + 8, py, contentW - 16, 20)) { cfg.trailsEnabled = !cfg.trailsEnabled; VisualConfig.save(); return true; } py += 24;
if (isHov(mx, my, contentX + 8, py, contentW - 16, 20)) { cfg.hitParticlesEnabled = !cfg.hitParticlesEnabled; VisualConfig.save(); return true; } py += 24;
if (isHov(mx, my, contentX + 8, py, contentW - 16, 20)) { cfg.chinaHatEnabled = !cfg.chinaHatEnabled; VisualConfig.save(); return true; } py += 24;
if (isHov(mx, my, contentX + 8, py, contentW - 16, 20)) { cfg.armorTotemHudEnabled = !cfg.armorTotemHudEnabled; VisualConfig.save(); return true; } py += 24;
if (isHov(mx, my, contentX + 8, py, contentW - 16, 20)) { cfg.punchyHandsEnabled = !cfg.punchyHandsEnabled; VisualConfig.save(); return true; } py += 24;
if (isHov(mx, my, contentX + 8, py, contentW - 16, 20)) { cfg.targetEspEnabled = !cfg.targetEspEnabled; VisualConfig.save(); return true; } py += 24;
if (isHov(mx, my, contentX + 8, py, contentW - 16, 20)) { cfg.targetEspMode = (cfg.targetEspMode % 7) + 1; VisualConfig.save(); return true; } py += 24;
if (isHov(mx, my, contentX + 8, py, contentW - 16, 20)) { cfg.targetHudEnabled = !cfg.targetHudEnabled; VisualConfig.save(); return true; }
} else if (activeTab == 3) {
int py = contentY + 8;
if (isHov(mx, my, contentX + 8, py, contentW - 16, 20)) { cfg.whiteSnowEnabled = !cfg.whiteSnowEnabled; VisualConfig.save(); return true; } py += 26;
if (isHov(mx, my, contentX + 8, py, contentW - 16, 20)) {
cfg.snowRadius = (cfg.snowRadius >= 1000) ? 256 : (cfg.snowRadius + 256);
if (cfg.snowRadius > 1000) cfg.snowRadius = 1000;
VisualConfig.save();
return true;
} py += 26;
if (isHov(mx, my, contentX + 8, py, contentW - 16, 20)) { cfg.customSkyEnabled = !cfg.customSkyEnabled; VisualConfig.save(); return true; } py += 26;
if (isHov(mx, my, contentX + 8, py, contentW - 16, 20)) { cfg.skyPreset = (cfg.skyPreset % 5) + 1; VisualConfig.save(); return true; }
} else {
int py = contentY + 8;
if (isHov(mx, my, contentX + 8, py, contentW - 16, 20)) { cfg.dynamicIslandEnabled = !cfg.dynamicIslandEnabled; VisualConfig.save(); return true; } py += 25;
if (isHov(mx, my, contentX + 8, py, contentW - 16, 20)) { cfg.worldLyricsEnabled = !cfg.worldLyricsEnabled; VisualConfig.save(); return true; } py += 25;
if (isHov(mx, my, contentX + 8, py, contentW - 16, 20)) { cfg.killPhrasesEnabled = !cfg.killPhrasesEnabled; VisualConfig.save(); return true; } py += 25;
if (isHov(mx, my, contentX + 8, py, contentW - 16, 20)) { cfg.killPhrasesSendToChat = !cfg.killPhrasesSendToChat; VisualConfig.save(); return true; } py += 25;
if (isHov(mx, my, contentX + 8, py, contentW - 16, 20)) { cfg.selectedPhraseIndex = (cfg.selectedPhraseIndex + 1) % (KillEffectsRenderer.DEFAULT_PHRASES.length + 1); VisualConfig.save(); return true; } py += 25;
if (isHov(mx, my, contentX + 8, py, contentW - 16, 20)) { cfg.ps5MenusEnabled = !cfg.ps5MenusEnabled; VisualConfig.save(); return true; }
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
SunRender2D.drawRoundedRect(ctx, x, y, w, 20, 6, 0xFF151924);
SunFont.drawScaledText(ctx, client, text, x + 8, y + 6, 0.78f, 0xFFE6ECF5, false);
SunRender2D.drawRoundedRect(ctx, x + w - 38, y + 4, 32, 12, 6, state ? VisualConfig.INSTANCE.accentColor : 0xFF343B4C);
SunFont.drawScaledText(ctx, client, state ? "ВКЛ" : "ВЫКЛ", x + w - 22, y + 6, 0.70f, 0xFFFFFFFF, true);
}
private void drawCycleBar(DrawContext ctx, int x, int y, int w, String text) {
SunRender2D.drawRoundedRect(ctx, x, y, w, 20, 6, 0xFF181D2B);
SunRender2D.drawRoundedOutline(ctx, x, y, w, 20, 6, 0x33FF9E00);
SunFont.drawScaledText(ctx, client, text + "  [Клик]", x + 8, y + 6, 0.78f, 0xFFFFD54F, false);
}
private boolean isHov(double mx, double my, int x, int y, int w, int h) {
return mx >= x && mx <= x + w && my >= y && my <= y + h;
}
@Override
public boolean shouldPause() {
return false;
}
}
