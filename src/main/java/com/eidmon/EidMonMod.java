package com.eidmon;

import com.eidmon.network.CounterSyncPayload;
import com.eidmon.network.DebugMessagePayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class EidMonMod implements ClientModInitializer {

    private final EntityIdTracker tracker = new EntityIdTracker();
    private final EidMonHud hud = new EidMonHud(tracker);
    private boolean needsSeed = false;

    @Override
    public void onInitializeClient() {
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("eidmon", "category"));

        KeyBinding hudToggle = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.eidmon.toggle_hud",
                GLFW.GLFW_KEY_F9,
                category
        ));

        KeyBinding collideKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.eidmon.collide",
                InputUtil.Type.MOUSE,
                GLFW.GLFW_MOUSE_BUTTON_4,
                category
        ));

        // Receive server counter sync
        ClientPlayNetworking.registerGlobalReceiver(CounterSyncPayload.ID, (payload, context) -> {
            EntityIdTracker.onServerCounterSync(payload.currentId());
        });

        // Receive debug messages from server
        ClientPlayNetworking.registerGlobalReceiver(DebugMessagePayload.ID, (payload, context) -> {
            if (context.client().player != null) {
                context.client().player.sendMessage(
                        Text.literal(payload.message()).formatted(Formatting.GRAY), false);
            }
        });

        // Reset on join, seed from existing entities
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            tracker.reset();
            needsSeed = true;
        });

        // Reset on disconnect
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            tracker.reset();
            EntityIdTracker.setDebugMode(false);
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (hudToggle.wasPressed()) {
                EidMonConfig.INSTANCE.hudEnabled = !EidMonConfig.INSTANCE.hudEnabled;
                EidMonConfig.INSTANCE.save();
            }
            if (collideKey.wasPressed() && client.world != null) {
                EidMonCommand.runCollide(client);
            }
            if (client.world != null && EidMonConfig.INSTANCE.enabled) {
                // Seed from existing entities on first tick after join
                if (needsSeed) {
                    tracker.seedFromExistingEntities(client.world);
                    needsSeed = false;
                }
                tracker.tick(client);
            }
        });

        HudRenderCallback.EVENT.register(hud::render);

        ClientCommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess) -> EidMonCommand.register(dispatcher, registryAccess, tracker)
        );
    }
}
