package cz.dejvax.structurebuilder.net;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record ViewPayload(CompoundTag data) implements CustomPacketPayload {
    public static final Type<ViewPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath("dejvax_structure_builder", "view"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ViewPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> buffer.writeNbt(payload.data), buffer -> new ViewPayload(buffer.readNbt()));
    @Override public Type<ViewPayload> type() { return TYPE; }
}
