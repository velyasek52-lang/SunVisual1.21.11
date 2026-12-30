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
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Random;

public class CsGuiScreen extends Screen {

    private static final String[] CATEGORIES = {
            "Combat",
            "Render",
            "Misc",
            "Cosmetics",
            "Themes",
            "Configs"
    };

       private static final String[] CAT_ICONS = {
            "×", "◈", "≡", "★", "●", "■"
    };

    private static final String[] COSMETIC_SUBTABS = {
            "Крылья", "Нимбы", "Шапки", "ИИ-Петы", "Плащи", "22 Меча", "Булавы", "Килл-Эффекты"
    };

    private static final int[] ACCENT_THEMES = {
            0xFF00E5FF,
            0xFFFF5722,
            0xFFD500F9,
            0xFF00E676,
            0xFFFF1744,
            0xFFFFB300
    };

    private static final String[] THEME_NAMES = {
            "Ледяной Циан (Зима)",
            "Солнечный Оранжевый",
            "Кибер-Фиолетовый",
            "Изумрудный",
            "Алый Рассвет",
            "Золото Императора"
    };

    private int activeCategory = 0; // 0=Combat, 1=Render, 2=Misc, 3=Cosmetics, 4=Themes, 5=Configs
    private int cosmeticSubTab = 0;
    private int scrollOffset = 0;

    private boolean editingCustomPhrase = false;
    private boolean editingConfigName = false;
    private String configNameInput = "";

    private int guiX, guiY;
    private final int guiW = 660;
    private final int guiH = 400;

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

        // 1. Главный стеклянный корпус (без единой обводки!)
        SunRender2D.drawGlassPanel(ctx, guiX, guiY, guiW, guiH, 16, 0xF20C0E14);

        // Падающие снежинки внутри ClickGUI
        if (cfg.guiSnowEnabled) {
            renderGuiSnowflakes(ctx);
        }

        // 2. Левый сайдбар
        int sideW = 148;
        SunRender2D.drawRoundedRect(ctx, guiX + 6, guiY + 6, sideW - 12, guiH - 12, 12, 0xFF090B10);

        SunFont.drawScaledText(ctx, client, "SunVisuals", guiX + 18, guiY + 20, 1.25f, 0xFFFFFFFF, false);

        for (int i = 0; i < CATEGORIES.length; i++) {
            int itemY = guiY + 52 + i * 29 + (i >= 4 ? 12 : 0);
            if (i == 4) {
                ctx.fill(guiX + 18, itemY - 7, guiX + sideW - 18, itemY - 6, 0x1AFFFFFF);
            }

            boolean sel = (i == activeCategory);
            if (sel) {
                SunRender2D.drawRoundedRect(ctx, guiX + 12, itemY, sideW - 24, 23, 7, 0xFF171B26);
            }

            int iconCol = sel ? cfg.accentColor : 0xFF6E778A;
            int textCol = sel ? 0xFFFFFFFF : 0xFF9AA3B5;
            SunFont.drawScaledText(ctx, client, CAT_ICONS[i], guiX + 20, itemY + 7, 0.90f, iconCol, false);
            SunFont.drawScaledText(ctx, client, CATEGORIES[i], guiX + 36, itemY + 7, 0.86f, textCol, false);

            int count = getActiveCountForCategory(i, cfg);
            if (count > 0) {
                String cStr = String.valueOf(count);
                int cw = SunFont.getWidth(client, cStr);
                SunFont.drawScaledText(ctx, client, cStr, guiX + sideW - 20 - cw, itemY + 7, 0.78f, sel ? cfg.accentColor : 0xFF5D667A, false);
            }
        }

        // Карточка профиля пользователя без лишней надписи Premium Build
        int profY = guiY + guiH - 38;
        SunRender2D.drawRoundedRect(ctx, guiX + 12, profY, sideW - 24, 26, 8, 0xFF12151E);
        SunFont.drawScaledText(ctx, client, SunMenus.getDisplayNickname(client), guiX + 22, profY + 9, 0.85f, 0xFFFFFFFF, false);

        // 3. Правая рабочая область модулей
        int bodyX = guiX + sideW + 6;
        int bodyY = guiY + 12;
        int bodyW = guiW - sideW - 18;
        int bodyH = guiH - 24;

        SunFont.drawScaledText(ctx, client, CATEGORIES[activeCategory], bodyX + 6, bodyY + 4, 1.15f, 0xFFFFFFFF, false);

        int gridY = bodyY + 26;
        int gridH = bodyH - 26;

        ctx.enableScissor(bodyX, gridY, bodyX + bodyW, gridY + gridH);

        switch (activeCategory) {
            case 0 -> renderCombatModules(ctx, bodyX, gridY - scrollOffset, bodyW, cfg);
            case 1 -> renderRenderModules(ctx, bodyX, gridY - scrollOffset, bodyW, cfg);
            case 2 -> renderMiscModules(ctx, bodyX, gridY - scrollOffset, bodyW, cfg);
            case 3 -> renderCosmeticsAndEffects(ctx, bodyX, gridY, bodyW, gridH, mouseX, mouseY, cfg);
            case 4 -> renderThemesTab(ctx, bodyX, gridY, bodyW, cfg);
            default -> renderConfigsTab(ctx, bodyX, gridY, bodyW);
        }

        ctx.disableScissor();

        super.render(ctx, mouseX, mouseY, delta);
    }

    private void renderGuiSnowflakes(DrawContext ctx) {
        float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
        Random r = new Random(30122026L);
        for (int i = 0; i < 48; i++) {
            float sx = guiX + 14 + r.nextFloat() * (guiW - 28) + MathHelper.sin(time * 1.5f + i) * 6.0f;
            float sy = guiY + 10 + ((r.nextFloat() * guiH + time * (18.0f + (i % 4) * 7.0f)) % (guiH - 20));
            int sz = (i % 3 == 0) ? 2 : 1;
            ctx.fill((int) sx, (int) sy, (int) sx + sz, (int) sy + sz, 0x66FFFFFF);
        }
    }

    private int getActiveCountForCategory(int cat, VisualConfig cfg) {
        return switch (cat) {
            case 0 -> (cfg.targetEspEnabled ? 1 : 0) + (cfg.hitColorEnabled ? 1 : 0) + (cfg.hitParticlesEnabled ? 1 : 0) + (cfg.killPhrasesEnabled ? 1 : 0);
            case 1 -> (cfg.punchyHandsEnabled ? 1 : 0) + (cfg.whiteSnowEnabled ? 1 : 0) + (cfg.customSkyEnabled ? 1 : 0) + (cfg.jumpWavesEnabled ? 1 : 0) + (cfg.trailsEnabled ? 1 : 0) + (cfg.playerAuraEnabled ? 1 : 0) + (cfg.fullbrightEnabled ? 1 : 0);
            case 2 -> (cfg.dynamicIslandEnabled ? 1 : 0) + (cfg.targetHudEnabled ? 1 : 0) + (cfg.worldLyricsEnabled ? 1 : 0) + (cfg.armorTotemHudEnabled ? 1 : 0);
            case 3 -> (cfg.selectedWings > 0 ? 1 : 0) + (cfg.selectedHalo > 0 ? 1 : 0) + (cfg.selectedHat > 0 ? 1 : 0) + (cfg.selectedPet > 0 ? 1 : 0) + (cfg.customSwordStyle > 0 ? 1 : 0) + (cfg.killEffectsEnabled ? 1 : 0);
            default -> 0;
        };
    }

    // =========================================================================
    // КАТЕГОРИЯ 0: COMBAT (Без Kill Effects — они перенесены в Cosmetics!)
    // =========================================================================
    private void renderCombatModules(DrawContext ctx, int x, int y, int w, VisualConfig cfg) {
        int colW = (w - 10) / 2;
        int lx = x, rx = x + colW + 10;

        drawModuleCard(ctx, lx, y, colW, 114, "TargetESP", cfg.targetEspEnabled, cfg.accentColor);
        drawCardRow(ctx, lx + 12, y + 36, colW - 24, "Режим", AtmosphereAndTargetRenderer.TARGET_ESP_MODES[MathHelper.clamp(cfg.targetEspMode - 1, 0, 7)].substring(3));
        drawCardRow(ctx, lx + 12, y + 60, colW - 24, "Цели", AtmosphereAndTargetRenderer.TARGET_FILTERS[MathHelper.clamp(cfg.targetFilter, 0, 2)]);
        drawCardSwitchRow(ctx, lx + 12, y + 84, colW - 24, "Шейдерное свечение", cfg.targetEspShaderGlow, cfg.accentColor);

        drawModuleCard(ctx, lx, y + 124, colW, 92, "Hit Visuals", cfg.hitParticlesEnabled, cfg.accentColor);
        drawCardSwitchRow(ctx, lx + 12, y + 160, colW - 24, "Всплывающий урон", cfg.damagePopupsEnabled, cfg.accentColor);
        drawCardSwitchRow(ctx, lx + 12, y + 184, colW - 24, "Подсветка удара", cfg.hitColorEnabled, cfg.accentColor);

        drawModuleCard(ctx, rx, y, colW, 138, "Kill Phrases", cfg.killPhrasesEnabled, cfg.accentColor);
        drawCardSwitchRow(ctx, rx + 12, y + 36, colW - 24, "Срабатывать на мобов", cfg.killPhrasesMobs, cfg.accentColor);
        drawCardSwitchRow(ctx, rx + 12, y + 60, colW - 24, "Писать в общий чат", cfg.killPhrasesSendToChat, cfg.accentColor);
        String pLabel = (cfg.selectedPhraseIndex == -1) ? "Своя фраза" : (cfg.selectedPhraseIndex == 0 ? "Случайная" : "Пресет #" + cfg.selectedPhraseIndex);
        drawCardRow(ctx, rx + 12, y + 84, colW - 24, "Режим фразы", pLabel);

        int inputY = y + 108;
        SunRender2D.drawRoundedRect(ctx, rx + 12, inputY, colW - 24, 20, 5, editingCustomPhrase ? 0xFF22293B : 0xFF151924);
        String shownText = cfg.customKillPhrase + (editingCustomPhrase && ((System.currentTimeMillis() / 500) % 2 == 0) ? "|" : "");
        SunFont.drawScaledText(ctx, client, shownText, rx + 18, inputY + 6, 0.74f, editingCustomPhrase ? 0xFFFFD54F : 0xFFB0B8C8, false);
    }

    // =========================================================================
    // КАТЕГОРИЯ 1: RENDER (Punchy! 3D-Руки на 1-м месте + Снег и Метель без слова Pulse)
    // =========================================================================
    private void renderRenderModules(DrawContext ctx, int x, int y, int w, VisualConfig cfg) {
        int colW = (w - 10) / 2;
int lx = x, rx = x + colW + 10;
drawModuleCard(ctx, lx, y, colW, 114, "Punchy! 3D-Руки", cfg.punchyHandsEnabled, cfg.accentColor);
String[] swingNames = {"Punchy", "Разрез", "Круговой", "Сверху"};
drawCardRow(ctx, lx + 12, y + 36, colW - 24, "Анимация удара", swingNames[MathHelper.clamp(cfg.swingAnimationMode - 1, 0, 3)]);
String springStr = cfg.punchySpringStiffness > 1.3f ? "Мощная" : (cfg.punchySpringStiffness < 0.8f ? "Мягкая" : "Норма");
drawCardRow(ctx, lx + 12, y + 60, colW - 24, "Сила пружины", springStr);
drawCardSwitchRow(ctx, lx + 12, y + 84, colW - 24, "Скрыть ванильный рукав", cfg.punchyHideSleeve, cfg.accentColor);
drawModuleCard(ctx, lx, y + 124, colW, 138, "Снег и Метель", cfg.whiteSnowEnabled, cfg.accentColor);
drawCardRow(ctx, lx + 12, y + 160, colW - 24, "Дальность снега", cfg.snowRadius + " блоков");
drawCardSwitchRow(ctx, lx + 12, y + 184, colW - 24, "Кинематографичная метель", cfg.blizzardEnabled, cfg.accentColor);
drawCardSwitchRow(ctx, lx + 12, y + 208, colW - 24, "Позёмка и Снежное дыхание", cfg.frostBreathEnabled, cfg.accentColor);
drawModuleCard(ctx, rx, y, colW, 114, "Небо и Солнце", cfg.customSkyEnabled, cfg.accentColor);
drawCardRow(ctx, rx + 12, y + 36, colW - 24, "Пресет неба", AtmosphereAndTargetRenderer.SKY_PRESETS[MathHelper.clamp(cfg.skyPreset - 1, 0, 4)].substring(3));
drawCardSwitchRow(ctx, rx + 12, y + 60, colW - 24, "Сияющее Солнце", cfg.customSunEnabled, cfg.accentColor);
drawCardSwitchRow(ctx, rx + 12, y + 84, colW - 24, "Fullbright", cfg.fullbrightEnabled, cfg.accentColor);
drawModuleCard(ctx, rx, y + 124, colW, 114, "Движение и Шейдеры", cfg.shaderBloomGlow, cfg.accentColor);
drawCardSwitchRow(ctx, rx + 12, y + 160, colW - 24, "Jump Waves", cfg.jumpWavesEnabled, cfg.accentColor);
drawCardSwitchRow(ctx, rx + 12, y + 184, colW - 24, "Trails", cfg.trailsEnabled, cfg.accentColor);
drawCardSwitchRow(ctx, rx + 12, y + 208, colW - 24, "Player Aura", cfg.playerAuraEnabled, cfg.accentColor);
}
// =========================================================================
// КАТЕГОРИЯ 2: MISC (TargetHUD, Dynamic Island + Watermark, 3D World Lyrics, Totem HUD)
// =========================================================================
private void renderMiscModules(DrawContext ctx, int x, int y, int w, VisualConfig cfg) {
int colW = (w - 10) / 2;
int lx = x, rx = x + colW + 10;
drawModuleCard(ctx, lx, y, colW, 64, "TargetHUD", cfg.targetHudEnabled, cfg.accentColor);
SunFont.drawScaledText(ctx, client, "Перетаскивается при открытом чате", lx + 12, y + 38, 0.75f, 0xFF7A8599, false);
drawModuleCard(ctx, lx, y + 74, colW, 64, "Dynamic Island", cfg.dynamicIslandEnabled, cfg.accentColor);
SunFont.drawScaledText(ctx, client, "Ник • Статистика • Музыка • Гирлянда", lx + 12, y + 112, 0.75f, 0xFF7A8599, false);
drawModuleCard(ctx, lx, y + 148, colW, 64, "3D World Lyrics", cfg.worldLyricsEnabled, cfg.accentColor);
SunFont.drawScaledText(ctx, client, "Куплеты песни в 3D впереди игрока", lx + 12, y + 186, 0.75f, 0xFF7A8599, false);
drawModuleCard(ctx, rx, y, colW, 64, "Новогодняя гирлянда", cfg.holidayGarlandEnabled, cfg.accentColor);
SunFont.drawScaledText(ctx, client, "Огоньки на Dynamic Island", rx + 12, y + 38, 0.75f, 0xFF7A8599, false);
drawModuleCard(ctx, rx, y + 74, colW, 64, "Totem HUD", cfg.armorTotemHudEnabled, cfg.accentColor);
SunFont.drawScaledText(ctx, client, "Счётчик тотемов у хотбара", rx + 12, y + 112, 0.75f, 0xFF7A8599, false);
drawModuleCard(ctx, rx, y + 148, colW, 64, "Сброс позиций HUD", true, cfg.accentColor);
SunFont.drawScaledText(ctx, client, "Клик для возврата на стандартные места", rx + 12, y + 186, 0.75f, 0xFFFFD54F, false);
}
// =========================================================================
// КАТЕГОРИЯ 3: COSMETICS & KILL EFFECTS (С РАБОЧИМИ МАСКОТАМИ И ОПИСАНИЯМИ, БЕЗ КНОПКИ СНЯТЬ!)
// =========================================================================
private void renderCosmeticsAndEffects(DrawContext ctx, int x, int y, int w, int h, int mouseX, int mouseY, VisualConfig cfg) {
int pillW = (w - (COSMETIC_SUBTABS.length - 1) * 3) / COSMETIC_SUBTABS.length;
for (int i = 0; i < COSMETIC_SUBTABS.length; i++) {
int sx = x + i * (pillW + 3);
boolean sel = (i == cosmeticSubTab);
SunRender2D.drawRoundedRect(ctx, sx, y, pillW, 18, 6, sel ? cfg.accentColor : 0xFF141822);
SunFont.drawScaledText(ctx, client, COSMETIC_SUBTABS[i], sx + pillW / 2, y + 5, 0.62f, sel ? 0xFF0A0D18 : 0xFF9AA3B5, true);
}
// Слева — живое превью игрока (без лишней кнопки «Снять / Отключить»!)
int previewW = 146;
int subAreaY = y + 24;
int subAreaH = h - 24;
SunRender2D.drawRoundedRect(ctx, x, subAreaY, previewW, subAreaH, 10, 0xFF090B10);
if (client != null && client.player != null) {
InventoryScreen.drawEntity(ctx, x + 6, subAreaY + 12, x + previewW - 6, subAreaY + subAreaH - 12, 56, 0.0625f, mouseX, mouseY, client.player);
}
// Справа — сетка карточек 3 в ряд с визуальным превью и описанием
int cardsX = x + previewW + 8;
int cardsW = w - previewW - 8;
ctx.enableScissor(cardsX, subAreaY, cardsX + cardsW, subAreaY + subAreaH);
String[] names = switch (cosmeticSubTab) {
case 0 -> CosmeticsRenderer.WINGS_NAMES;
case 1 -> CosmeticsRenderer.HALO_NAMES;
case 2 -> CosmeticsRenderer.HAT_NAMES;
case 3 -> CosmeticsRenderer.AI_PET_NAMES;
case 4 -> CosmeticsRenderer.CAPE_NAMES;
case 5 -> HandsAndWeaponsRenderer.SWORD_NAMES;
case 6 -> HandsAndWeaponsRenderer.MACE_NAMES;
default -> KillEffectsRenderer.EFFECT_NAMES;
};
int curVal = getCosmeticValue(cosmeticSubTab, cfg);
int cols = 3, gap = 6;
int cardW = (cardsW - gap * (cols - 1)) / cols;
int cardH = 66;
float time = (System.currentTimeMillis() % 100_000L) / 1000.0f;
for (int i = 0; i < names.length; i++) {
int cx = cardsX + (i % cols) * (cardW + gap);
int cy = subAreaY + (i / cols) * (cardH + gap) - scrollOffset;
if (cy + cardH < subAreaY || cy > subAreaY + subAreaH) continue;
boolean sel = (curVal == i + 1);
SunRender2D.drawRoundedRect(ctx, cx, cy, cardW, cardH, 8, sel ? 0xFF1E2538 : 0xFF131722);
if (cosmeticSubTab == 3) {
// В подвкладке ИИ-Петы рисуем точных маскотов Claude, ChatGPT, DeepSeek, Gemini прямо поверх карточки!
SunAiMascots.drawMascot(ctx, i + 1, cx + cardW / 2.0f, cy + 25.0f, 26.0f, time);
} else {
// Аккуратная визуальная эмблема стиля и описание особенности
int badgeCol = getStylePreviewColor(i);
SunRender2D.drawRoundedRect(ctx, cx + cardW / 2 - 11, cy + 10, 22, 22, 7, (0x33 << 24) | (badgeCol & 0x00FFFFFF));
SunRender2D.drawRoundedRect(ctx, cx + cardW / 2 - 5, cy + 16, 10, 10, 5, badgeCol);
}
String subDesc = getCosmeticDescription(cosmeticSubTab, i);
SunFont.drawScaledText(ctx, client, subDesc, cx + cardW / 2, cy + cardH - 22, 0.58f, 0xFF7A8599, true);
SunFont.drawScaledText(ctx, client, names[i], cx + cardW / 2, cy + cardH - 11, 0.64f, sel ? 0xFFFFD54F : 0xFFE6ECF5, true);
}
ctx.disableScissor();
}
private String getCosmeticDescription(int subTab, int idx) {
return switch (subTab) {
case 0 -> "Перья со свечением";
case 1 -> "Световой обруч";
case 2 -> "3D-аксессуар";
case 3 -> switch (idx) {
case 0 -> "Узел OpenAI";
case 1 -> "Пиксель-краб";
case 2 -> "Синий кит";
default -> "4-цветная искра";
};
case 4 -> "Физика ткани";
case 5 -> (idx >= 20 ? "Зимний клинок" : "Живой 3D-меч");
case 6 -> "Тяжёлая 3D-булава";
default -> (idx >= 16 ? "Зимний 3D-шейдер" : "3D-анимация килла");
};
}
private int getStylePreviewColor(int idx) {
int[] cols = {0xFF00E5FF, 0xFFFF5722, 0xFFD500F9, 0xFF00E676, 0xFFFFEA00, 0xFF80D8FF, 0xFFFF1744};
return cols[idx % cols.length];
}
private void renderThemesTab(DrawContext ctx, int x, int y, int w, VisualConfig cfg) {
int cols = 2, gap = 10;
int cardW = (w - gap) / cols;
int cardH = 44;
for (int i = 0; i < THEME_NAMES.length; i++) {
int cx = x + (i % cols) * (cardW + gap);
int cy = y + (i / cols) * (cardH + gap);
boolean sel = (cfg.accentColor == ACCENT_THEMES[i]);
SunRender2D.drawRoundedRect(ctx, cx, cy, cardW, cardH, 9, sel ? 0xFF1B2130 : 0xFF121620);
SunRender2D.drawRoundedRect(ctx, cx + 12, cy + 12, 20, 20, 6, ACCENT_THEMES[i]);
SunFont.drawScaledText(ctx, client, THEME_NAMES[i], cx + 42, cy + 17, 0.85f, sel ? 0xFFFFFFFF : 0xFFB0B8C8, false);
}
}
// =========================================================================
// КАТЕГОРИЯ 5: ПОЛНОЦЕННАЯ СИСТЕМА КОНФИГОВ (.sunvis)
// =========================================================================
private void renderConfigsTab(DrawContext ctx, int x, int y, int w) {
VisualConfig cfg = VisualConfig.INSTANCE;
boolean blink = (System.currentTimeMillis() / 500L) % 2 == 0;
// Верхняя панель создания нового .sunvis конфига
SunRender2D.drawRoundedRect(ctx, x, y, w, 66, 10, 0xFF12151F);
SunFont.drawScaledText(ctx, client, "Создать / Сохранить конфиг (.sunvis)   |   Активен: " + VisualConfig.activeConfigName + ".sunvis", x + 12, y + 10, 0.80f, 0xFFFFFFFF, false);
int inputW = w - 150;
SunRender2D.drawRoundedRect(ctx, x + 12, y + 30, inputW, 22, 6, editingConfigName ? 0xFF1F2638 : 0xFF161A26);
String shown = configNameInput.isEmpty() && !editingConfigName
? "Введите имя (например: xdwd)"
: (configNameInput + (editingConfigName && blink ? "|" : ""));
SunFont.drawScaledText(ctx, client, shown, x + 18, y + 37, 0.78f, configNameInput.isEmpty() && !editingConfigName ? 0xFF5D667A : 0xFFFFD54F, false);
int saveBtnX = x + 18 + inputW;
SunRender2D.drawRoundedRect(ctx, saveBtnX, y + 30, 120, 22, 6, cfg.accentColor);
SunFont.drawScaledText(ctx, client, "Сохранить .sunvis", saveBtnX + 60, y + 37, 0.78f, 0xFF0A0D18, true);
// Список сохранённых .sunvis конфигов
List configs = VisualConfig.listConfigs();
int listTop = y + 76;
for (int i = 0; i < Math.min(configs.size(), 6); i++) {
            String name = String.valueOf(configs.get(i));
int rowY = listTop + i * 32;
boolean isCur = name.equals(VisualConfig.activeConfigName);
SunRender2D.drawRoundedRect(ctx, x, rowY, w, 26, 7, isCur ? 0xFF192030 : 0xFF12151F);
SunFont.drawScaledText(ctx, client, name + ".sunvis", x + 12, rowY + 9, 0.82f, isCur ? cfg.accentColor : 0xFFE6ECF5, false);
int loadX = x + w - 134;
SunRender2D.drawRoundedRect(ctx, loadX, rowY + 4, 62, 18, 5, 0xFF1F2738);
SunFont.drawScaledText(ctx, client, "Загрузить", loadX + 31, rowY + 9, 0.70f, 0xFF69F0AE, true);
if (!"default".equals(name)) {
int delX = x + w - 66;
SunRender2D.drawRoundedRect(ctx, delX, rowY + 4, 54, 18, 5, 0xFF2B1820);
SunFont.drawScaledText(ctx, client, "Удалить", delX + 27, rowY + 9, 0.70f, 0xFFFF8A80, true);
}
}
}
private void drawModuleCard(DrawContext ctx, int x, int y, int w, int h, String title, boolean enabled, int accent) {
SunRender2D.drawRoundedRect(ctx, x, y, w, h, 10, 0xFF12151F);
SunFont.drawScaledText(ctx, client, title, x + 12, y + 11, 0.92f, 0xFFFFFFFF, false);
SunRender2D.drawSwitchToggle(ctx, x + w - 38, y + 9, enabled, accent);
}
private void drawCardRow(DrawContext ctx, int x, int y, int w, String label, String value) {
SunFont.drawScaledText(ctx, client, label, x, y + 3, 0.78f, 0xFF8C96A8, false);
int vw = SunFont.getWidth(client, value) + 12;
SunRender2D.drawRoundedRect(ctx, x + w - vw, y, vw, 16, 5, 0xFF1A1F2E);
SunFont.drawScaledText(ctx, client, value, x + w - vw + 6, y + 4, 0.74f, 0xFFE6ECF5, false);
}
private void drawCardSwitchRow(DrawContext ctx, int x, int y, int w, String label, boolean state, int accent) {
SunFont.drawScaledText(ctx, client, label, x, y + 3, 0.78f, 0xFFB0B8C8, false);
SunRender2D.drawSwitchToggle(ctx, x + w - 26, y, state, accent);
}
@Override
public boolean keyPressed(KeyInput input) {
if (editingCustomPhrase) {
VisualConfig cfg = VisualConfig.INSTANCE;
if (input.key() == GLFW.GLFW_KEY_ENTER || input.key() == GLFW.GLFW_KEY_ESCAPE) {
editingCustomPhrase = false;
cfg.selectedPhraseIndex = -1;
VisualConfig.save();
return true;
}
if (input.key() == GLFW.GLFW_KEY_BACKSPACE && !cfg.customKillPhrase.isEmpty()) {
cfg.customKillPhrase = cfg.customKillPhrase.substring(0, cfg.customKillPhrase.length() - 1);
cfg.selectedPhraseIndex = -1;
VisualConfig.save();
return true;
}
return true;
}
if (editingConfigName) {
if (input.key() == GLFW.GLFW_KEY_ENTER) {
editingConfigName = false;
if (!configNameInput.isBlank()) {
VisualConfig.saveNamed(configNameInput);
configNameInput = "";
}
return true;
}
if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
editingConfigName = false;
return true;
}
if (input.key() == GLFW.GLFW_KEY_BACKSPACE && !configNameInput.isEmpty()) {
configNameInput = configNameInput.substring(0, configNameInput.length() - 1);
return true;
}
return true;
}
return super.keyPressed(input);
}
@Override
public boolean charTyped(CharInput input) {
char chr = (char) input.codepoint();
if (editingCustomPhrase) {
if (chr >= 32 && VisualConfig.INSTANCE.customKillPhrase.length() < 64) {
VisualConfig.INSTANCE.customKillPhrase += chr;
VisualConfig.INSTANCE.selectedPhraseIndex = -1;
VisualConfig.save();
}
return true;
}
if (editingConfigName) {
if (chr >= 32 && configNameInput.length() < 24) {
configNameInput += chr;
}
return true;
}
return super.charTyped(input);
}
@Override
public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
int maxScroll = (activeCategory == 3) ? 280 : 40;
scrollOffset = MathHelper.clamp(scrollOffset - (int) (verticalAmount * 24), 0, maxScroll);
return true;
}
@Override
public boolean mouseClicked(Click click, boolean doubled) {
if (click.button() != 0) return super.mouseClicked(click, doubled);
double mx = click.x(), my = click.y();
VisualConfig cfg = VisualConfig.INSTANCE;
int sideW = 148;
for (int i = 0; i < CATEGORIES.length; i++) {
int itemY = guiY + 52 + i * 29 + (i >= 4 ? 12 : 0);
if (isHov(mx, my, guiX + 12, itemY, sideW - 24, 23)) {
activeCategory = i;
scrollOffset = 0;
editingCustomPhrase = false;
editingConfigName = false;
return true;
}
}
int bodyX = guiX + sideW + 6;
int gridY = guiY + 38 - scrollOffset;
int bodyW = guiW - sideW - 18;
int colW = (bodyW - 10) / 2;
int lx = bodyX, rx = bodyX + colW + 10;
if (activeCategory == 0) {
if (isHov(mx, my, lx + colW - 42, gridY + 6, 34, 20)) { cfg.targetEspEnabled = !cfg.targetEspEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, lx + 12, gridY + 36, colW - 24, 18)) { cfg.targetEspMode = (cfg.targetEspMode % 8) + 1; VisualConfig.save(); return true; }
if (isHov(mx, my, lx + 12, gridY + 60, colW - 24, 18)) { cfg.targetFilter = (cfg.targetFilter + 1) % 3; VisualConfig.save(); return true; }
if (isHov(mx, my, lx + 12, gridY + 84, colW - 24, 18)) { cfg.targetEspShaderGlow = !cfg.targetEspShaderGlow; VisualConfig.save(); return true; }
if (isHov(mx, my, lx + colW - 42, gridY + 130, 34, 20)) { cfg.hitParticlesEnabled = !cfg.hitParticlesEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, lx + 12, gridY + 160, colW - 24, 18)) { cfg.damagePopupsEnabled = !cfg.damagePopupsEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, lx + 12, gridY + 184, colW - 24, 18)) { cfg.hitColorEnabled = !cfg.hitColorEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, rx + colW - 42, gridY + 6, 34, 20)) { cfg.killPhrasesEnabled = !cfg.killPhrasesEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, rx + 12, gridY + 36, colW - 24, 18)) { cfg.killPhrasesMobs = !cfg.killPhrasesMobs; VisualConfig.save(); return true; }
if (isHov(mx, my, rx + 12, gridY + 60, colW - 24, 18)) { cfg.killPhrasesSendToChat = !cfg.killPhrasesSendToChat; VisualConfig.save(); return true; }
if (isHov(mx, my, rx + 12, gridY + 84, colW - 24, 18)) {
cfg.selectedPhraseIndex++;
if (cfg.selectedPhraseIndex > KillEffectsRenderer.DEFAULT_PHRASES.length) cfg.selectedPhraseIndex = -1;
VisualConfig.save();
return true;
}
if (isHov(mx, my, rx + 12, gridY + 108, colW - 24, 20)) {
editingCustomPhrase = !editingCustomPhrase;
cfg.selectedPhraseIndex = -1;
return true;
}
} else if (activeCategory == 1) {
if (isHov(mx, my, lx + colW - 42, gridY + 6, 34, 20)) { cfg.punchyHandsEnabled = !cfg.punchyHandsEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, lx + 12, gridY + 36, colW - 24, 18)) { cfg.swingAnimationMode = (cfg.swingAnimationMode % 4) + 1; VisualConfig.save(); return true; }
if (isHov(mx, my, lx + 12, gridY + 60, colW - 24, 18)) { cfg.punchySpringStiffness = (cfg.punchySpringStiffness < 0.8f) ? 1.0f : (cfg.punchySpringStiffness < 1.3f ? 1.6f : 0.6f); VisualConfig.save(); return true; }
if (isHov(mx, my, lx + 12, gridY + 84, colW - 24, 18)) { cfg.punchyHideSleeve = !cfg.punchyHideSleeve; VisualConfig.save(); return true; }
if (isHov(mx, my, lx + colW - 42, gridY + 130, 34, 20)) { cfg.whiteSnowEnabled = !cfg.whiteSnowEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, lx + 12, gridY + 160, colW - 24, 18)) { cfg.snowRadius = (cfg.snowRadius >= 256) ? 128 : 256; AtmosphereAndTargetRenderer.invalidateSnowNow(); VisualConfig.save(); return true; }
if (isHov(mx, my, lx + 12, gridY + 184, colW - 24, 18)) { cfg.blizzardEnabled = !cfg.blizzardEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, lx + 12, gridY + 208, colW - 24, 18)) { cfg.frostBreathEnabled = !cfg.frostBreathEnabled; cfg.snowDriftEnabled = cfg.frostBreathEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, rx + colW - 42, gridY + 6, 34, 20)) { cfg.customSkyEnabled = !cfg.customSkyEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, rx + 12, gridY + 36, colW - 24, 18)) { cfg.skyPreset = (cfg.skyPreset % 5) + 1; VisualConfig.save(); return true; }
if (isHov(mx, my, rx + 12, gridY + 60, colW - 24, 18)) { cfg.customSunEnabled = !cfg.customSunEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, rx + 12, gridY + 84, colW - 24, 18)) { cfg.fullbrightEnabled = !cfg.fullbrightEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, rx + colW - 42, gridY + 130, 34, 20)) { cfg.shaderBloomGlow = !cfg.shaderBloomGlow; VisualConfig.save(); return true; }
if (isHov(mx, my, rx + 12, gridY + 160, colW - 24, 18)) { cfg.jumpWavesEnabled = !cfg.jumpWavesEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, rx + 12, gridY + 184, colW - 24, 18)) { cfg.trailsEnabled = !cfg.trailsEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, rx + 12, gridY + 208, colW - 24, 18)) { cfg.playerAuraEnabled = !cfg.playerAuraEnabled; VisualConfig.save(); return true; }
} else if (activeCategory == 2) {
if (isHov(mx, my, lx, gridY, colW, 64)) { cfg.targetHudEnabled = !cfg.targetHudEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, lx, gridY + 74, colW, 64)) { cfg.dynamicIslandEnabled = !cfg.dynamicIslandEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, lx, gridY + 148, colW, 64)) { cfg.worldLyricsEnabled = !cfg.worldLyricsEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, rx, gridY, colW, 64)) { cfg.holidayGarlandEnabled = !cfg.holidayGarlandEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, rx, gridY + 74, colW, 64)) { cfg.armorTotemHudEnabled = !cfg.armorTotemHudEnabled; VisualConfig.save(); return true; }
if (isHov(mx, my, rx, gridY + 148, colW, 64)) {
cfg.dynamicIslandX = -1; cfg.dynamicIslandY = 8;
cfg.targetHudX = -1; cfg.targetHudY = -1;
cfg.armorHudX = -1; cfg.armorHudY = -1;
cfg.cornerPetX = -1; cfg.cornerPetY = -1;
VisualConfig.save();
return true;
}
} else if (activeCategory == 3) {
int subTop = guiY + 38;
int subAreaH = guiH - 62;
int pillW = (bodyW - (COSMETIC_SUBTABS.length - 1) * 3) / COSMETIC_SUBTABS.length;
for (int i = 0; i < COSMETIC_SUBTABS.length; i++) {
int sx = bodyX + i * (pillW + 3);
if (isHov(mx, my, sx, subTop, pillW, 18)) {
cosmeticSubTab = i;
scrollOffset = 0;
return true;
}
}
int previewW = 146;
int subAreaY = subTop + 24;
int cardsX = bodyX + previewW + 8;
int cardsW = bodyW - previewW - 8;
int maxItems = switch (cosmeticSubTab) {
case 3 -> 4;
case 5 -> 22;
case 6 -> 5;
case 7 -> 22;
default -> 15;
};
int cols = 3, gap = 6;
int cardW = (cardsW - gap * (cols - 1)) / cols;
int cardH = 66;
for (int i = 0; i < maxItems; i++) {
int cx = cardsX + (i % cols) * (cardW + gap);
int cy = subAreaY + (i / cols) * (cardH + gap) - scrollOffset;
if (cy + cardH >= subAreaY && cy <= subAreaY + subAreaH && isHov(mx, my, cx, cy, cardW, cardH)) {
int cur = getCosmeticValue(cosmeticSubTab, cfg);
setCosmeticValue(cosmeticSubTab, (cur == i + 1) ? 0 : (i + 1), cfg);
VisualConfig.save();
return true;
}
}
} else if (activeCategory == 4) {
int cols = 2, gap = 10;
int cardW = (bodyW - gap) / cols;
int cardH = 44;
int top = guiY + 38;
for (int i = 0; i < THEME_NAMES.length; i++) {
int cx = bodyX + (i % cols) * (cardW + gap);
int cy = top + (i / cols) * (cardH + gap);
if (isHov(mx, my, cx, cy, cardW, cardH)) {
cfg.accentColor = ACCENT_THEMES[i];
cfg.targetEspColor = ACCENT_THEMES[i];
VisualConfig.save();
return true;
}
}
} else {
int top = guiY + 38;
int inputW = bodyW - 150;
if (isHov(mx, my, bodyX + 12, top + 30, inputW, 22)) {
editingConfigName = true;
return true;
}
int saveBtnX = bodyX + 18 + inputW;
if (isHov(mx, my, saveBtnX, top + 30, 120, 22)) {
editingConfigName = false;
String targetName = configNameInput.isBlank() ? VisualConfig.activeConfigName : configNameInput;
VisualConfig.saveNamed(targetName);
configNameInput = "";
return true;
}
List configs = VisualConfig.listConfigs();
int listTop = top + 76;
for (int i = 0; i < Math.min(configs.size(), 6); i++) {
            String name = String.valueOf(configs.get(i));
int rowY = listTop + i * 32;
int loadX = bodyX + bodyW - 134;
if (isHov(mx, my, loadX, rowY + 4, 62, 18)) {
VisualConfig.loadNamed(name);
AtmosphereAndTargetRenderer.invalidateSnowNow();
return true;
}
if (!"default".equals(name)) {
int delX = bodyX + bodyW - 66;
if (isHov(mx, my, delX, rowY + 4, 54, 18)) {
VisualConfig.deleteNamed(name);
return true;
}
}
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
case 6 -> cfg.customMaceStyle;
default -> cfg.killEffectsEnabled ? cfg.killEffectId : 0;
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
case 6 -> cfg.customMaceStyle = val;
default -> {
if (val == 0) cfg.killEffectsEnabled = false;
else { cfg.killEffectsEnabled = true; cfg.killEffectId = val; }
}
}
}
private boolean isHov(double mx, double my, int x, int y, int w, int h) {
return mx >= x && mx <= x + w && my >= y && my <= y + h;
}
@Override
public boolean shouldPause() {
return false;
}
}
