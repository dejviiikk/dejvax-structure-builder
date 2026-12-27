package cz.dejvax.structurebuilder.placement;

import cz.dejvax.structurebuilder.data.Protections;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

public record Change(BlockPos pos, Snapshot before, Snapshot after) {
    public Change reversed() { return new Change(pos, after, before); }
    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag(); Protections.putPos(tag, "pos", pos);
        tag.put("before", before.toNbt()); tag.put("after", after.toNbt()); return tag;
    }
    public static Change fromNbt(CompoundTag tag) {
        return new Change(Protections.readPos(tag, "pos"), Snapshot.fromNbt(tag.getCompoundOrEmpty("before")), Snapshot.fromNbt(tag.getCompoundOrEmpty("after")));
    }
}
