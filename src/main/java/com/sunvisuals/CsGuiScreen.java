package com.sunvisuals;

import com.sunvisuals.core.VisualConfig;
import com.sunvisuals.render.AtmosphereAndTargetRenderer;
import com.sunvisuals.render.CosmeticsRenderer;
import com.sunvisuals.render.HandsAndWeaponsRenderer;
import com.sunvisuals.render.KillEffectsRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class CsGuiScreen extends Screen {

    private int activeCategory = 0;
    private int cosmeticSubTab = 0;

    private static final String[] CATEGORIES = {
            "Combat", "Render", "Misc", "Cosmetics", "Themes", "Configs"
    };

    private static final String[] CAT_ICONS = {
            "×", "◈", "≡", "★", "●", "■"
    };

    private static final String[] COSMETIC_SUBTABS = {
            "Крылья", "Нимбы", "Шапки", "AI-Питомцы", "Плащи", "Мечи (22)", "Булавы (5)"
    };

    private static final int[] ACCENT_PRESETS = {
            0xFF00E5FF,
            0xFFFF9100,
            0xFFD500F9,
            0xFF00E676,
            0xFFFF1744,
            0xFFFFEA00
    };

    private static final String[] ACCENT_NAMES = {
            "Ледяной Циан", "Солнечный Оранж", "Кибер Пурпур", "Изумрудный Неон", "Кровавый Рубин", "Золотой Лучик"
    };

    private final float[] scrollOffsets = new float[6];
    private final float[] targetScrolls = new float[6];

    private int winX, winY, winW, winH;
    private int sidebarW = 114;
    private int contentX, contentY, contentW, contentH;

    private boolean isDraggingWindow = false;
    private double dragOffsetX, dragOffsetY;

    private TextFieldWidget phraseInputField;
    private TextFieldWidget configNameField;
    private String configStatusText = "";
    private long configStatusTimeMs = 0L;

    private static boolean pendingPreviewRender = false;
    private static int previewSubTab = 0;
    private static int previewStyleIndex = 1;
    private static int previewCenterX = 0;
    private static int previewCenterY = 0;

    public CsGuiScreen() {
        super(Text.literal("SunVisuals CS GUI"));
    }

    @Override
    protected void init() {
        super.init();
        winW = Math.min(540, this.width - 24);
        winH = Math.min(340, this.height - 24);
        if (winX == 0 && winY == 0) {
            winX = (this.width - winW) / 2;
            winY = (this.height - winH) / 2;
        }
        updateLayoutBounds();

        phraseInputField = new TextFieldWidget(this.textRenderer, contentX + 12, contentY + 230, contentW - 104, 18, Text.literal("Phrase"));
        phraseInputField.setMaxLength(120);
        phraseInputField.setText(VisualConfig.INSTANCE.customKillPhrase);
        phraseInputField.setChangedListener(txt -> {
            VisualConfig.INSTANCE.customKillPhrase = txt;
            VisualConfig.save();
        });
        this.addDrawableChild(phraseInputField);

        configNameField = new TextFieldWidget(this.textRenderer, contentX + 12, contentY + 42, contentW - 110, 18, Text.literal("ConfigName"));
        configNameField.setMaxLength(32);
        configNameField.setText("pvp_winter");
        this.addDrawableChild(configNameField);

        updateWidgetsVisibility();
    }

    private void updateLayoutBounds() {
        contentX = winX + sidebarW + 10;
        contentY = winY + 14;
        contentW = winW - sidebarW - 20;
        contentH = winH - 24;
    }

    private void updateWidgetsVisibility() {
        if (phraseInputField != null) {
            boolean showPhrase = (activeCategory == 0 && scrollOffsets[0] > 75);
            phraseInputField.visible = showPhrase;
            phraseInputField.setX(contentX + 12);
            phraseInputField.setY(contentY + 236 - (int) scrollOffsets[0]);
            phraseInputField.setWidth(Math.max(80, contentW - 104));
        }
        if (configNameField != null) {
            boolean showCfg = (activeCategory == 5);
            configNameField.visible = showCfg;
            configNameField.setX(contentX + 12);
            configNameField.setY(contentY + 46);
            configNameField.setWidth(Math.max(90, contentW - 112));
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        updateLayoutBounds();
        updateWidgetsVisibility();
        scrollOffsets[activeCategory] = MathHelper.lerp(0.28f, scrollOffsets[activeCategory], targetScrolls[activeCategory]);

        ctx.fill(0, 0, this.width, this.height, 0x66040508);

        VisualConfig cfg = VisualConfig.INSTANCE;
        SunRender2D.drawGlassPanel(ctx, winX, winY, winW, winH, 16, 0xEC0A0C12);

        // Пушистый снежок (сугроб с сосульками) сверху на корпусе ClickGUI
        if (cfg.guiSnowEnabled) {
            SunRender2D.drawRoundedRect(ctx, winX + 6, winY - 4, winW - 12, 7, 4, 0xF2F4F9FF);
            SunRender2D.drawRoundedRect(ctx, winX + 18, winY - 6, winW - 36, 5, 3, 0xFFFFFFFF);
            int[] icicles = {24, 68, 132, 210, 295, 380, 445};
            for (int idx = 0; idx != icicles.length; idx++) {
                int ix = winX + icicles[idx];
                if (ix + 4 <= winX + winW - 12) {
                    int h = (idx % 2 == 0) ? 7 : 5;
                    ctx.fill(ix, winY + 2, ix + 3, winY + 2 + h, 0xDDE1F5FE);
                    ctx.fill(ix + 1, winY + 2 + h, ix + 2, winY + 4 + h, 0xAAFFFFFF);
                }
            }
        }

        // Падающие снежинки внутри ClickGUI
        if (cfg.guiSnowEnabled) {
            float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
            for (int i = 0; i != 38; i++) {
                int sx = winX + 8 + ((i * 53 + (int) (MathHelper.sin(time * 1.4f + i) * 14)) % Math.max(20, winW - 16));
                int sy = winY + 8 + ((int) (time * (22 + (i % 4) * 7) + i * 31) % Math.max(20, winH - 16));
                int sz = (i % 3 == 0) ? 2 : 1;
                ctx.fill(sx, sy, sx + sz, sy + sz, 0x88E1F5FE);
            }
        }

        SunRender2D.drawRoundedRect(ctx, winX + 6, winY + 6, sidebarW - 6, winH - 12, 12, 0xFF0E111A);

        int logoX = winX + 16;
        int logoY = winY + 18;
        SunFont.drawScaledText(ctx, client, "SUNVISUALS", logoX, logoY, 1.05f, 0xFFFFFFFF, false);
        SunFont.drawScaledText(ctx, client, "1.21.11", logoX, logoY + 13, 0.78f, cfg.accentColor, false);

        int catStartY = winY + 48;
        for (int i = 0; i != CATEGORIES.length; i++) {
            int cy = catStartY + i * 28;
            boolean selected = (i == activeCategory);
            boolean hovered = isHov(mouseX, mouseY, winX + 11, cy, sidebarW - 16, 23);

            if (selected) {
                SunRender2D.drawRoundedRect(ctx, winX + 11, cy, sidebarW - 16, 23, 8, withAlpha(cfg.accentColor, 0.24f));
                ctx.fill(winX + 11, cy + 5, winX + 14, cy + 18, cfg.accentColor);
            } else if (hovered) {
                SunRender2D.drawRoundedRect(ctx, winX + 11, cy, sidebarW - 16, 23, 8, 0x16FFFFFF);
            }

            int txtCol = selected ? 0xFFFFFFFF : (hovered ? 0xFFD8E0EE : 0xFF8C96A8);
            SunFont.drawScaledText(ctx, client, CAT_ICONS[i], winX + 19, cy + 7, 0.88f, selected ? cfg.accentColor : txtCol, false);
            SunFont.drawScaledText(ctx, client, CATEGORIES[i], winX + 33, cy + 7, 0.88f, txtCol, false);
        }

        String accName = SunMenus.getDisplayNickname(client);
        SunFont.drawScaledText(ctx, client, "Игрок:", winX + 16, winY + winH - 32, 0.74f, 0xFF6E778A, false);
        SunFont.drawScaledText(ctx, client, accName, winX + 16, winY + winH - 21, 0.82f, 0xFFFFD54F, false);

        ctx.enableScissor(contentX, contentY, contentX + contentW, contentY + contentH);
        int scroll = (int) scrollOffsets[activeCategory];

        switch (activeCategory) {
            case 0 -> renderCombatTab(ctx, mouseX, mouseY, scroll, cfg);
            case 1 -> renderRenderTab(ctx, mouseX, mouseY, scroll, cfg);
            case 2 -> renderMiscTab(ctx, mouseX, mouseY, scroll, cfg);
            case 3 -> renderCosmeticsTab(ctx, mouseX, mouseY, scroll, cfg);
            case 4 -> renderThemesTab(ctx, mouseX, mouseY, scroll, cfg);
            case 5 -> renderConfigsTab(ctx, mouseX, mouseY, scroll, cfg);
        }

        ctx.disableScissor();
        super.render(ctx, mouseX, mouseY, delta);
    }

    private void renderCombatTab(DrawContext ctx, int mx, int my, int scroll, VisualConfig cfg) {
        int y = contentY + 4 - scroll;
        drawSectionHeader(ctx, "Combat Visuals & PvP Helpers", contentX + 4, y);
        y += 18;

        drawModuleCard(ctx, contentX + 4, y, contentW - 8, 72, "TargetESP (3D-эффект вокруг цели)", cfg.targetEspEnabled, cfg.accentColor);
        String modeLabel = AtmosphereAndTargetRenderer.TARGET_ESP_MODES[MathHelper.clamp(cfg.targetEspMode - 1, 0, 7)];
        String filterLabel = AtmosphereAndTargetRenderer.TARGET_FILTERS[MathHelper.clamp(cfg.targetFilter, 0, 2)];
        drawPillButton(ctx, mx, my, contentX + 14, y + 28, contentW - 28, 17, "Стиль: " + modeLabel, 0xFF1A202E);
        drawPillButton(ctx, mx, my, contentX + 14, y + 48, (contentW - 34) / 2, 17, "Фильтр: " + filterLabel, 0xFF1A202E);
        drawPillButton(ctx, mx, my, contentX + 18 + (contentW - 34) / 2, y + 48, (contentW - 34) / 2, 17,
                "Шейдер-свечение: " + (cfg.targetEspShaderGlow ? "ВКЛ" : "ВЫКЛ"), cfg.targetEspShaderGlow ? withAlpha(cfg.accentColor, 0.25f) : 0xFF1A202E);
        y += 80;

// Легитные PvP-индикаторы (Кольцо крита, Таймеры зелий, Прочность брони)
drawModuleCard(ctx, contentX + 4, y, contentW - 8, 52, "PvP Индикаторы (Крит / Таймеры / Броня)",
cfg.critCrosshairEnabled || cfg.potionTimersHudEnabled || cfg.armorDurabilityHudEnabled, cfg.accentColor);
int thirdW = (contentW - 36) / 3;
drawPillButton(ctx, mx, my, contentX + 14, y + 27, thirdW, 18, "Крит: " + (cfg.critCrosshairEnabled ? "ВКЛ" : "ВЫКЛ"),
cfg.critCrosshairEnabled ? withAlpha(cfg.accentColor, 0.25f) : 0xFF1A202E);
drawPillButton(ctx, mx, my, contentX + 18 + thirdW, y + 27, thirdW, 18, "Зелья: " + (cfg.potionTimersHudEnabled ? "ВКЛ" : "ВЫКЛ"),
cfg.potionTimersHudEnabled ? withAlpha(cfg.accentColor, 0.25f) : 0xFF1A202E);
drawPillButton(ctx, mx, my, contentX + 22 + thirdW * 2, y + 27, thirdW, 18, "Броня: " + (cfg.armorDurabilityHudEnabled ? "ВКЛ" : "ВЫКЛ"),
cfg.armorDurabilityHudEnabled ? withAlpha(cfg.accentColor, 0.25f) : 0xFF1A202E);
y += 60;
drawModuleCard(ctx, contentX + 4, y, contentW - 8, 52, "Hit Visuals (Партиклы, урон и волны)", cfg.hitParticlesEnabled, cfg.accentColor);
drawPillButton(ctx, mx, my, contentX + 14, y + 27, thirdW, 18, "Вспышка: " + (cfg.hitColorEnabled ? "ВКЛ" : "ВЫКЛ"),
cfg.hitColorEnabled ? withAlpha(cfg.accentColor, 0.25f) : 0xFF1A202E);
drawPillButton(ctx, mx, my, contentX + 18 + thirdW, y + 27, thirdW, 18, "Урон: " + (cfg.damagePopupsEnabled ? "ВКЛ" : "ВЫКЛ"),
cfg.damagePopupsEnabled ? withAlpha(cfg.accentColor, 0.25f) : 0xFF1A202E);
drawPillButton(ctx, mx, my, contentX + 22 + thirdW * 2, y + 27, thirdW, 18, "Волны: " + (cfg.jumpWavesEnabled ? "ВКЛ" : "ВЫКЛ"),
cfg.jumpWavesEnabled ? withAlpha(cfg.accentColor, 0.25f) : 0xFF1A202E);
y += 60;
drawModuleCard(ctx, contentX + 4, y, contentW - 8, 52, "Kill Effects (22 эффекта + гладкий Шахед)", cfg.killEffectsEnabled, cfg.accentColor);
String effName = KillEffectsRenderer.EFFECT_NAMES[MathHelper.clamp(cfg.killEffectId - 1, 0, KillEffectsRenderer.EFFECT_NAMES.length - 1)];
drawPillButton(ctx, mx, my, contentX + 14, y + 27, contentW - 28, 18, "Эффект: " + effName, 0xFF1A202E);
y += 60;
drawModuleCard(ctx, contentX + 4, y, contentW - 8, 76, "Kill Phrases (Авто-фразы после победы)", cfg.killPhrasesEnabled, cfg.accentColor);
String pPreset = (cfg.selectedPhraseIndex == 0) ? "Случайная" : (cfg.selectedPhraseIndex == -1 ? "Своя фраза" : "Пресет #" + cfg.selectedPhraseIndex);
drawPillButton(ctx, mx, my, contentX + 14, y + 26, (contentW - 34) / 2, 17, "Фраза: " + pPreset, 0xFF1A202E);
drawPillButton(ctx, mx, my, contentX + 18 + (contentW - 34) / 2, y + 26, (contentW - 34) / 2, 17,
"Общий чат: " + (cfg.killPhrasesSendToChat ? "ДА" : "ЛОКАЛЬНО"), cfg.killPhrasesSendToChat ? withAlpha(cfg.accentColor, 0.25f) : 0xFF1A202E);
drawPillButton(ctx, mx, my, contentX + contentW - 88, y + 48, 74, 18, "Своя [OK]", withAlpha(cfg.accentColor, 0.30f));
}
private void renderRenderTab(DrawContext ctx, int mx, int my, int scroll, VisualConfig cfg) {
int y = contentY + 4 - scroll;
drawSectionHeader(ctx, "Атмосфера, Снег и 3D-Руки", contentX + 4, y);
y += 18;
drawModuleCard(ctx, contentX + 4, y, contentW - 8, 74, "Зимняя атмосфера (Снег, Метель, Позёмка)", cfg.whiteSnowEnabled, cfg.accentColor);
int halfW = (contentW - 34) / 2;
drawPillButton(ctx, mx, my, contentX + 14, y + 27, halfW, 18, "Метель 360°: " + (cfg.blizzardEnabled ? "ВКЛ" : "ВЫКЛ"),
cfg.blizzardEnabled ? withAlpha(cfg.accentColor, 0.25f) : 0xFF1A202E);
drawPillButton(ctx, mx, my, contentX + 18 + halfW, y + 27, halfW, 18, "Позёмка: " + (cfg.snowDriftEnabled ? "ВКЛ" : "ВЫКЛ"),
cfg.snowDriftEnabled ? withAlpha(cfg.accentColor, 0.25f) : 0xFF1A202E);
drawPillButton(ctx, mx, my, contentX + 14, y + 49, halfW, 18, "Пар изо рта: " + (cfg.frostBreathEnabled ? "ВКЛ" : "ВЫКЛ"),
cfg.frostBreathEnabled ? withAlpha(cfg.accentColor, 0.25f) : 0xFF1A202E);
drawPillButton(ctx, mx, my, contentX + 18 + halfW, y + 49, halfW, 18, "Радиус снега: " + cfg.snowRadius + " бл.", 0xFF1A202E);
y += 82;
drawModuleCard(ctx, contentX + 4, y, contentW - 8, 74, "Punchy! 3D-Руки + Инерция камеры", cfg.punchyHandsEnabled, cfg.accentColor);
String[] swingNames = {"1. Punchy Spring", "2. 1.7 Block", "3. 360 Spin", "4. Smooth Stab"};
String swLabel = swingNames[MathHelper.clamp(cfg.swingAnimationMode - 1, 0, 3)];
drawPillButton(ctx, mx, my, contentX + 14, y + 27, halfW, 18, "Удар: " + swLabel, 0xFF1A202E);
drawPillButton(ctx, mx, my, contentX + 18 + halfW, y + 27, halfW, 18,
"Инерция камеры: " + (cfg.handCameraSway ? "ВКЛ" : "ВЫКЛ"), cfg.handCameraSway ? withAlpha(cfg.accentColor, 0.25f) : 0xFF1A202E);
drawPillButton(ctx, mx, my, contentX + 14, y + 49, halfW, 18,
"Без рукава: " + (cfg.punchyHideSleeve ? "ДА" : "НЕТ"), cfg.punchyHideSleeve ? withAlpha(cfg.accentColor, 0.25f) : 0xFF1A202E);
String vmText = (cfg.viewModelOffsetZ < -0.05f) ? "Дальше" : (cfg.viewModelOffsetY < -0.05f ? "Ниже" : "Норма");
drawPillButton(ctx, mx, my, contentX + 18 + halfW, y + 49, halfW, 18, "Позиция рук: " + vmText, 0xFF1A202E);
y += 82;
drawModuleCard(ctx, contentX + 4, y, contentW - 8, 52, "Шейдерное Небо и Свет", cfg.customSkyEnabled, cfg.accentColor);
String skyName = AtmosphereAndTargetRenderer.SKY_PRESETS[MathHelper.clamp(cfg.skyPreset - 1, 0, 4)];
drawPillButton(ctx, mx, my, contentX + 14, y + 27, halfW, 18, skyName, 0xFF1A202E);
drawPillButton(ctx, mx, my, contentX + 18 + halfW, y + 27, halfW, 18,
"Fullbright: " + (cfg.fullbrightEnabled ? "ВКЛ" : "ВЫКЛ"), cfg.fullbrightEnabled ? withAlpha(cfg.accentColor, 0.25f) : 0xFF1A202E);
y += 60;
drawModuleCard(ctx, contentX + 4, y, contentW - 8, 50, "Шлейф и Аура игрока", cfg.trailsEnabled, cfg.accentColor);
drawPillButton(ctx, mx, my, contentX + 14, y + 26, halfW, 18,
"Аура под ногами: " + (cfg.playerAuraEnabled ? "ВКЛ" : "ВЫКЛ"), cfg.playerAuraEnabled ? withAlpha(cfg.accentColor, 0.25f) : 0xFF1A202E);
drawPillButton(ctx, mx, my, contentX + 18 + halfW, y + 26, halfW, 18,
"Зимний снег в GUI: " + (cfg.guiSnowEnabled ? "ВКЛ" : "ВЫКЛ"), cfg.guiSnowEnabled ? withAlpha(cfg.accentColor, 0.25f) : 0xFF1A202E);
}
private void renderMiscTab(DrawContext ctx, int mx, int my, int scroll, VisualConfig cfg) {
int y = contentY + 4 - scroll;
drawSectionHeader(ctx, "Dynamic Island, HUD и 3D Lyrics", contentX + 4, y);
y += 18;
drawModuleCard(ctx, contentX + 4, y, contentW - 8, 74, "Dynamic Island (Обложка трека + Статы)", cfg.dynamicIslandEnabled, cfg.accentColor);
int halfW = (contentW - 34) / 2;
drawPillButton(ctx, mx, my, contentX + 14, y + 27, halfW, 18,
"Гирлянда: " + (cfg.holidayGarlandEnabled ? "ВКЛ" : "ВЫКЛ"), cfg.holidayGarlandEnabled ? withAlpha(cfg.accentColor, 0.25f) : 0xFF1A202E);
drawPillButton(ctx, mx, my, contentX + 18 + halfW, y + 27, halfW, 18,
"3D World Lyrics: " + (cfg.worldLyricsEnabled ? "ВКЛ" : "ВЫКЛ"), cfg.worldLyricsEnabled ? withAlpha(cfg.accentColor, 0.25f) : 0xFF1A202E);
drawPillButton(ctx, mx, my, contentX + 14, y + 49, contentW - 28, 18, "Сбросить позиции HUD (перетаскивание в чате)", 0xFF1A202E);
y += 82;
drawModuleCard(ctx, contentX + 4, y, contentW - 8, 52, "Боевые панели HUD", cfg.targetHudEnabled, cfg.accentColor);
drawPillButton(ctx, mx, my, contentX + 14, y + 27, halfW, 18,
"TargetHUD: " + (cfg.targetHudEnabled ? "ВКЛ" : "ВЫКЛ"), cfg.targetHudEnabled ? withAlpha(cfg.accentColor, 0.25f) : 0xFF1A202E);
drawPillButton(ctx, mx, my, contentX + 18 + halfW, y + 27, halfW, 18,
"Счётчик тотемов: " + (cfg.armorTotemHudEnabled ? "ВКЛ" : "ВЫКЛ"), cfg.armorTotemHudEnabled ? withAlpha(cfg.accentColor, 0.25f) : 0xFF1A202E);
y += 60;
drawModuleCard(ctx, contentX + 4, y, contentW - 8, 52, "Стилизованное PS5-Меню", cfg.ps5MenusEnabled, cfg.accentColor);
drawPillButton(ctx, mx, my, contentX + 14, y + 27, contentW - 28, 18,
"PS5-Меню при запуске: " + (cfg.ps5MenusEnabled ? "ВКЛ" : "ВЫКЛ"), cfg.ps5MenusEnabled ? withAlpha(cfg.accentColor, 0.25f) : 0xFF1A202E);
}
private void renderCosmeticsTab(DrawContext ctx, int mx, int my, int scroll, VisualConfig cfg) {
int y = contentY + 4;
int tabW = (contentW - 16) / COSMETIC_SUBTABS.length;
for (int i = 0; i != COSMETIC_SUBTABS.length; i++) {
int tx = contentX + 4 + i * (tabW + 2);
boolean sel = (i == cosmeticSubTab);
int bg = sel ? withAlpha(cfg.accentColor, 0.30f) : 0xFF141824;
SunRender2D.drawRoundedRect(ctx, tx, y, tabW, 19, 6, bg);
SunFont.drawScaledText(ctx, client, COSMETIC_SUBTABS[i], tx + tabW / 2, y + 6, 0.68f, sel ? 0xFFFFFFFF : 0xFF9AA5B8, true);
}
int gridTop = contentY + 28;
ctx.enableScissor(contentX, gridTop, contentX + contentW, contentY + contentH);
String[] items = getCosmeticItemsForSubTab(cosmeticSubTab);
int selectedVal = getSelectedCosmeticValue(cfg, cosmeticSubTab);
int cols = 3;
int gap = 7;
int cardW = (contentW - 12 - gap * (cols - 1)) / cols;
int cardH = 66;
int totalItems = items.length + 1;
for (int idx = 0; idx != totalItems; idx++) {
int row = idx / cols;
int col = idx % cols;
int cx = contentX + 6 + col * (cardW + gap);
int cy = gridTop + 2 + row * (cardH + gap) - scroll;
if (cy + cardH < gridTop || cy > contentY + contentH) continue;
boolean isSelected = (idx == selectedVal);
boolean hov = isHov(mx, my, cx, cy, cardW, cardH);
int bg = isSelected ? withAlpha(cfg.accentColor, 0.24f) : (hov ? 0xFF181D2B : 0xFF121621);
SunRender2D.drawRoundedRect(ctx, cx, cy, cardW, cardH, 9, bg);
if (isSelected) {
SunRender2D.drawRoundedRect(ctx, cx, cy, cardW, 2, 1, cfg.accentColor);
}
if (idx == 0) {
SunFont.drawScaledText(ctx, client, "×", cx + cardW / 2, cy + 16, 1.35f, 0xFF6E778A, true);
SunFont.drawScaledText(ctx, client, "Выключено", cx + cardW / 2, cy + 44, 0.76f, isSelected ? 0xFFFFFFFF : 0xFF8C96A8, true);
} else if (cosmeticSubTab == 3) {
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
SunAiMascots.drawMascot(ctx, idx, cx + cardW / 2.0f, cy + 25.0f, 30.0f, time);
SunFont.drawScaledText(ctx, client, items[idx - 1], cx + cardW / 2, cy + 49, 0.74f, isSelected ? 0xFFFFD54F : 0xFFD8E0EE, true);
} else {
int iconCol = isSelected ? cfg.accentColor : 0xFF7B879E;
SunRender2D.drawRoundedRect(ctx, cx + cardW / 2 - 11, cy + 10, 22, 22, 6, withAlpha(iconCol, 0.22f));
SunFont.drawScaledText(ctx, client, "#" + idx, cx + cardW / 2, cy + 17, 0.85f, iconCol, true);
String label = items[idx - 1];
if (label.length() > 17) label = label.substring(0, 15) + "..";
SunFont.drawScaledText(ctx, client, label, cx + cardW / 2, cy + 46, 0.72f, isSelected ? 0xFFFFFFFF : 0xFFB8C2D4, true);
if (hov) {
pendingPreviewRender = true;
previewSubTab = cosmeticSubTab;
previewStyleIndex = idx;
previewCenterX = winX + winW + 46;
previewCenterY = winY + winH / 2 + 24;
}
}
}
ctx.disableScissor();
ctx.enableScissor(contentX, contentY, contentX + contentW, contentY + contentH);
}
private void renderThemesTab(DrawContext ctx, int mx, int my, int scroll, VisualConfig cfg) {
int y = contentY + 4 - scroll;
drawSectionHeader(ctx, "Цветовые темы интерфейса", contentX + 4, y);
y += 20;
int cols = 2;
int gap = 8;
int cardW = (contentW - 12 - gap) / cols;
int cardH = 44;
for (int i = 0; i != ACCENT_PRESETS.length; i++) {
int r = i / cols;
int c = i % cols;
int cx = contentX + 6 + c * (cardW + gap);
int cy = y + r * (cardH + gap);
int col = ACCENT_PRESETS[i];
boolean sel = (cfg.accentColor == col);
SunRender2D.drawRoundedRect(ctx, cx, cy, cardW, cardH, 10, sel ? withAlpha(col, 0.25f) : 0xFF121621);
SunRender2D.drawRoundedRect(ctx, cx + 10, cy + 12, 20, 20, 6, col);
SunFont.drawScaledText(ctx, client, ACCENT_NAMES[i], cx + 38, cy + 17, 0.82f, sel ? 0xFFFFFFFF : 0xFFD0D8E8, false);
}
}
private void renderConfigsTab(DrawContext ctx, int mx, int my, int scroll, VisualConfig cfg) {
int y = contentY + 4;
drawSectionHeader(ctx, "Менеджер конфигов (.sunvis)", contentX + 4, y);
SunFont.drawScaledText(ctx, client, "Активный конфиг: " + VisualConfig.activeConfigName, contentX + 6, y + 18, 0.82f, cfg.accentColor, false);
drawPillButton(ctx, mx, my, contentX + contentW - 94, y + 41, 86, 19, "Сохранить", withAlpha(cfg.accentColor, 0.30f));
long now = System.currentTimeMillis();
if (!configStatusText.isEmpty() && now - configStatusTimeMs < 3500L) {
SunFont.drawScaledText(ctx, client, configStatusText, contentX + 6, y + 67, 0.78f, 0xFF69F0AE, false);
}
List configs = VisualConfig.listConfigs();
int listY = y + 84 - scroll;
for (int i = 0; i != configs.size(); i++) {
String name = (String) configs.get(i);
int ry = listY + i * 26;
if (ry < contentY + 78 || ry > contentY + contentH) continue;
boolean isCurrent = name.equalsIgnoreCase(VisualConfig.activeConfigName);
SunRender2D.drawRoundedRect(ctx, contentX + 6, ry, contentW - 12, 22, 7, isCurrent ? withAlpha(cfg.accentColor, 0.20f) : 0xFF121621);
SunFont.drawScaledText(ctx, client, name + (isCurrent ? "  [Активен]" : ""), contentX + 14, ry + 7, 0.82f, isCurrent ? 0xFFFFFFFF : 0xFFD0D8E8, false);
drawPillButton(ctx, mx, my, contentX + contentW - 108, ry + 3, 48, 16, "Загр.", 0xFF1D2434);
if (!"default".equalsIgnoreCase(name)) {
drawPillButton(ctx, mx, my, contentX + contentW - 56, ry + 3, 44, 16, "Удал.", 0xFF3A1C24);
}
}
}
@Override
public boolean mouseClicked(Click click, boolean doubled) {
if (super.mouseClicked(click, doubled)) return true;
if (click.button() != 0) return false;
double mx = click.x();
double my = click.y();
if (isHov(mx, my, winX, winY, sidebarW, 44)) {
isDraggingWindow = true;
dragOffsetX = mx - winX;
dragOffsetY = my - winY;
return true;
}
int catStartY = winY + 48;
for (int i = 0; i != CATEGORIES.length; i++) {
int cy = catStartY + i * 28;
if (isHov(mx, my, winX + 11, cy, sidebarW - 16, 23)) {
activeCategory = i;
updateWidgetsVisibility();
return true;
}
}
VisualConfig cfg = VisualConfig.INSTANCE;
int scroll = (int) scrollOffsets[activeCategory];
if (activeCategory == 0) {
int y = contentY + 22 - scroll;
if (isHov(mx, my, contentX + contentW - 44, y + 6, 30, 14)) { cfg.targetEspEnabled = !cfg.targetEspEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, contentX + 14, y + 28, contentW - 28, 17)) { cfg.targetEspMode = (cfg.targetEspMode % 8) + 1; VisualConfig.save(); return true; }
int halfW = (contentW - 34) / 2;
if (isHov(mx, my, contentX + 14, y + 48, halfW, 17)) { cfg.targetFilter = (cfg.targetFilter + 1) % 3; VisualConfig.save(); return true; }
if (isHov(mx, my, contentX + 18 + halfW, y + 48, halfW, 17)) { cfg.targetEspShaderGlow = !cfg.targetEspShaderGlow; VisualConfig.save(); return true; }
y += 80;
// PvP Индикаторы
int thirdW = (contentW - 36) / 3;
if (isHov(mx, my, contentX + contentW - 44, y + 6, 30, 14)) {
boolean next = !(cfg.critCrosshairEnabled || cfg.potionTimersHudEnabled || cfg.armorDurabilityHudEnabled);
cfg.critCrosshairEnabled = next;
cfg.potionTimersHudEnabled = next;
cfg.armorDurabilityHudEnabled = next;
VisualConfig.save();
return true;
}
if (isHov(mx, my, contentX + 14, y + 27, thirdW, 18)) { cfg.critCrosshairEnabled = !cfg.critCrosshairEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, contentX + 18 + thirdW, y + 27, thirdW, 18)) { cfg.potionTimersHudEnabled = !cfg.potionTimersHudEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, contentX + 22 + thirdW * 2, y + 27, thirdW, 18)) { cfg.armorDurabilityHudEnabled = !cfg.armorDurabilityHudEnabled; VisualConfig.save(); return true; }
y += 60;
if (isHov(mx, my, contentX + contentW - 44, y + 6, 30, 14)) { cfg.hitParticlesEnabled = !cfg.hitParticlesEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, contentX + 14, y + 27, thirdW, 18)) { cfg.hitColorEnabled = !cfg.hitColorEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, contentX + 18 + thirdW, y + 27, thirdW, 18)) { cfg.damagePopupsEnabled = !cfg.damagePopupsEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, contentX + 22 + thirdW * 2, y + 27, thirdW, 18)) { cfg.jumpWavesEnabled = !cfg.jumpWavesEnabled; VisualConfig.save(); return true; }
y += 60;
if (isHov(mx, my, contentX + contentW - 44, y + 6, 30, 14)) { cfg.killEffectsEnabled = !cfg.killEffectsEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, contentX + 14, y + 27, contentW - 28, 18)) { cfg.killEffectId = (cfg.killEffectId % 22) + 1; VisualConfig.save(); return true; }
y += 60;
if (isHov(mx, my, contentX + contentW - 44, y + 6, 30, 14)) { cfg.killPhrasesEnabled = !cfg.killPhrasesEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, contentX + 14, y + 26, halfW, 17)) {
cfg.selectedPhraseIndex = (cfg.selectedPhraseIndex >= 5) ? -1 : (cfg.selectedPhraseIndex + 1);
VisualConfig.save();
return true;
}
if (isHov(mx, my, contentX + 18 + halfW, y + 26, halfW, 17)) { cfg.killPhrasesSendToChat = !cfg.killPhrasesSendToChat; VisualConfig.save(); return true; }
if (isHov(mx, my, contentX + contentW - 88, y + 48, 74, 18)) {
cfg.selectedPhraseIndex = -1;
if (phraseInputField != null) cfg.customKillPhrase = phraseInputField.getText();
VisualConfig.save();
return true;
}
} else if (activeCategory == 1) {
int y = contentY + 22 - scroll;
int halfW = (contentW - 34) / 2;
if (isHov(mx, my, contentX + contentW - 44, y + 6, 30, 14)) { cfg.whiteSnowEnabled = !cfg.whiteSnowEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, contentX + 14, y + 27, halfW, 18)) { cfg.blizzardEnabled = !cfg.blizzardEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, contentX + 18 + halfW, y + 27, halfW, 18)) { cfg.snowDriftEnabled = !cfg.snowDriftEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, contentX + 14, y + 49, halfW, 18)) { cfg.frostBreathEnabled = !cfg.frostBreathEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, contentX + 18 + halfW, y + 49, halfW, 18)) {
cfg.snowRadius = (cfg.snowRadius == 64) ? 96 : (cfg.snowRadius == 96 ? 128 : (cfg.snowRadius == 128 ? 160 : 64));
AtmosphereAndTargetRenderer.invalidateSnowNow();
VisualConfig.save();
return true;
}
y += 82;
if (isHov(mx, my, contentX + contentW - 44, y + 6, 30, 14)) { cfg.punchyHandsEnabled = !cfg.punchyHandsEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, contentX + 14, y + 27, halfW, 18)) { cfg.swingAnimationMode = (cfg.swingAnimationMode % 4) + 1; VisualConfig.save(); return true; }
if (isHov(mx, my, contentX + 18 + halfW, y + 27, halfW, 18)) { cfg.handCameraSway = !cfg.handCameraSway; VisualConfig.save(); return true; }
if (isHov(mx, my, contentX + 14, y + 49, halfW, 18)) { cfg.punchyHideSleeve = !cfg.punchyHideSleeve; VisualConfig.save(); return true; }
if (isHov(mx, my, contentX + 18 + halfW, y + 49, halfW, 18)) {
if (cfg.viewModelOffsetZ >= -0.02f && cfg.viewModelOffsetY >= -0.02f) {
cfg.viewModelOffsetZ = -0.14f;
cfg.viewModelOffsetY = 0.0f;
} else if (cfg.viewModelOffsetZ < -0.05f) {
cfg.viewModelOffsetZ = 0.0f;
cfg.viewModelOffsetY = -0.10f;
} else {
cfg.viewModelOffsetZ = 0.0f;
cfg.viewModelOffsetY = 0.0f;
}
VisualConfig.save();
return true;
}
y += 82;
if (isHov(mx, my, contentX + contentW - 44, y + 6, 30, 14)) { cfg.customSkyEnabled = !cfg.customSkyEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, contentX + 14, y + 27, halfW, 18)) { cfg.skyPreset = (cfg.skyPreset % 5) + 1; VisualConfig.save(); return true; }
if (isHov(mx, my, contentX + 18 + halfW, y + 27, halfW, 18)) { cfg.fullbrightEnabled = !cfg.fullbrightEnabled; VisualConfig.save(); return true; }
y += 60;
if (isHov(mx, my, contentX + contentW - 44, y + 6, 30, 14)) { cfg.trailsEnabled = !cfg.trailsEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, contentX + 14, y + 26, halfW, 18)) { cfg.playerAuraEnabled = !cfg.playerAuraEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, contentX + 18 + halfW, y + 26, halfW, 18)) { cfg.guiSnowEnabled = !cfg.guiSnowEnabled; VisualConfig.save(); return true; }
} else if (activeCategory == 2) {
int y = contentY + 22 - scroll;
int halfW = (contentW - 34) / 2;
if (isHov(mx, my, contentX + contentW - 44, y + 6, 30, 14)) { cfg.dynamicIslandEnabled = !cfg.dynamicIslandEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, contentX + 14, y + 27, halfW, 18)) { cfg.holidayGarlandEnabled = !cfg.holidayGarlandEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, contentX + 18 + halfW, y + 27, halfW, 18)) { cfg.worldLyricsEnabled = !cfg.worldLyricsEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, contentX + 14, y + 49, contentW - 28, 18)) {
cfg.dynamicIslandX = -1; cfg.dynamicIslandY = 8;
cfg.targetHudX = -1; cfg.targetHudY = -1;
cfg.armorHudX = -1; cfg.armorHudY = -1;
cfg.cornerPetX = -1; cfg.cornerPetY = -1;
VisualConfig.save();
return true;
}
y += 82;
if (isHov(mx, my, contentX + contentW - 44, y + 6, 30, 14)) { cfg.targetHudEnabled = !cfg.targetHudEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, contentX + 14, y + 27, halfW, 18)) { cfg.targetHudEnabled = !cfg.targetHudEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, contentX + 18 + halfW, y + 27, halfW, 18)) { cfg.armorTotemHudEnabled = !cfg.armorTotemHudEnabled; VisualConfig.save(); return true; }
y += 60;
if (isHov(mx, my, contentX + contentW - 44, y + 6, 30, 14)) { cfg.ps5MenusEnabled = !cfg.ps5MenusEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, contentX + 14, y + 27, contentW - 28, 18)) { cfg.ps5MenusEnabled = !cfg.ps5MenusEnabled; VisualConfig.save(); return true; }
} else if (activeCategory == 3) {
int y = contentY + 4;
int tabW = (contentW - 16) / COSMETIC_SUBTABS.length;
for (int i = 0; i != COSMETIC_SUBTABS.length; i++) {
int tx = contentX + 4 + i * (tabW + 2);
if (isHov(mx, my, tx, y, tabW, 19)) {
cosmeticSubTab = i;
targetScrolls[3] = 0;
scrollOffsets[3] = 0;
return true;
}
}
int gridTop = contentY + 28;
String[] items = getCosmeticItemsForSubTab(cosmeticSubTab);
int cols = 3;
int gap = 7;
int cardW = (contentW - 12 - gap * (cols - 1)) / cols;
int cardH = 66;
int totalItems = items.length + 1;
for (int idx = 0; idx != totalItems; idx++) {
int row = idx / cols;
int col = idx % cols;
int cx = contentX + 6 + col * (cardW + gap);
int cy = gridTop + 2 + row * (cardH + gap) - scroll;
if (isHov(mx, my, cx, cy, cardW, cardH)) {
setSelectedCosmeticValue(cfg, cosmeticSubTab, idx);
VisualConfig.save();
return true;
}
}
} else if (activeCategory == 4) {
int y = contentY + 24 - scroll;
int cols = 2;
int gap = 8;
int cardW = (contentW - 12 - gap) / cols;
int cardH = 44;
for (int i = 0; i != ACCENT_PRESETS.length; i++) {
int r = i / cols;
int c = i % cols;
int cx = contentX + 6 + c * (cardW + gap);
int cy = y + r * (cardH + gap);
if (isHov(mx, my, cx, cy, cardW, cardH)) {
cfg.accentColor = ACCENT_PRESETS[i];
cfg.targetEspColor = ACCENT_PRESETS[i];
VisualConfig.save();
return true;
}
}
} else if (activeCategory == 5) {
int y = contentY + 4;
if (isHov(mx, my, contentX + contentW - 94, y + 41, 86, 19)) {
String name = (configNameField != null) ? configNameField.getText().trim() : "default";
if (name.isEmpty()) name = "default";
VisualConfig.saveNamed(name);
configStatusText = "Сохранено: " + name + ".sunvis";
configStatusTimeMs = System.currentTimeMillis();
return true;
}
List configs = VisualConfig.listConfigs();
int listY = y + 84 - scroll;
for (int i = 0; i != configs.size(); i++) {
String name = (String) configs.get(i);
int ry = listY + i * 26;
if (isHov(mx, my, contentX + contentW - 108, ry + 3, 48, 16)) {
if (VisualConfig.loadNamed(name)) {
configStatusText = "Загружен: " + name;
configStatusTimeMs = System.currentTimeMillis();
}
return true;
}
if (!"default".equalsIgnoreCase(name) && isHov(mx, my, contentX + contentW - 56, ry + 3, 44, 16)) {
if (VisualConfig.deleteNamed(name)) {
configStatusText = "Удалён: " + name;
configStatusTimeMs = System.currentTimeMillis();
}
return true;
}
}
}
return false;
}
@Override
public boolean mouseDragged(Click click, double deltaX, double deltaY) {
if (isDraggingWindow && click.button() == 0) {
winX = MathHelper.clamp((int) (click.x() - dragOffsetX), 6, this.width - winW - 6);
winY = MathHelper.clamp((int) (click.y() - dragOffsetY), 6, this.height - winH - 6);
return true;
}
return super.mouseDragged(click, deltaX, deltaY);
}
@Override
public boolean mouseReleased(Click click) {
isDraggingWindow = false;
return super.mouseReleased(click);
}
@Override
public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
if (isHov(mouseX, mouseY, contentX, contentY, contentW, contentH)) {
float maxScroll = (activeCategory == 3) ? 380.0f : 160.0f;
targetScrolls[activeCategory] = MathHelper.clamp(targetScrolls[activeCategory] - (float) verticalAmount * 26.0f, 0.0f, maxScroll);
return true;
}
return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
}
@Override
public boolean keyPressed(KeyInput input) {
if (input.key() == GLFW.GLFW_KEY_RIGHT_SHIFT || input.key() == GLFW.GLFW_KEY_ESCAPE) {
SunRender2D.triggerGuiShatter(winX, winY, winW, winH, VisualConfig.INSTANCE.accentColor);
this.close();
return true;
}
return super.keyPressed(input);
}
public static void renderWorld3DPreviewIfNeeded(MatrixStack matrices, VertexConsumerProvider consumers) {
if (!pendingPreviewRender) return;
pendingPreviewRender = false;
if (net.minecraft.client.MinecraftClient.getInstance().currentScreen == null) return;
matrices.push();
matrices.loadIdentity();
matrices.translate(0.0f, 0.0f, -3.2f);
matrices.multiply(new Quaternionf().rotationX((float) Math.toRadians(14.0)));
CosmeticsRenderer.renderCardPreview(matrices, consumers, previewSubTab, previewStyleIndex);
matrices.pop();
}
private void drawSectionHeader(DrawContext ctx, String title, int x, int y) {
SunFont.drawScaledText(ctx, client, title, x, y, 0.86f, 0xFF8C96A8, false);
}
private void drawModuleCard(DrawContext ctx, int x, int y, int w, int h, String title, boolean enabled, int accent) {
SunRender2D.drawRoundedRect(ctx, x, y, w, h, 10, 0xFF111520);
SunFont.drawScaledText(ctx, client, title, x + 10, y + 8, 0.85f, enabled ? 0xFFFFFFFF : 0xFFB0B8C8, false);
int swX = x + w - 40;
int swY = y + 6;
SunRender2D.drawRoundedRect(ctx, swX, swY, 30, 14, 7, enabled ? accent : 0xFF23293A);
int knobX = enabled ? (swX + 18) : (swX + 2);
SunRender2D.drawRoundedRect(ctx, knobX, swY + 2, 10, 10, 5, 0xFFFFFFFF);
}
private void drawPillButton(DrawContext ctx, int mx, int my, int x, int y, int w, int h, String label, int bgCol) {
boolean hov = isHov(mx, my, x, y, w, h);
int col = hov ? lighten(bgCol, 22) : bgCol;
SunRender2D.drawRoundedRect(ctx, x, y, w, h, 6, col);
SunFont.drawScaledText(ctx, client, label, x + w / 2, y + (h - 7) / 2, 0.76f, 0xFFE6ECF5, true);
}
private static String[] getCosmeticItemsForSubTab(int subTab) {
return switch (subTab) {
case 0 -> CosmeticsRenderer.WINGS_NAMES;
case 1 -> CosmeticsRenderer.HALO_NAMES;
case 2 -> CosmeticsRenderer.HAT_NAMES;
case 3 -> CosmeticsRenderer.AI_PET_NAMES;
case 4 -> CosmeticsRenderer.CAPE_NAMES;
case 5 -> HandsAndWeaponsRenderer.SWORD_NAMES;
default -> HandsAndWeaponsRenderer.MACE_NAMES;
};
}
private static int getSelectedCosmeticValue(VisualConfig cfg, int subTab) {
return switch (subTab) {
case 0 -> cfg.selectedWings;
case 1 -> cfg.selectedHalo;
case 2 -> cfg.selectedHat;
case 3 -> cfg.selectedPet;
case 4 -> cfg.selectedCape;
case 5 -> cfg.customSwordStyle;
default -> cfg.customMaceStyle;
};
}
private static void setSelectedCosmeticValue(VisualConfig cfg, int subTab, int val) {
switch (subTab) {
case 0 -> cfg.selectedWings = val;
case 1 -> cfg.selectedHalo = val;
case 2 -> cfg.selectedHat = val;
case 3 -> cfg.selectedPet = val;
case 4 -> cfg.selectedCape = val;
case 5 -> cfg.customSwordStyle = val;
default -> cfg.customMaceStyle = val;
}
}
private static boolean isHov(double mx, double my, int x, int y, int w, int h) {
return mx >= x && mx <= x + w && my >= y && my <= y + h;
}
private static int withAlpha(int argb, float alpha) {
int a = MathHelper.clamp((int) (alpha * 255.0f), 0, 255);
return (a << 24) | (argb & 0x00FFFFFF);
}
private static int lighten(int argb, int add) {
int a = (argb >>> 24) & 0xFF;
int r = Math.min(255, ((argb >>> 16) & 0xFF) + add);
int g = Math.min(255, ((argb >>> 8) & 0xFF) + add);
int b = Math.min(255, (argb & 0xFF) + add);
return (a << 24) | (r << 16) | (g << 8) | b;
}
@Override
protected void appendNarrations(NarrationMessageBuilder builder) {}
}
