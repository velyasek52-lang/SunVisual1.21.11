package com.sunvisuals;

import com.sunvisuals.core.VisualConfig;
import com.sunvisuals.render.CosmeticsRenderer;
import com.sunvisuals.render.KillEffectsRenderer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class CsGuiScreen extends Screen {

    private int selectedTab = 0; // 0 = Kill Effects, 1 = Cosmetics, 2 = World, 3 = Media & UI
    private static final String[] TABS = {"Килл-эффекты", "Косметика", "Мир (Снег/Небо)", "Медиа и Экран"};

    private int guiX, guiY;
    private final int guiW = 460;
    private final int guiH = 290;

    public CsGuiScreen() {
        super(Text.literal("SunVisuals GUI"));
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

        // 1. Основное окно меню (тёмный фон + золотая рамка)
        ctx.fill(guiX, guiY, guiX + guiW, guiY + guiH, 0xEA0D1017);
        drawBorder(ctx, guiX, guiY, guiW, guiH, cfg.accentColor);

        // Шапка окна + яркое лого солнца слева сверху
        ctx.fill(guiX, guiY, guiX + guiW, guiY + 34, 0xFF141824);
        SunMenus.renderBrightSunLogo(ctx, guiX + 20, guiY + 17, 9.5f, time, 1.0f);
        SunFont.drawScaledText(ctx, client, "SUNVISUALS 1.21.11", guiX + 38, guiY + 12, 1.15f, 0xFFFFFFFF, false);

        // 2. Вкладки (Tabs)
        int tabY = guiY + 38;
        int tabW = (guiW - 20) / TABS.length;
        for (int i = 0; i < TABS.length; i++) {
            int tx = guiX + 10 + i * tabW;
            boolean active = (i == selectedTab);
            int bg = active ? cfg.accentColor : 0xFF1A2030;
            int txtCol = active ? 0xFF0A0C10 : 0xFFD0D7E5;
            ctx.fill(tx + 2, tabY, tx + tabW - 2, tabY + 20, bg);
            SunFont.drawScaledText(ctx, client, TABS[i], tx + tabW / 2, tabY + 6, 0.85f, txtCol, true);
        }

        // 3. Левая зона: настройки выбранной вкладки (ширина 265px)
        int contentX = guiX + 14;
        int contentY = guiY + 68;
        int contentW = 260;

        renderTabContent(ctx, contentX, contentY, contentW, cfg);

        // 4. Правая зона: ЖИВОЕ 3D-ПРЕВЬЮ ИГРОКА + КИЛЛ-ЭФФЕКТОВ ПРЯМО В МЕНЮ
        int previewX = guiX + 284;
        int previewY = guiY + 68;
        int previewW = 164;
        int previewH = 208;

        ctx.fill(previewX, previewY, previewX + previewW, previewY + previewH, 0xFF090B10);
        drawBorder(ctx, previewX, previewY, previewW, previewH, 0x44FFD54F);
        SunFont.drawScaledText(ctx, client, "ПРЕВЬЮ В РЕАЛЬНОМ ВРЕМЕНИ", previewX + previewW / 2, previewY + 6, 0.75f, 0xFFFFD54F, true);

        renderLivePlayerAndEffectPreview(ctx, previewX, previewY, previewW, previewH, mouseX, mouseY, cfg);

        // Подпись активного килл-эффекта внизу окна превью
        String effName = KillEffectsRenderer.EFFECT_NAMES[MathHelper.clamp(cfg.killEffectId - 1, 0, 15)];
        SunFont.drawScaledText(ctx, client, effName, previewX + previewW / 2, previewY + previewH - 14, 0.78f, 0xFF00E5FF, true);

        super.render(ctx, mouseX, mouseY, delta);
    }

    private void renderTabContent(DrawContext ctx, int x, int y, int w, VisualConfig cfg) {
        if (selectedTab == 0) {
            // === ВКЛАДКА 1: КИЛЛ-ЭФФЕКТЫ (1..16, ВКЛЮЧАЯ ВАРДЕНА) ===
            drawToggleRow(ctx, x, y, w, "Включить килл-эффекты", cfg.killEffectsEnabled);
            y += 26;

            // Переключатель эффекта < 16. Warden Abduction >
            ctx.fill(x, y, x + w, y + 24, 0xFF161B28);
            String currentEffect = KillEffectsRenderer.EFFECT_NAMES[MathHelper.clamp(cfg.killEffectId - 1, 0, 15)];
            SunFont.drawText(ctx, client, "<  " + currentEffect + "  >", x + 10, y + 8, 0xFFFFD54F);
            y += 28;

            SunFont.drawScaledText(ctx, client, "Нажми на строку выше, чтобы листать (1-16)", x, y, 0.8f, 0xFF8C96A8, false);
            y += 16;

            // Быстрый список для выбора кликом в 2 колонки
            for (int i = 0; i < 16; i++) {
                int colIdx = i % 2;
                int rowIdx = i / 2;
                int bx = x + colIdx * (w / 2 + 2);
                int by = y + rowIdx * 17;
                int bw = w / 2 - 2;
                boolean isSel = (cfg.killEffectId == i + 1);
                ctx.fill(bx, by, bx + bw, by + 15, isSel ? 0xFF28354A : 0xFF131722);
                SunFont.drawScaledText(ctx, client, KillEffectsRenderer.EFFECT_NAMES[i], bx + 4, by + 4, 0.72f, isSel ? 0xFF00E5FF : 0xFFB0B8C8, false);
            }
        } else if (selectedTab == 1) {
            // === ВКЛАДКА 2: КОСМЕТИКА (СПИНА И ГОЛОВА) ===
            drawToggleRow(ctx, x, y, w, "3D-Крылья на спине (плавные)", cfg.wingsEnabled);
            y += 26;
            drawToggleRow(ctx, x, y, w, "Тканевый 3D-плащ", cfg.capeEnabled);
            y += 26;
            drawToggleRow(ctx, x, y, w, "Солнечный Нимб над головой", cfg.haloEnabled);
            y += 26;
            drawToggleRow(ctx, x, y, w, "Корона Солнца", cfg.hatEnabled);
            y += 26;
            drawToggleRow(ctx, x, y, w, "Авто-подгонка под шлем", cfg.autoFitHelmet);
        } else if (selectedTab == 2) {
            // === ВКЛАДКА 3: МИР (БЕЛЫЙ СНЕГ И НЕБО) ===
            drawToggleRow(ctx, x, y, w, "Чистое небо (без полосы)", cfg.cleanSkyEnabled);
            y += 26;
            drawToggleRow(ctx, x, y, w, "Белый снег на блоках (без миганий)", cfg.whiteSnowEnabled);
        } else {
            // === ВКЛАДКА 4: МЕДИА И ЗАГРУЗКА ===
            drawToggleRow(ctx, x, y, w, "Dynamic Island (Сейчас играет)", cfg.dynamicIslandEnabled);
            y += 26;
            drawToggleRow(ctx, x, y, w, "World Lyrics (3D-текст в мире)", cfg.worldLyricsEnabled);
            y += 26;
            drawToggleRow(ctx, x, y, w, "Кастомная загрузка с Солнцем", cfg.customSplashEnabled);
        }
    }

    private void renderLivePlayerAndEffectPreview(DrawContext ctx, int px, int py, int pw, int ph, int mouseX, int mouseY, VisualConfig cfg) {
        if (client == null || client.player == null) return;

        // 1. Рендерим самого игрока в окне превью (если игрок в мире)
        int centerX = px + pw / 2;
        int feetY = py + ph - 32;
        InventoryScreen.drawEntity(
                ctx,
                px + 10,
                py + 18,
                px + pw - 10,
                py + ph - 18,
                46,
                0.0625f,
                mouseX,
                mouseY,
                client.player
        );

        // 2. Поверх/вокруг игрока в этом же окне крутим цикл выбранного Kill-эффекта (включая 16-го Вардена!)
        float cycleDuration = (cfg.killEffectId == 16) ? 3200.0f : 1800.0f;
        float progress = (System.currentTimeMillis() % (long) cycleDuration) / cycleDuration;

        MatrixStack matrices = new MatrixStack();
        matrices.push();
        matrices.translate(centerX, feetY, 150.0f);
        matrices.scale(34.0f, -34.0f, 34.0f);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(15.0f));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(25.0f));

        VertexConsumerProvider.Immediate immediate = client.getBufferBuilders().getEntityVertexConsumers();
        KillEffectsRenderer.renderGuiPreview(matrices, immediate, cfg.killEffectId, progress);
        immediate.draw();
        matrices.pop();
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();

        if (button == 0) {
            VisualConfig cfg = VisualConfig.INSTANCE;

            // Клик по вкладкам
            int tabY = guiY + 38;
            int tabW = (guiW - 20) / TABS.length;
            for (int i = 0; i < TABS.length; i++) {
                int tx = guiX + 10 + i * tabW;
                if (isHovered(mouseX, mouseY, tx + 2, tabY, tabW - 4, 20)) {
                    selectedTab = i;
                    return true;
                }
            }

            int x = guiX + 14;
            int y = guiY + 68;
            int w = 260;

            if (selectedTab == 0) {
                if (isHovered(mouseX, mouseY, x, y, w, 22)) {
                    cfg.killEffectsEnabled = !cfg.killEffectsEnabled;
                    VisualConfig.save();
                    return true;
                }
                y += 26;
                if (isHovered(mouseX, mouseY, x, y, w, 24)) {
                    cfg.killEffectId = (cfg.killEffectId % 16) + 1;
                    VisualConfig.save();
                    return true;
                }
                y += 44;
                for (int i = 0; i < 16; i++) {
                    int colIdx = i % 2;
                    int rowIdx = i / 2;
                    int bx = x + colIdx * (w / 2 + 2);
                    int by = y + rowIdx * 17;
                    int bw = w / 2 - 2;
                    if (isHovered(mouseX, mouseY, bx, by, bw, 15)) {
                        cfg.killEffectId = i + 1;
                        VisualConfig.save();
                        return true;
                    }
                }
            } else if (selectedTab == 1) {
if (isHovered(mouseX, mouseY, x, y, w, 22)) { cfg.wingsEnabled = !cfg.wingsEnabled; VisualConfig.save(); return true; }
y += 26;
if (isHovered(mouseX, mouseY, x, y, w, 22)) { cfg.capeEnabled = !cfg.capeEnabled; VisualConfig.save(); return true; }
y += 26;
if (isHovered(mouseX, mouseY, x, y, w, 22)) { cfg.haloEnabled = !cfg.haloEnabled; VisualConfig.save(); return true; }
y += 26;
if (isHovered(mouseX, mouseY, x, y, w, 22)) { cfg.hatEnabled = !cfg.hatEnabled; VisualConfig.save(); return true; }
y += 26;
if (isHovered(mouseX, mouseY, x, y, w, 22)) { cfg.autoFitHelmet = !cfg.autoFitHelmet; VisualConfig.save(); return true; }
} else if (selectedTab == 2) {
if (isHovered(mouseX, mouseY, x, y, w, 22)) { cfg.cleanSkyEnabled = !cfg.cleanSkyEnabled; VisualConfig.save(); return true; }
y += 26;
if (isHovered(mouseX, mouseY, x, y, w, 22)) { cfg.whiteSnowEnabled = !cfg.whiteSnowEnabled; VisualConfig.save(); return true; }
} else {
if (isHovered(mouseX, mouseY, x, y, w, 22)) { cfg.dynamicIslandEnabled = !cfg.dynamicIslandEnabled; VisualConfig.save(); return true; }
y += 26;
if (isHovered(mouseX, mouseY, x, y, w, 22)) { cfg.worldLyricsEnabled = !cfg.worldLyricsEnabled; VisualConfig.save(); return true; }
y += 26;
if (isHovered(mouseX, mouseY, x, y, w, 22)) { cfg.customSplashEnabled = !cfg.customSplashEnabled; VisualConfig.save(); return true; }
}
}
return super.mouseClicked(click, doubled);
}
private void drawToggleRow(DrawContext ctx, int x, int y, int w, String label, boolean state) {
ctx.fill(x, y, x + w, y + 22, 0xFF151924);
SunFont.drawText(ctx, client, label, x + 8, y + 7, 0xFFE6ECF5);
String badge = state ? "ВКЛ" : "ВЫКЛ";
int badgeCol = state ? 0xFF2E7D32 : 0xFF424857;
ctx.fill(x + w - 42, y + 4, x + w - 6, y + 18, badgeCol);
SunFont.drawScaledText(ctx, client, badge, x + w - 24, y + 7, 0.78f, 0xFFFFFFFF, true);
}
private void drawBorder(DrawContext ctx, int x, int y, int w, int h, int col) {
ctx.fill(x, y, x + w, y + 1, col);
ctx.fill(x, y + h - 1, x + w, y + h, col);
ctx.fill(x, y, x + 1, y + h, col);
ctx.fill(x + w - 1, y, x + w, y + h, col);
}
private boolean isHovered(double mx, double my, int x, int y, int w, int h) {
return mx >= x && mx <= x + w && my >= y && my <= y + h;
}
@Override
public boolean shouldPause() {
return false;
}
}
