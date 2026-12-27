package com.sunvisuals;

import com.sunvisuals.core.VisualConfig;
import com.sunvisuals.render.KillEffectsRenderer;
import com.sunvisuals.render.WorldVisualsRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.Set;

public class SunVisualsClient implements ClientModInitializer {

    private static KeyBinding openGuiKey;
    private static final Set<Integer> DEAD_TRACKED = new HashSet<>();

    @Override
    public void onInitializeClient() {
        // 1. Загружаем конфиг и запускаем трекер музыки для Dynamic Island и World Lyrics
        VisualConfig.load();
        SunMediaTracker.init();

        // 2. Бинд на открытие меню (Right Shift)
        openGuiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.sunvisuals.menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.sunvisuals"
        ));

        // 3. Тик клиента: проверка нажатия Right Shift и отслеживание смертей рядом для 16 килл-эффектов
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGuiKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new CsGuiScreen());
                }
            }

            if (client.world != null && client.player != null) {
                for (Entity entity : client.world.getEntities()) {
                    if (entity instanceof LivingEntity living && entity != client.player) {
                        if (living.isDead() || living.getHealth() <= 0.0f) {
                            if (DEAD_TRACKED.add(living.getId())) {
                                // Спавним выбранный килл-эффект (включая 16-го Вардена!)
                                KillEffectsRenderer.spawn(living.getPos(), living.getYaw());
                            }
                        } else {
                            DEAD_TRACKED.remove(living.getId());
                        }
                    }
                }
                if (DEAD_TRACKED.size() > 200) {
                    DEAD_TRACKED.clear();
                }
            }
        });

        // 4. 3D-рендер мира: чистое небо, белый снег без миганий, килл-эффекты и World Lyrics
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            if (context.matrixStack() == null || context.consumers() == null) return;
            Vec3d camPos = context.camera().getPos();

            WorldVisualsRenderer.renderWorldVisuals(context.matrixStack(), context.consumers(), camPos);
            KillEffectsRenderer.renderWorld(context.matrixStack(), context.consumers(), camPos);
            SunMediaTracker.renderWorldLyrics(context.matrixStack(), context.consumers(), camPos);
        });
    }
}
