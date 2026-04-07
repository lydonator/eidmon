package com.eidmon.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record CounterSyncPayload(int currentId) implements CustomPayload {

    public static final CustomPayload.Id<CounterSyncPayload> ID =
            new CustomPayload.Id<>(Identifier.of("eidmon", "counter_sync"));

    public static final PacketCodec<RegistryByteBuf, CounterSyncPayload> CODEC =
            CustomPayload.codecOf(CounterSyncPayload::write, CounterSyncPayload::new);

    public CounterSyncPayload(RegistryByteBuf buf) {
        this(buf.readInt());
    }

    private void write(RegistryByteBuf buf) {
        buf.writeInt(this.currentId);
    }

    @Override
    public CustomPayload.Id<CounterSyncPayload> getId() {
        return ID;
    }
}
