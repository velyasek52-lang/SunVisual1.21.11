package com.sunvisuals;

import com.sunvisuals.core.VisualConfig;
import com.sunvisuals.render.AtmosphereAndTargetRenderer;
import com.sunvisuals.render.CosmeticsRenderer;
import com.sunvisuals.render.KillEffectsRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.Set;

public class SunVisualsClient implements ClientModInitializer {

    private static KeyBinding openGuiKey;
    private static final Set<Integer> DEAD_TRACKED = new HashSet<>();

    // Перетаскивание HUD-модулей при открытом чате (0=нет, 1=Island, 2=TargetHUD, 3=ArmorHUD, 4=AiPet)
    private static int draggingHudId = 0;
    private static int dragOffsetX = 0;
    private static int dragOffsetY = 0;

    @Override
    public void onInitializeClient() {
        VisualConfig.load();
        SunMediaTracker.init();

        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.sunvisuals.menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyBinding.Category.MISC
        ));

        // Мгновенное обновление снега за 0 мс при ломании блока
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            AtmosphereAndTargetRenderer.invalidateSnowNow();
        });

        // Мгновенное появление снега за 0 мс при установке блока
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (world.isClient()) {
                MinecraftClient.getInstance().execute(AtmosphereAndTargetRenderer::invalidateSnowNow);
            }
            return ActionResult.PASS;
        });

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient() && entity != null) {
                AtmosphereAndTargetRenderer.onPlayerAttackEntity(entity);
            }
            return ActionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new CsGuiScreen());
                }
            }

            if (client.world != null && client.player != null) {
                AtmosphereAndTargetRenderer.tickClientEffects(client);

                for (Entity entity : client.world.getEntities()) {
                    if (entity instanceof LivingEntity living && entity != client.player) {
                        if (living.isDead() || living.getHealth() <= 0.0f) {
                            if (DEAD_TRACKED.add(living.getId())) {
                                // Срабатывает СТРОГО только на тех, кого ударил лично ты в последние 5 секунд!
                                if (AtmosphereAndTargetRenderer.wasAttackedByMe(living.getId(), 5000L)) {
                                    KillEffectsRenderer.spawn(living);
                                }
                            }
                        } else {
                            DEAD_TRACKED.remove(living.getId());
                        }
                    }
                }
                if (DEAD_TRACKED.size() > 250) {
                    DEAD_TRACKED.clear();
                }
            }
        });

        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            if (context.matrices() == null || context.consumers() == null) return;
            Vec3d camPos = context.worldState().cameraRenderState.pos;
            float tickDelta = MinecraftClient.getInstance().getRenderTickCounter().getTickProgress(true);

            AtmosphereAndTargetRenderer.renderAll(context.matrices(), context.consumers(), camPos, tickDelta);
            CosmeticsRenderer.renderAllPlayersInWorld(context.matrices(), context.consumers(), camPos, tickDelta);
            KillEffectsRenderer.renderWorld(context.matrices(), context.consumers(), camPos);
            SunMediaTracker.renderWorldLyricsInFrontOfPlayer(context.matrices(), context.consumers(), camPos, tickDelta);
        });
    }

    public static boolean handleHudMouseClick(double mx, double my, int screenW, int screenH) {
        VisualConfig cfg = VisualConfig.INSTANCE;

        int ix = (cfg.dynamicIslandX >= 0) ? cfg.dynamicIslandX : (screenW / 2 - 120);
        int iy = (cfg.dynamicIslandY >= 0) ? cfg.dynamicIslandY : 8;
        if (cfg.dynamicIslandEnabled && inBox(mx, my, ix, iy, 240, 22)) {
            draggingHudId = 1; dragOffsetX = (int) mx - ix; dragOffsetY = (int) my - iy; return true;
        }

        int tx = (cfg.targetHudX >= 0) ? cfg.targetHudX : (screenW / 2 + 24);
        int ty = (cfg.targetHudY >= 0) ? cfg.targetHudY : (screenH / 2 + 12);
        if (cfg.targetHudEnabled && inBox(mx, my, tx, ty, 142, 40)) {
            draggingHudId = 2; dragOffsetX = (int) mx - tx; dragOffsetY = (int) my - ty; return true;
        }

        int ax = (cfg.armorHudX >= 0) ? cfg.armorHudX : (screenW / 2 + 98);
        int ay = (cfg.armorHudY >= 0) ? cfg.armorHudY : (screenH - 22);
        if (cfg.armorTotemHudEnabled && inBox(mx, my, ax, ay, 72, 18)) {
            draggingHudId = 3; dragOffsetX = (int) mx - ax; dragOffsetY = (int) my - ay; return true;
        }

        int px = (cfg.cornerPetX >= 0) ? cfg.cornerPetX : (screenW - 66);
        int py = (cfg.cornerPetY >= 0) ? cfg.cornerPetY : (screenH - 66);
        if (cfg.selectedPet > 0 && inBox(mx, my, px, py, 54, 54)) {
            draggingHudId = 4; dragOffsetX = (int) mx - px; dragOffsetY = (int) my - py; return true;
        }

        return false;
    }

    public static void handleHudMouseDrag(double mx, double my) {
        if (draggingHudId == 0) return;
        VisualConfig cfg = VisualConfig.INSTANCE;
        int nx = (int) mx - dragOffsetX;
        int ny = (int) my - dragOffsetY;

        switch (draggingHudId) {
            case 1 -> { cfg.dynamicIslandX = nx; cfg.dynamicIslandY = ny; }
            case 2 -> { cfg.targetHudX = nx; cfg.targetHudY = ny; }
            case 3 -> { cfg.armorHudX = nx; cfg.armorHudY = ny; }
            case 4 -> { cfg.cornerPetX = nx; cfg.cornerPetY = ny; }
        }
    }

    public static void handleHudMouseRelease() {
        if (draggingHudId != 0) {
            draggingHudId = 0;
            VisualConfig.save();
        }
    }

    private static boolean inBox(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
}
