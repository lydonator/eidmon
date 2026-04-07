package com.eidmon.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record SetCounterPayload(int value) implements CustomPayload {

    public static final CustomPayload.Id<SetCounterPayload> ID =
            new CustomPayload.Id<>(Identifier.of("eidmon", "set_counter"));

    public static final PacketCodec<RegistryByteBuf, SetCounterPayload> CODEC =
            CustomPayload.codecOf(SetCounterPayload::write, SetCounterPayload::new);

    public SetCounterPayload(RegistryByteBuf buf) {
        this(buf.readInt());
    }

    private void write(RegistryByteBuf buf) {
        buf.writeInt(this.value);
    }

    @Override
    public CustomPayload.Id<SetCounterPayload> getId() {
        return ID;
    }
}
