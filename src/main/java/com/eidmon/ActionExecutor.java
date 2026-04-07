package com.eidmon;

import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;

public class ActionExecutor {

    public static void executeUse(MinecraftClient client) {
        if (client.player == null || client.interactionManager == null) return;

        HitResult hitResult = client.crosshairTarget;
        if (hitResult == null || hitResult.getType() != HitResult.Type.BLOCK) {
            client.player.sendMessage(Text.translatable("eidmon.trigger.failed"), false);
            // Attempt to pause in singleplayer
            if (client.isInSingleplayer()) {
                client.openGameMenu(false);
            }
            return;
        }

        BlockHitResult blockHit = (BlockHitResult) hitResult;
        client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, blockHit);
        client.player.sendMessage(Text.translatable("eidmon.trigger.fired"), false);
        playTriggerSound(client);
    }

    public static void playAlertSound(MinecraftClient client) {
        if (client.player == null) return;
        client.player.playSound(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), 1.0f, 1.5f);
    }

    public static void playTriggerSound(MinecraftClient client) {
        if (client.player == null) return;
        client.player.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
    }
}
