package com.eidmon.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record ToggleDebugPayload(boolean enabled) implements CustomPayload {

    public static final CustomPayload.Id<ToggleDebugPayload> ID =
            new CustomPayload.Id<>(Identifier.of("eidmon", "toggle_debug"));

    public static final PacketCodec<RegistryByteBuf, ToggleDebugPayload> CODEC =
            CustomPayload.codecOf(ToggleDebugPayload::write, ToggleDebugPayload::new);

    public ToggleDebugPayload(RegistryByteBuf buf) {
        this(buf.readBoolean());
    }

    private void write(RegistryByteBuf buf) {
        buf.writeBoolean(this.enabled);
    }

    @Override
    public CustomPayload.Id<ToggleDebugPayload> getId() {
        return ID;
    }
}
