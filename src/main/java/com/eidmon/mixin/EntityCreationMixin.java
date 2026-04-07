package com.eidmon.mixin;

import com.eidmon.EidMonServer;
import com.eidmon.EntityIdTracker;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.registry.Registries;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityCreationMixin {

    @Inject(method = "<init>", at = @At("TAIL"))
    private void onEntityCreated(EntityType<?> type, World world, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        int entityId = self.getId();

        // Always track highest ID from any side (needed for fallback estimation)
        EntityIdTracker.onEntityIdObserved(entityId);

        // Server-side only: debug output
        if (!world.isClient()) {
            if (EidMonServer.isDebugActiveForAnyPlayer()) {
                String typeName = Registries.ENTITY_TYPE.getId(type).toString();
                int highestId = EntityAccessor.getCurrentId().get();
                EidMonServer.queueDebugMessage(String.format("[EIDMON] Created %s | ID: %d | Highest: %d",
                        typeName, entityId, highestId));
            }
        }
    }
}
