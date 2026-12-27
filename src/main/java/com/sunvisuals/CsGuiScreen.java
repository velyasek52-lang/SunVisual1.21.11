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

    // Категории слева внизу (как на 1-м фото)
    private static final String[] CATEGORIES = {
            "Килл-эффекты (16)",
            "Крылья (15)",
            "Нимбы (15)",
            "Шапки и Ушки (15)",
            "Питомцы / ИИ (15)",
            "Плащи (15)",
            "3D-Руки и Оружие",
            "TargetESP и Атмосфера",
            "Медиа и Фразы"
    };

    private int selectedCategory = 0;
    private int scrollOffset = 0;

    private int guiX, guiY;
    private final int guiW = 540;
    private final int guiH = 330;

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
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);

        VisualConfig cfg = VisualConfig.INSTANCE;
        float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;

        // 1. Основное тёмное окно в стиле 1-го фото с тёплой солнечной обводкой
        ctx.fill(guiX, guiY, guiX + guiW, guiY + guiH, 0xF00B0D12);
        drawBorder(ctx, guiX, guiY, guiW, guiH, 0x66FF9E00);

        // Верхняя шапка
        ctx.fill(guiX, guiY, guiX + guiW, guiY + 28, 0xFF12151E);
        SunMenus.renderBrightSunLogo(ctx, guiX + 16, guiY + 14, 7.5f, time, 1.0f);
        SunFont.drawScaledText(ctx, client, "SUNVISUALS", guiX + 30, guiY + 10, 1.05f, 0xFFFFFFFF, false);
        SunFont.drawScaledText(ctx, client, CATEGORIES[selectedCategory], guiX + guiW / 2 + 60, guiY + 10, 0.95f, 0xFFFFD54F, true);

        // 2. ЛЕВАЯ КОЛОНКА (ширина 168px): сверху 3D-модель игрока, снизу список категорий
        int leftX = guiX + 8;
        int leftW = 166;
        int playerBoxY = guiY + 34;
        int playerBoxH = 128;

        ctx.fill(leftX, playerBoxY, leftX + leftW, playerBoxY + playerBoxH, 0xFF080A0E);
        drawBorder(ctx, leftX, playerBoxY, leftW, playerBoxH, 0x33FFFFFF);
        renderPlayerAndEffectsBox(ctx, leftX, playerBoxY, leftW, playerBoxH, mouseX, mouseY, cfg);

        // Список категорий слева снизу с переключателями (как на 1-м фото)
        int catStartY = playerBoxY + playerBoxH + 6;
        for (int i = 0; i < CATEGORIES.length; i++) {
            int cy = catStartY + i * 17;
            if (cy + 15 > guiY + guiH - 6) break;

            boolean sel = (i == selectedCategory);
            ctx.fill(leftX, cy, leftX + leftW, cy + 15, sel ? 0xFF1F2536 : 0xFF11141C);
            if (sel) {
                ctx.fill(leftX, cy, leftX + 2, cy + 15, cfg.accentColor);
            }
            SunFont.drawScaledText(ctx, client, CATEGORIES[i], leftX + 6, cy + 4, 0.74f, sel ? 0xFFFFFFFF : 0xFFB0B8C8, false);

            // Маленький индикатор активности справа
            boolean isCatActive = isCategoryActive(i, cfg);
            int dotCol = isCatActive ? 0xFFFF6D00 : 0xFF33394A;
            ctx.fill(leftX + leftW - 14, cy + 5, leftX + leftW - 6, cy + 10, dotCol);
        }

        // 3. ПРАВАЯ ПАНЕЛЬ (ширина 352px): сетка карточек 3 в ряд (как на 1-м фото) или настройки модуля
        int rightX = leftX + leftW + 8;
        int rightY = guiY + 34;
        int rightW = guiW - leftW - 24;
        int rightH = guiH - 42;

        ctx.fill(rightX, rightY, rightX + rightW, rightY + rightH, 0xFF0E1118);
        drawBorder(ctx, rightX, rightY, rightW, rightH, 0x22FFFFFF);

        if (selectedCategory == 0) {
            renderKillEffectsGrid(ctx, rightX, rightY, rightW, rightH, cfg);
        } else if (selectedCategory >= 1 && selectedCategory <= 5) {
            renderCosmeticCardsGrid(ctx, rightX, rightY, rightW, rightH, selectedCategory - 1, cfg);
        } else if (selectedCategory == 6) {
            renderHandsAndWeaponsPanel(ctx, rightX, rightY, rightW, cfg);
        } else if (selectedCategory == 7) {
            renderAtmosphereAndTargetPanel(ctx, rightX, rightY, rightW, cfg);
        } else {
            renderMediaAndPhrasesPanel(ctx, rightX, rightY, rightW, cfg);
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    private void renderPlayerAndEffectsBox(DrawContext ctx, int px, int py, int pw, int ph, int mouseX, int mouseY, VisualConfig cfg) {
        if (client == null || client.player == null) {
            SunFont.drawScaledText(ctx, client, "Зайдите в мир для 3D-превью", px + pw / 2, py + ph / 2 - 4, 0.72f, 0xFF7A8599, true);
            return;
        }

        InventoryScreen.drawEntity(ctx, px + 6, py + 4, px + pw - 6, py + ph - 6, 44, 0.0625f, mouseX, mouseY, client.player);

        // Если открыта вкладка килл-эффектов — показываем превью выбранного эффекта (Шахед / Варден) прямо на игроке!
        if (selectedCategory == 0 && cfg.killEffectsEnabled) {
            float dur = (cfg.killEffectId == 15 || cfg.killEffectId == 16) ? 3500.0f : 2200.0f;
            float prog = (System.currentTimeMillis() % (long) dur) / dur;

            MatrixStack matrices = new MatrixStack();
            matrices.push();
            matrices.translate(px + pw / 2.0f, py + ph - 14.0f, 160.0f);
            matrices.scale(26.0f, -26.0f, 26.0f);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(14.0f));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(22.0f));

            VertexConsumerProvider.Immediate immediate = client.getBufferBuilders().getEntityVertexConsumers();
            KillEffectsRenderer.renderGuiPreview(matrices, immediate, cfg.killEffectId, prog);
            immediate.draw();
            matrices.pop();
        }
    }

    /**
     * Сетка карточек 3 в ряд для 16 Килл-эффектов (как на 1-м фото).
     */
    private void renderKillEffectsGrid(DrawContext ctx, int x, int y, int w, int h, VisualConfig cfg) {
        // Верхняя полоска включения
        drawToggleBar(ctx, x + 8, y + 6, w - 16, "Килл-эффекты при убийстве", cfg.killEffectsEnabled);

        int gridTop = y + 30;
        int cols = 3;
        int gap = 6;
        int cardW = (w - 16 - gap * (cols - 1)) / cols;
        int cardH = 60;

        float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
        float previewProg = (time * 0.45f) % 1.0f;

        for (int i = 0; i < 16; i++) {
            int row = i / cols;
            int col = i % cols;
            int cx = x + 8 + col * (cardW + gap);
            int cy = gridTop + row * (cardH + gap) - scrollOffset;

            if (cy + cardH < gridTop || cy > y + h - 4) continue;

            boolean selected = (cfg.killEffectId == i + 1);
            ctx.fill(cx, cy, cx + cardW, cy + cardH, selected ? 0xFF1E2436 : 0xFF141822);
            drawBorder(ctx, cx, cy, cardW, cardH, selected ? 0xFFFF6D00 : 0x22FFFFFF);

            // 3D-превью эффекта внутри карточки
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

            SunFont.drawScaledText(ctx, client, KillEffectsRenderer.EFFECT_NAMES[i], cx + cardW / 2, cy + cardH - 11, 0.68f, selected ? 0xFFFFD54F : 0xFFD0D7E5, true);
        }
    }

    /**
     * Сетка карточек 3 в ряд для 75 предметов косметики (по 15 в каждой из 5 категорий).
     */
    private void renderCosmeticCardsGrid(DrawContext ctx, int x, int y, int w, int h, int cosmeticCat, VisualConfig cfg) {
        String[] names = switch (cosmeticCat) {
            case 0 -> CosmeticsRenderer.WINGS_NAMES;
            case 1 -> CosmeticsRenderer.HALO_NAMES;
            case 2 -> CosmeticsRenderer.HAT_NAMES;
            case 3 -> CosmeticsRenderer.PET_NAMES;
            default -> CosmeticsRenderer.CAPE_NAMES;
        };

        int currentSelected = getSelectedCosmetic(cosmeticCat, cfg);
        drawToggleBar(ctx, x + 8, y + 6, w - 16, "Снять текущую косметику категории (Выкл)", currentSelected == 0);

        int gridTop = y + 30;
        int cols = 3;
        int gap = 6;
        int cardW = (w - 16 - gap * (cols - 1)) / cols;
        int cardH = 60;

        for (int i = 0; i < 15; i++) {
            int row = i / cols;
            int col = i % cols;
            int cx = x + 8 + col * (cardW + gap);
            int cy = gridTop + row * (cardH + gap) - scrollOffset;

            if (cy + cardH < gridTop || cy > y + h - 4) continue;

            boolean selected = (currentSelected == i + 1);
            ctx.fill(cx, cy, cx + cardW, cy + cardH, selected ? 0xFF1E2436 : 0xFF141822);
            drawBorder(ctx, cx, cy, cardW, cardH, selected ? 0xFFFF6D00 : 0x22FFFFFF);

            if (client != null) {
MatrixStack ms = new MatrixStack();
ms.push();
ms.translate(cx + cardW / 2.0f, cy + 28.0f, 120.0f);
ms.scale(26.0f, -26.0f, 26.0f);
ms.multiply(RotationAxis.POSITIVE_X.rotationDegrees(15.0f));
VertexConsumerProvider.Immediate imm = client.getBufferBuilders().getEntityVertexConsumers();
CosmeticsRenderer.renderCardPreview(ms, imm, cosmeticCat, i + 1);
imm.draw();
ms.pop();
}
SunFont.drawScaledText(ctx, client, names[i], cx + cardW / 2, cy + cardH - 11, 0.68f, selected ? 0xFFFFD54F : 0xFFD0D7E5, true);
}
}
private void renderHandsAndWeaponsPanel(DrawContext ctx, int x, int y, int w, VisualConfig cfg) {
int py = y + 8;
drawToggleBar(ctx, x + 8, py, w - 16, "3D-Руки и анимация удара (Punchy)", cfg.punchyHandsEnabled);
py += 26;
String swordLabel = "Кастом 3D-Меч: " + HandsAndWeaponsRenderer.SWORD_STYLES[MathHelper.clamp(cfg.customSwordStyle, 0, 6)];
drawCycleBar(ctx, x + 8, py, w - 16, swordLabel);
py += 26;
String maceLabel = "Кастом 3D-Булава: " + HandsAndWeaponsRenderer.MACE_STYLES[MathHelper.clamp(cfg.customMaceStyle, 0, 5)];
drawCycleBar(ctx, x + 8, py, w - 16, maceLabel);
py += 26;
drawToggleBar(ctx, x + 8, py, w - 16, "Авто-подгонка шапок под шлем", cfg.autoFitHelmet);
}
private void renderAtmosphereAndTargetPanel(DrawContext ctx, int x, int y, int w, VisualConfig cfg) {
int py = y + 8;
drawToggleBar(ctx, x + 8, py, w - 16, "TargetESP (Подсветка цели в бою)", cfg.targetEspEnabled);
py += 24;
drawCycleBar(ctx, x + 8, py, w - 16, "Режим TargetESP: " + AtmosphereAndTargetRenderer.TARGET_ESP_MODES[MathHelper.clamp(cfg.targetEspMode - 1, 0, 2)]);
py += 26;
drawToggleBar(ctx, x + 8, py, w - 16, "Кастомное панорамное Небо", cfg.customSkyEnabled);
py += 24;
drawCycleBar(ctx, x + 8, py, w - 16, "Пресет неба: " + AtmosphereAndTargetRenderer.SKY_PRESETS[MathHelper.clamp(cfg.skyPreset - 1, 0, 4)]);
py += 26;
drawToggleBar(ctx, x + 8, py, w - 16, "Белый снег на улице (без пещер)", cfg.whiteSnowEnabled);
py += 24;
drawCycleBar(ctx, x + 8, py, w - 16, "Дальность снега по карте: " + cfg.snowRadius + " блоков");
}
private void renderMediaAndPhrasesPanel(DrawContext ctx, int x, int y, int w, VisualConfig cfg) {
int py = y + 8;
drawToggleBar(ctx, x + 8, py, w - 16, "Dynamic Island (Сейчас играет)", cfg.dynamicIslandEnabled);
py += 24;
drawToggleBar(ctx, x + 8, py, w - 16, "World Lyrics (Текст песни в 3D-мире)", cfg.worldLyricsEnabled);
py += 26;
drawToggleBar(ctx, x + 8, py, w - 16, "Kill Phrases (Фразы после убийства)", cfg.killPhrasesEnabled);
py += 24;
drawToggleBar(ctx, x + 8, py, w - 16, "Отправлять Kill Phrases в общий чат", cfg.killPhrasesSendToChat);
py += 24;
String phrasePreview = (cfg.selectedPhraseIndex == 0) ? "Случайная фраза" : KillEffectsRenderer.DEFAULT_PHRASES[MathHelper.clamp(cfg.selectedPhraseIndex - 1, 0, KillEffectsRenderer.DEFAULT_PHRASES.length - 1)];
drawCycleBar(ctx, x + 8, py, w - 16, "Фраза: " + phrasePreview);
py += 26;
drawToggleBar(ctx, x + 8, py, w - 16, "PS5-меню выбора миров и серверов", cfg.ps5MenusEnabled);
}
@Override
public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
int maxScroll = (selectedCategory == 0) ? 140 : (selectedCategory <= 5 ? 110 : 0);
scrollOffset = MathHelper.clamp(scrollOffset - (int) (verticalAmount * 22), 0, maxScroll);
return true;
}
@Override
public boolean mouseClicked(Click click, boolean doubled) {
if (click.button() != 0) return super.mouseClicked(click, doubled);
double mx = click.x(), my = click.y();
VisualConfig cfg = VisualConfig.INSTANCE;
// Клик по категориям слева
int leftX = guiX + 8;
int leftW = 166;
int catStartY = guiY + 34 + 128 + 6;
for (int i = 0; i < CATEGORIES.length; i++) {
int cy = catStartY + i * 17;
if (isHov(mx, my, leftX, cy, leftW, 15)) {
selectedCategory = i;
scrollOffset = 0;
return true;
}
}
int rightX = leftX + leftW + 8;
int rightY = guiY + 34;
int rightW = guiW - leftW - 24;
int rightH = guiH - 42;
if (selectedCategory == 0) {
if (isHov(mx, my, rightX + 8, rightY + 6, rightW - 16, 20)) {
cfg.killEffectsEnabled = !cfg.killEffectsEnabled;
VisualConfig.save();
return true;
}
int gridTop = rightY + 30;
int cols = 3, gap = 6;
int cardW = (rightW - 16 - gap * (cols - 1)) / cols;
int cardH = 60;
for (int i = 0; i < 16; i++) {
int cx = rightX + 8 + (i % cols) * (cardW + gap);
int cy = gridTop + (i / cols) * (cardH + gap) - scrollOffset;
if (cy + cardH >= gridTop && cy <= rightY + rightH && isHov(mx, my, cx, cy, cardW, cardH)) {
cfg.killEffectId = i + 1;
cfg.killEffectsEnabled = true;
VisualConfig.save();
return true;
}
}
} else if (selectedCategory >= 1 && selectedCategory <= 5) {
int cosCat = selectedCategory - 1;
if (isHov(mx, my, rightX + 8, rightY + 6, rightW - 16, 20)) {
setSelectedCosmetic(cosCat, 0, cfg);
VisualConfig.save();
return true;
}
int gridTop = rightY + 30;
int cols = 3, gap = 6;
int cardW = (rightW - 16 - gap * (cols - 1)) / cols;
int cardH = 60;
for (int i = 0; i < 15; i++) {
int cx = rightX + 8 + (i % cols) * (cardW + gap);
int cy = gridTop + (i / cols) * (cardH + gap) - scrollOffset;
if (cy + cardH >= gridTop && cy <= rightY + rightH && isHov(mx, my, cx, cy, cardW, cardH)) {
int cur = getSelectedCosmetic(cosCat, cfg);
setSelectedCosmetic(cosCat, (cur == i + 1) ? 0 : (i + 1), cfg);
VisualConfig.save();
return true;
}
}
} else if (selectedCategory == 6) {
int py = rightY + 8;
if (isHov(mx, my, rightX + 8, py, rightW - 16, 20)) { cfg.punchyHandsEnabled = !cfg.punchyHandsEnabled; VisualConfig.save(); return true; }
py += 26;
if (isHov(mx, my, rightX + 8, py, rightW - 16, 20)) { cfg.customSwordStyle = (cfg.customSwordStyle + 1) % 7; VisualConfig.save(); return true; }
py += 26;
if (isHov(mx, my, rightX + 8, py, rightW - 16, 20)) { cfg.customMaceStyle = (cfg.customMaceStyle + 1) % 6; VisualConfig.save(); return true; }
py += 26;
if (isHov(mx, my, rightX + 8, py, rightW - 16, 20)) { cfg.autoFitHelmet = !cfg.autoFitHelmet; VisualConfig.save(); return true; }
} else if (selectedCategory == 7) {
int py = rightY + 8;
if (isHov(mx, my, rightX + 8, py, rightW - 16, 20)) { cfg.targetEspEnabled = !cfg.targetEspEnabled; VisualConfig.save(); return true; }
py += 24;
if (isHov(mx, my, rightX + 8, py, rightW - 16, 20)) { cfg.targetEspMode = (cfg.targetEspMode % 3) + 1; VisualConfig.save(); return true; }
py += 26;
if (isHov(mx, my, rightX + 8, py, rightW - 16, 20)) { cfg.customSkyEnabled = !cfg.customSkyEnabled; VisualConfig.save(); return true; }
py += 24;
if (isHov(mx, my, rightX + 8, py, rightW - 16, 20)) { cfg.skyPreset = (cfg.skyPreset % 5) + 1; VisualConfig.save(); return true; }
py += 26;
if (isHov(mx, my, rightX + 8, py, rightW - 16, 20)) { cfg.whiteSnowEnabled = !cfg.whiteSnowEnabled; VisualConfig.save(); return true; }
py += 24;
if (isHov(mx, my, rightX + 8, py, rightW - 16, 20)) {
cfg.snowRadius = (cfg.snowRadius >= 96) ? 32 : (cfg.snowRadius + 16);
VisualConfig.save();
return true;
}
} else {
int py = rightY + 8;
if (isHov(mx, my, rightX + 8, py, rightW - 16, 20)) { cfg.dynamicIslandEnabled = !cfg.dynamicIslandEnabled; VisualConfig.save(); return true; }
py += 24;
if (isHov(mx, my, rightX + 8, py, rightW - 16, 20)) { cfg.worldLyricsEnabled = !cfg.worldLyricsEnabled; VisualConfig.save(); return true; }
py += 26;
if (isHov(mx, my, rightX + 8, py, rightW - 16, 20)) { cfg.killPhrasesEnabled = !cfg.killPhrasesEnabled; VisualConfig.save(); return true; }
py += 24;
if (isHov(mx, my, rightX + 8, py, rightW - 16, 20)) { cfg.killPhrasesSendToChat = !cfg.killPhrasesSendToChat; VisualConfig.save(); return true; }
py += 24;
if (isHov(mx, my, rightX + 8, py, rightW - 16, 20)) { cfg.selectedPhraseIndex = (cfg.selectedPhraseIndex + 1) % (KillEffectsRenderer.DEFAULT_PHRASES.length + 1); VisualConfig.save(); return true; }
py += 26;
if (isHov(mx, my, rightX + 8, py, rightW - 16, 20)) { cfg.ps5MenusEnabled = !cfg.ps5MenusEnabled; VisualConfig.save(); return true; }
}
return super.mouseClicked(click, doubled);
}
private boolean isCategoryActive(int cat, VisualConfig cfg) {
return switch (cat) {
case 0 -> cfg.killEffectsEnabled;
case 1 -> cfg.selectedWings > 0;
case 2 -> cfg.selectedHalo > 0;
case 3 -> cfg.selectedHat > 0;
case 4 -> cfg.selectedPet > 0;
case 5 -> cfg.selectedCape > 0;
case 6 -> cfg.punchyHandsEnabled || cfg.customSwordStyle > 0 || cfg.customMaceStyle > 0;
case 7 -> cfg.targetEspEnabled || cfg.customSkyEnabled || cfg.whiteSnowEnabled;
default -> cfg.dynamicIslandEnabled || cfg.worldLyricsEnabled || cfg.killPhrasesEnabled;
};
}
private int getSelectedCosmetic(int cosCat, VisualConfig cfg) {
return switch (cosCat) {
case 0 -> cfg.selectedWings;
case 1 -> cfg.selectedHalo;
case 2 -> cfg.selectedHat;
case 3 -> cfg.selectedPet;
default -> cfg.selectedCape;
};
}
private void setSelectedCosmetic(int cosCat, int val, VisualConfig cfg) {
switch (cosCat) {
case 0 -> cfg.selectedWings = val;
case 1 -> cfg.selectedHalo = val;
case 2 -> cfg.selectedHat = val;
case 3 -> cfg.selectedPet = val;
default -> cfg.selectedCape = val;
}
}
private void drawToggleBar(DrawContext ctx, int x, int y, int w, String text, boolean state) {
ctx.fill(x, y, x + w, y + 20, 0xFF151924);
SunFont.drawScaledText(ctx, client, text, x + 8, y + 6, 0.80f, 0xFFE6ECF5, false);
ctx.fill(x + w - 38, y + 4, x + w - 6, y + 16, state ? 0xFFFF6D00 : 0xFF343B4C);
SunFont.drawScaledText(ctx, client, state ? "ВКЛ" : "ВЫКЛ", x + w - 22, y + 6, 0.72f, 0xFFFFFFFF, true);
}
private void drawCycleBar(DrawContext ctx, int x, int y, int w, String text) {
ctx.fill(x, y, x + w, y + 20, 0xFF181D2B);
drawBorder(ctx, x, y, w, 20, 0x33FF9E00);
SunFont.drawScaledText(ctx, client, text + "  [Клик]", x + 8, y + 6, 0.78f, 0xFFFFD54F, false);
}
private void drawBorder(DrawContext ctx, int x, int y, int w, int h, int col) {
ctx.fill(x, y, x + w, y + 1, col);
ctx.fill(x, y + h - 1, x + w, y + h, col);
ctx.fill(x, y, x + 1, y + h, col);
ctx.fill(x + w - 1, y, x + w, y + h, col);
}
private boolean isHov(double mx, double my, int x, int y, int w, int h) {
return mx >= x && mx <= x + w && my >= y && my <= y + h;
}
@Override
public boolean shouldPause() {
return false;
}
}
