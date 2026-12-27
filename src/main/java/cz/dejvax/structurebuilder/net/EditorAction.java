package cz.dejvax.structurebuilder.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Small requests only; clients never supply block lists or world edits. */
public record EditorAction(String action, String arguments) implements CustomPacketPayload {
    public static final Type<EditorAction> TYPE = new Type<>(Identifier.fromNamespaceAndPath("dejvax_structure_builder", "editor_action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, EditorAction> CODEC = CustomPacketPayload.codec(
        (p, b) -> { b.writeUtf(p.action, 32); b.writeUtf(p.arguments, 1024); },
        b -> new EditorAction(b.readUtf(32), b.readUtf(1024)));
    @Override public Type<EditorAction> type() { return TYPE; }
}
