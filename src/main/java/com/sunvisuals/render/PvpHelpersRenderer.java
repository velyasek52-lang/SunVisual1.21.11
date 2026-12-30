package com.sunvisuals.render;

import com.sunvisuals.SunFont;
import com.sunvisuals.SunRender2D;
import com.sunvisuals.core.VisualConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;

public class PvpHelpersRenderer {

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };

    private static final String[] ARMOR_SHORT_NAMES = {
            "Шлем", "Нагр.", "Поножи", "Ботинки"
    };

    public static void renderAll(DrawContext ctx, MinecraftClient client) {
        if (client == null || client.player == null) return;
        VisualConfig cfg = VisualConfig.INSTANCE;

        if (cfg.critCrosshairEnabled) {
            renderCritAndCooldownCrosshair(ctx, client, cfg.accentColor);
        }
        if (cfg.potionTimersHudEnabled) {
            renderPotionAndCooldownTimers(ctx, client);
        }
        if (cfg.armorDurabilityHudEnabled) {
            renderArmorDurabilityHud(ctx, client);
        }
    }

    private static void renderCritAndCooldownCrosshair(DrawContext ctx, MinecraftClient client, int accent) {
        if (!client.options.getPerspective().isFirstPerson()) return;

        float cooldown = client.player.getAttackCooldownProgress(0.0f);
        boolean isCritWindow = cooldown >= 0.9f
                && client.player.fallDistance > 0.0f
                && !client.player.isOnGround()
                && !client.player.isClimbing()
                && !client.player.isTouchingWater();

        int cx = ctx.getScaledWindowWidth() / 2;
        int cy = ctx.getScaledWindowHeight() / 2;

        if (cooldown >= 0.99f && !isCritWindow) return;

        int ringCol = isCritWindow ? 0xFFFFD54F : accent;
        int segments = 24;
        int filled = Math.max(1, (int) (segments * cooldown));
        float radius = 10.5f;

        for (int i = 0; i != filled; i++) {
            float angle = -MathHelper.HALF_PI + (i / (float) segments) * MathHelper.TAU;
            int px = cx + Math.round(MathHelper.cos(angle) * radius);
            int py = cy + Math.round(MathHelper.sin(angle) * radius);
            ctx.fill(px - 1, py - 1, px + 1, py + 1, ringCol);
        }

        if (isCritWindow) {
            SunFont.drawScaledText(ctx, client, "CRIT", cx, cy + 14, 0.72f, 0xFFFFD54F, true);
        }
    }

    private static void renderPotionAndCooldownTimers(DrawContext ctx, MinecraftClient client) {
        List rows = new ArrayList();

        addEffectIfActive(client, StatusEffects.STRENGTH, "Сила", 0xFFFF5252, rows);
        addEffectIfActive(client, StatusEffects.SPEED, "Скорость", 0xFF40C4FF, rows);
        addEffectIfActive(client, StatusEffects.FIRE_RESISTANCE, "Огнест.", 0xFFFFAB40, rows);
        addEffectIfActive(client, StatusEffects.REGENERATION, "Реген.", 0xFFFF80AB, rows);
        addEffectIfActive(client, StatusEffects.RESISTANCE, "Сопрот.", 0xFFB388FF, rows);

        float pearlCd = client.player.getItemCooldownManager().getCooldownProgress(Items.ENDER_PEARL.getDefaultStack(), 0.0f);
        if (pearlCd > 0.01f) {
            rows.add(new TimerEntry("Пёрл", String.format("%.0f%%", pearlCd * 100.0f), 0xFF00E5FF));
        }

        float gappleCd = client.player.getItemCooldownManager().getCooldownProgress(Items.ENCHANTED_GOLDEN_APPLE.getDefaultStack(), 0.0f);
        if (gappleCd > 0.01f) {
            rows.add(new TimerEntry("Чарка", String.format("%.0f%%", gappleCd * 100.0f), 0xFFFFD54F));
        }

        if (rows.isEmpty()) return;

        int x = 10;
        int y = ctx.getScaledWindowHeight() / 2 - (rows.size() * 19) / 2;

        for (int i = 0; i != rows.size(); i++) {
            TimerEntry entry = (TimerEntry) rows.get(i);
            int rowY = y + i * 19;
            SunRender2D.drawGlassPanel(ctx, x, rowY, 92, 16, 6, 0xCC0B0D14);
            ctx.fill(x + 3, rowY + 4, x + 5, rowY + 12, entry.color);
            SunFont.drawScaledText(ctx, client, entry.label, x + 9, rowY + 4, 0.78f, 0xFFE6ECF5, false);
            int tw = SunFont.getWidth(client, entry.timeText);
            SunFont.drawScaledText(ctx, client, entry.timeText, x + 86 - (int) (tw * 0.78f), rowY + 4, 0.78f, entry.color, false);
        }
    }

    private static void addEffectIfActive(MinecraftClient client, net.minecraft.registry.entry.RegistryEntry effect, String title, int color, List out) {
        StatusEffectInstance inst = client.player.getStatusEffect(effect);
        if (inst == null) return;
        if (inst.isInfinite()) {
            out.add(new TimerEntry(title, "∞", color));
            return;
        }
        int totalSec = Math.max(0, inst.getDuration() / 20);
        int min = totalSec / 60;
        int sec = totalSec % 60;
        String timeStr = (min > 0) ? String.format("%d:%02d", min, sec) : (sec + "с");
        out.add(new TimerEntry(title, timeStr, color));
    }

    private static void renderArmorDurabilityHud(DrawContext ctx, MinecraftClient client) {
        List armorLines = new ArrayList();
        for (int i = 0; i != 4; i++) {
            ItemStack stack = client.player.getEquippedStack(ARMOR_SLOTS[i]);
            if (stack.isEmpty() || !stack.isDamageable()) continue;
            int max = Math.max(1, stack.getMaxDamage());
            int rem = Math.max(0, max - stack.getDamage());
            int pct = MathHelper.clamp((int) ((rem * 100.0f) / max), 0, 100);
            int col = pct > 55 ? 0xFF69F0AE : (pct > 25 ? 0xFFFFD54F : 0xFFFF5252);
            armorLines.add(new TimerEntry(ARMOR_SHORT_NAMES[i], pct + "%", col));
        }

        if (armorLines.isEmpty()) return;

        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();
        int x = sw / 2 - 172;
        int y = sh - 18 - armorLines.size() * 15;

        for (int i = 0; i != armorLines.size(); i++) {
            TimerEntry e = (TimerEntry) armorLines.get(i);
            int ry = y + i * 15;
            SunRender2D.drawRoundedRect(ctx, x, ry, 74, 13, 5, 0xC40B0D14);
            SunFont.drawScaledText(ctx, client, e.label, x + 6, ry + 3, 0.72f, 0xFFB0B8C8, false);
            int pw = SunFont.getWidth(client, e.timeText);
            SunFont.drawScaledText(ctx, client, e.timeText, x + 68 - (int) (pw * 0.72f), ry + 3, 0.72f, e.color, false);
        }
    }

    private record TimerEntry(String label, String timeText, int color) {}
}
