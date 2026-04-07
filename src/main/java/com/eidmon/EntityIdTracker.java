package com.eidmon;

import com.eidmon.mixin.EntityAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

public class EntityIdTracker {

    private final RateEstimator rateEstimator = new RateEstimator();

    // Server-side entity creation count, incremented by EntityCreationMixin
    private static final AtomicInteger serverEntityCount = new AtomicInteger(0);
    // Highest entity ID observed from ANY source (client or server)
    private static final AtomicInteger highestEntityId = new AtomicInteger(0);
    private static volatile boolean debugMode = false;

    // Server-synced counter value (received via S2C packet)
    private static volatile int syncedCounterValue = 0;
    private static volatile boolean serverSynced = false;

    // Queue of debug messages from server thread to client thread
    private static final ConcurrentLinkedQueue<String> debugQueue = new ConcurrentLinkedQueue<>();

    private int previousCount;
    private int currentCount;
    private long remaining;
    private boolean armed = false;
    private boolean triggered = false;
    private int triggeredTimer = 0;
    private boolean alertPlayed = false;

    /**
     * Called from EntityCreationMixin for ANY entity creation (client or server side).
     * Updates the highest observed entity ID.
     */
    public static void onEntityIdObserved(int entityId) {
        int current;
        do {
            current = highestEntityId.get();
            if (entityId <= current) break;
        } while (!highestEntityId.compareAndSet(current, entityId));
    }

    /**
     * Called from EntityCreationMixin for server-side entity creation only.
     * Increments creation counter and emits debug messages.
     */
    public static void onServerEntityCreated(EntityType<?> type, int entityId) {
        serverEntityCount.incrementAndGet();

        if (debugMode) {
            String typeName = Registries.ENTITY_TYPE.getId(type).toString();
            debugQueue.add(String.format("[EIDMON] Created %s | ID: %d | Highest: %d",
                    typeName, entityId, highestEntityId.get()));
        }
    }

    /**
     * Called when client receives a counter sync packet from the server.
     */
    public static void onServerCounterSync(int currentId) {
        syncedCounterValue = currentId;
        serverSynced = true;
    }

    public void tick(MinecraftClient client) {
        // Drain debug messages to chat
        if (debugMode && client.player != null) {
            String msg;
            while ((msg = debugQueue.poll()) != null) {
                client.player.sendMessage(Text.literal(msg).formatted(Formatting.GRAY), false);
            }
        } else {
            debugQueue.clear();
        }

        previousCount = currentCount;

        if (serverSynced) {
            // Server has the mod — use the real CURRENT_ID value
            currentCount = syncedCounterValue;
        } else {
            // Server doesn't have the mod — best estimate from observed entity IDs
            currentCount = highestEntityId.get();
        }

        int delta = currentCount - previousCount;
        if (delta >= 0) {
            rateEstimator.record(delta);
        }

        remaining = 4_294_967_296L - Integer.toUnsignedLong(currentCount);

        if (triggered && triggeredTimer > 0) {
            triggeredTimer--;
            if (triggeredTimer == 0) {
                triggered = false;
            }
        }

        // Check if we should play alert sound (entering alert range)
        if (remaining <= EidMonConfig.INSTANCE.alertDistance && !alertPlayed) {
            alertPlayed = true;
            ActionExecutor.playAlertSound(client);
        }
        if (remaining > EidMonConfig.INSTANCE.alertDistance) {
            alertPlayed = false;
        }

        // Check if counter has reached threshold
        if (armed && hasReachedThreshold()) {
            armed = false;
            triggered = true;
            triggeredTimer = 100; // 5 seconds
            ActionExecutor.executeUse(client);
        }
    }

    private boolean hasReachedThreshold() {
        int threshold = EidMonConfig.INSTANCE.threshold;
        if (previousCount != currentCount) {
            long prevUnsigned = Integer.toUnsignedLong(previousCount);
            long currUnsigned = Integer.toUnsignedLong(currentCount);
            long threshUnsigned = Integer.toUnsignedLong(threshold);

            if (prevUnsigned < threshUnsigned && currUnsigned >= threshUnsigned) {
                return true;
            }
            // Handle wrap
            if (prevUnsigned > currUnsigned) {
                if (threshUnsigned >= prevUnsigned || threshUnsigned <= currUnsigned) {
                    return true;
                }
            }
        }
        return false;
    }

    public static long computeRemaining(int current, int threshold) {
        long currentUnsigned = Integer.toUnsignedLong(current);
        long thresholdUnsigned = Integer.toUnsignedLong(threshold);
        if (thresholdUnsigned > currentUnsigned) {
            return thresholdUnsigned - currentUnsigned;
        } else if (thresholdUnsigned == currentUnsigned) {
            return 0;
        } else {
            return (4_294_967_296L - currentUnsigned) + thresholdUnsigned;
        }
    }

    /**
     * Scan all currently loaded entities to seed the highest observed ID.
     * Called on world join to pick up entities that already exist.
     */
    public void seedFromExistingEntities(ClientWorld world) {
        for (Entity entity : world.getEntities()) {
            onEntityIdObserved(entity.getId());
        }
    }

    /**
     * Reset tracking state. Called on world disconnect.
     */
    public void reset() {
        previousCount = 0;
        currentCount = 0;
        remaining = 0;
        armed = false;
        triggered = false;
        triggeredTimer = 0;
        alertPlayed = false;
        serverEntityCount.set(0);
        highestEntityId.set(0);
        syncedCounterValue = 0;
        serverSynced = false;
        debugQueue.clear();
        rateEstimator.reset();
    }

    public long getEntityCount() {
        return Integer.toUnsignedLong(currentCount);
    }

    public long getRemaining() {
        return remaining;
    }

    public RateEstimator getRateEstimator() {
        return rateEstimator;
    }

    public boolean isArmed() {
        return armed;
    }

    public void setArmed(boolean armed) {
        this.armed = armed;
        if (armed) {
            triggered = false;
            triggeredTimer = 0;
        }
    }

    public boolean isTriggered() {
        return triggered;
    }

    public static boolean isDebugMode() {
        return debugMode;
    }

    public static void setDebugMode(boolean enabled) {
        debugMode = enabled;
        if (!enabled) {
            debugQueue.clear();
        }
    }

    public static int getHighestEntityId() {
        return highestEntityId.get();
    }

    public static boolean isServerSynced() {
        return serverSynced;
    }

    public String formatEta() {
        double rate = rateEstimator.perSecond();
        if (rate <= 0) return "N/A";
        long seconds = (long) (remaining / rate);
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;
        if (hours > 0) {
            return String.format("%dh %dm %ds", hours, minutes, secs);
        } else if (minutes > 0) {
            return String.format("%dm %ds", minutes, secs);
        } else {
            return String.format("%ds", secs);
        }
    }
}
