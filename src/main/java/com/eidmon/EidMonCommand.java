package com.eidmon;

import com.eidmon.mixin.EntityAccessor;
import com.eidmon.network.SetCounterPayload;
import com.eidmon.network.ToggleDebugPayload;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.entity.Entity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class EidMonCommand {

    private static final NumberFormat NUMBER_FORMAT = NumberFormat.getInstance();

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher,
                                CommandRegistryAccess registryAccess,
                                EntityIdTracker tracker) {
        dispatcher.register(ClientCommandManager.literal("eidmon")
                .then(ClientCommandManager.literal("status")
                        .executes(ctx -> {
                            showStatus(ctx.getSource(), tracker);
                            return 1;
                        })
                )
                .then(ClientCommandManager.literal("enable")
                        .executes(ctx -> {
                            tracker.setArmed(true);
                            ctx.getSource().sendFeedback(Text.translatable("eidmon.trigger.armed")
                                    .formatted(Formatting.GREEN));
                            return 1;
                        })
                )
                .then(ClientCommandManager.literal("disable")
                        .executes(ctx -> {
                            tracker.setArmed(false);
                            ctx.getSource().sendFeedback(Text.translatable("eidmon.trigger.disarmed")
                                    .formatted(Formatting.YELLOW));
                            return 1;
                        })
                )
                .then(ClientCommandManager.literal("hud")
                        .executes(ctx -> {
                            EidMonConfig.INSTANCE.hudEnabled = !EidMonConfig.INSTANCE.hudEnabled;
                            ctx.getSource().sendFeedback(Text.translatable(
                                    EidMonConfig.INSTANCE.hudEnabled ? "eidmon.hud.on" : "eidmon.hud.off"));
                            EidMonConfig.INSTANCE.save();
                            return 1;
                        })
                        .then(ClientCommandManager.literal("on")
                                .executes(ctx -> {
                                    EidMonConfig.INSTANCE.hudEnabled = true;
                                    ctx.getSource().sendFeedback(Text.translatable("eidmon.hud.on"));
                                    EidMonConfig.INSTANCE.save();
                                    return 1;
                                })
                        )
                        .then(ClientCommandManager.literal("off")
                                .executes(ctx -> {
                                    EidMonConfig.INSTANCE.hudEnabled = false;
                                    ctx.getSource().sendFeedback(Text.translatable("eidmon.hud.off"));
                                    EidMonConfig.INSTANCE.save();
                                    return 1;
                                })
                        )
                )
                .then(ClientCommandManager.literal("threshold")
                        .then(ClientCommandManager.argument("value", IntegerArgumentType.integer())
                                .executes(ctx -> {
                                    int value = IntegerArgumentType.getInteger(ctx, "value");
                                    EidMonConfig.INSTANCE.threshold = value;
                                    EidMonConfig.INSTANCE.save();
                                    ctx.getSource().sendFeedback(Text.translatable("eidmon.threshold.set", value)
                                            .formatted(Formatting.AQUA));
                                    return 1;
                                })
                        )
                )
                .then(ClientCommandManager.literal("debug")
                        .executes(ctx -> {
                            if (!EntityIdTracker.isServerSynced()) {
                                ctx.getSource().sendFeedback(Text.literal("Debug requires eidmon on the server")
                                        .formatted(Formatting.RED));
                                ctx.getSource().sendFeedback(Text.literal("Highest observed entity ID: " +
                                        EntityIdTracker.getHighestEntityId()).formatted(Formatting.AQUA));
                                return 1;
                            }
                            // Toggle debug on the server via packet
                            boolean enabled = !EntityIdTracker.isDebugMode();
                            EntityIdTracker.setDebugMode(enabled);
                            ClientPlayNetworking.send(new ToggleDebugPayload(enabled));
                            return 1;
                        })
                )
                .then(ClientCommandManager.literal("setcounter")
                        .then(ClientCommandManager.argument("value", IntegerArgumentType.integer())
                                .executes(ctx -> {
                                    int value = IntegerArgumentType.getInteger(ctx, "value");
                                    setCurrentId(ctx.getSource(), value);
                                    return 1;
                                })
                        )
                )
                .then(ClientCommandManager.literal("collide")
                        .executes(ctx -> {
                            setupCollision(ctx.getSource());
                            return 1;
                        })
                )
                .then(ClientCommandManager.literal("entities")
                        .then(ClientCommandManager.literal("list")
                                .executes(ctx -> {
                                    listEntities(ctx.getSource(), null);
                                    return 1;
                                })
                                .then(ClientCommandManager.argument("type", StringArgumentType.string())
                                        .executes(ctx -> {
                                            String type = StringArgumentType.getString(ctx, "type");
                                            listEntities(ctx.getSource(), type);
                                            return 1;
                                        })
                                )
                        )
                )
        );
    }

    private static void showStatus(FabricClientCommandSource source, EntityIdTracker tracker) {
        String mode = EntityIdTracker.isServerSynced() ? "Synced (exact)" : "Estimated (no server mod)";
        source.sendFeedback(Text.literal("=== Entity ID Monitor ===").formatted(Formatting.GOLD));
        source.sendFeedback(Text.literal("Mode: " + mode)
                .formatted(Formatting.GRAY));
        source.sendFeedback(Text.literal("Counter: " + NUMBER_FORMAT.format(tracker.getEntityCount()))
                .formatted(Formatting.WHITE));
        source.sendFeedback(Text.literal("Remaining: " + NUMBER_FORMAT.format(tracker.getRemaining()))
                .formatted(Formatting.WHITE));
        source.sendFeedback(Text.literal("Rate: " + NUMBER_FORMAT.format((long) tracker.getRateEstimator().perSecond()) + "/s")
                .formatted(Formatting.WHITE));
        source.sendFeedback(Text.literal("ETA: " + tracker.formatEta())
                .formatted(Formatting.WHITE));
        source.sendFeedback(Text.literal("Armed: " + (tracker.isArmed() ? "YES" : "NO"))
                .formatted(tracker.isArmed() ? Formatting.GREEN : Formatting.RED));
        source.sendFeedback(Text.literal("Threshold: " + NUMBER_FORMAT.format(EidMonConfig.INSTANCE.threshold))
                .formatted(Formatting.AQUA));
    }

    /**
     * Set CURRENT_ID via the appropriate method (direct or network).
     */
    private static boolean setCounterValue(MinecraftClient client, int value) {
        if (EntityIdTracker.isServerSynced()) {
            // Server has the mod — send packet
            ClientPlayNetworking.send(new SetCounterPayload(value));
            return true;
        } else if (client.isInSingleplayer()) {
            // Singleplayer without sync packets (shouldn't happen, but fallback)
            EntityAccessor.getCurrentId().set(value);
            return true;
        } else {
            // Dedicated server without mod — can't set
            return false;
        }
    }

    public static void runCollide(MinecraftClient client) {
        if (client.player == null) return;

        if (!EntityIdTracker.isServerSynced() && !client.isInSingleplayer()) {
            client.player.sendMessage(Text.literal("Collide requires eidmon installed on the server")
                    .formatted(Formatting.RED), false);
            return;
        }

        if (client.crosshairTarget == null || client.crosshairTarget.getType() != net.minecraft.util.hit.HitResult.Type.ENTITY) {
            client.player.sendMessage(Text.literal("No entity in crosshair").formatted(Formatting.RED), false);
            return;
        }

        Entity target = ((net.minecraft.util.hit.EntityHitResult) client.crosshairTarget).getEntity();
        int targetId = target.getId();
        String typeName = net.minecraft.registry.Registries.ENTITY_TYPE.getId(target.getType()).toString();

        // Server constructor fires first via incrementAndGet(), so set to targetId - 1.
        int setValue = targetId - 1;
        setCounterValue(client, setValue);

        client.player.sendMessage(Text.literal("Collision armed for " + typeName + " (ID: " + targetId + ")")
                .formatted(Formatting.GREEN), false);
        client.player.sendMessage(Text.literal("CURRENT_ID set to " + setValue + " — next entity creation will collide")
                .formatted(Formatting.YELLOW), false);
    }

    private static void setupCollision(FabricClientCommandSource source) {
        runCollide(MinecraftClient.getInstance());
    }

    private static void setCurrentId(FabricClientCommandSource source, int value) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!setCounterValue(client, value)) {
            source.sendFeedback(Text.literal("setcounter requires eidmon installed on the server")
                    .formatted(Formatting.RED));
            return;
        }
        source.sendFeedback(Text.literal("CURRENT_ID set to " + value)
                .formatted(Formatting.GREEN));
    }

    private static void listEntities(FabricClientCommandSource source, String typeFilter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) {
            source.sendFeedback(Text.literal("No world loaded").formatted(Formatting.RED));
            return;
        }

        List<Entity> entities = new ArrayList<>();
        for (Entity entity : client.world.getEntities()) {
            String entityType = entity.getType().getTranslationKey();
            String entityId = net.minecraft.registry.Registries.ENTITY_TYPE.getId(entity.getType()).toString();
            if (typeFilter == null || entityId.contains(typeFilter) || entityType.contains(typeFilter)) {
                entities.add(entity);
            }
        }

        entities.sort(Comparator.comparingInt(Entity::getId));

        source.sendFeedback(Text.literal("=== Loaded Entities (" + entities.size() + ") ===").formatted(Formatting.GOLD));

        int shown = 0;
        for (Entity entity : entities) {
            if (shown >= 50) {
                source.sendFeedback(Text.literal("... and " + (entities.size() - 50) + " more")
                        .formatted(Formatting.GRAY));
                break;
            }
            String entityId = net.minecraft.registry.Registries.ENTITY_TYPE.getId(entity.getType()).toString();
            String pos = String.format("(%.0f, %.0f, %.0f)",
                    entity.getX(), entity.getY(), entity.getZ());
            source.sendFeedback(Text.literal(String.format("[ID: %d] %s @ %s",
                    entity.getId(), entityId, pos)).formatted(Formatting.WHITE));
            shown++;
        }
    }
}
