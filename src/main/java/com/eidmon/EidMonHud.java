package com.eidmon;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

import java.text.NumberFormat;

public class EidMonHud {

    private final EntityIdTracker tracker;
    private static final NumberFormat NUMBER_FORMAT = NumberFormat.getInstance();

    public EidMonHud(EntityIdTracker tracker) {
        this.tracker = tracker;
    }

    public void render(DrawContext context, RenderTickCounter tickCounter) {
        if (!EidMonConfig.INSTANCE.enabled || !EidMonConfig.INSTANCE.hudEnabled) return;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.getDebugHud().shouldShowDebugHud()) return;

        TextRenderer textRenderer = client.textRenderer;
        int x = 4;
        int y = 4;
        int lineHeight = textRenderer.fontHeight + 2;

        long remaining = tracker.getRemaining();
        int alertDistance = EidMonConfig.INSTANCE.alertDistance;
        int warningDistance = EidMonConfig.INSTANCE.warningDistance;

        // Determine color based on proximity
        int color;
        if (tracker.isTriggered()) {
            color = 0xFF55FF55; // green
        } else if (remaining <= warningDistance) {
            color = 0xFFFF5555; // red
        } else if (remaining <= alertDistance) {
            // Pulsing yellow
            float pulse = (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 200.0));
            int alpha = (int) (180 + 75 * pulse);
            color = (alpha << 24) | 0xFFFF55;
        } else {
            color = 0xFFFFFFFF; // white
        }

        // Header with mode and armed status
        MinecraftClient mc = MinecraftClient.getInstance();
        String mode = mc.isInSingleplayer() ? " [SINGLEPLAYER]" : " [SERVER]";
        int sourceColor = 0xFFAAAAAA;
        String armed = tracker.isArmed() ? " [ARMED]" : " [DISARMED]";
        int armedColor = tracker.isArmed() ? 0xFF55FF55 : 0xFFAAAAAA;
        context.drawTextWithShadow(textRenderer, "[EIDMON]", x, y, color);
        int modeX = x + textRenderer.getWidth("[EIDMON]");
        context.drawTextWithShadow(textRenderer, mode, modeX, y, sourceColor);
        context.drawTextWithShadow(textRenderer, armed, modeX + textRenderer.getWidth(mode), y, armedColor);
        y += lineHeight;

        // Counter value
        context.drawTextWithShadow(textRenderer,
                "Counter: " + NUMBER_FORMAT.format(tracker.getEntityCount()),
                x, y, color);
        y += lineHeight;

        // Remaining
        context.drawTextWithShadow(textRenderer,
                "Remaining: " + NUMBER_FORMAT.format(remaining),
                x, y, color);
        y += lineHeight;

        // Rate
        double rate = tracker.getRateEstimator().perSecond();
        context.drawTextWithShadow(textRenderer,
                "Rate: " + NUMBER_FORMAT.format((long) rate) + "/s",
                x, y, color);
        y += lineHeight;

        // ETA
        context.drawTextWithShadow(textRenderer,
                "ETA: " + tracker.formatEta(),
                x, y, color);
        y += lineHeight;

        // Triggered notification
        if (tracker.isTriggered()) {
            y += lineHeight;
            context.drawTextWithShadow(textRenderer,
                    "ACTION FIRED - Lever clicked!",
                    x, y, 0xFF55FF55);
        }

        // Safety warning (center screen)
        if (remaining <= warningDistance && !tracker.isTriggered()) {
            String warning = "WARNING: Random entity spawns may cause uncontrolled crash!";
            int warningWidth = textRenderer.getWidth(warning);
            int screenWidth = context.getScaledWindowWidth();
            int screenHeight = context.getScaledWindowHeight();
            int wx = (screenWidth - warningWidth) / 2;
            int wy = screenHeight / 4;

            // Background box
            context.fill(wx - 4, wy - 4, wx + warningWidth + 4, wy + textRenderer.fontHeight + 4, 0xAA000000);
            // Pulsing red text
            float pulse = (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 150.0));
            int warningAlpha = (int) (180 + 75 * pulse);
            context.drawTextWithShadow(textRenderer, warning, wx, wy, (warningAlpha << 24) | 0xFF5555);
        }
    }
}
