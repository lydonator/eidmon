package com.eidmon.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record DebugMessagePayload(String message) implements CustomPayload {

    public static final CustomPayload.Id<DebugMessagePayload> ID =
            new CustomPayload.Id<>(Identifier.of("eidmon", "debug_message"));

    public static final PacketCodec<RegistryByteBuf, DebugMessagePayload> CODEC =
            CustomPayload.codecOf(DebugMessagePayload::write, DebugMessagePayload::new);

    public DebugMessagePayload(RegistryByteBuf buf) {
        this(buf.readString());
    }

    private void write(RegistryByteBuf buf) {
        buf.writeString(this.message);
    }

    @Override
    public CustomPayload.Id<DebugMessagePayload> getId() {
        return ID;
    }
}
