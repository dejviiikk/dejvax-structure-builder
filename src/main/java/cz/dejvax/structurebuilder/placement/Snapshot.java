package cz.dejvax.structurebuilder.placement;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import java.util.Objects;

public record Snapshot(BlockState state, CompoundTag nbt) {
    public Snapshot { nbt = nbt == null ? null : nbt.copy(); }
    public static Snapshot capture(ServerLevel level, BlockPos pos) {
        BlockEntity entity = level.getBlockEntity(pos);
        return new Snapshot(level.getBlockState(pos), entity == null ? null : entity.saveWithFullMetadata(level.registryAccess()));
    }
    public boolean matches(ServerLevel level, BlockPos pos) { return equals(capture(level, pos)); }
    @Override public boolean equals(Object obj) { return obj instanceof Snapshot other && state.equals(other.state) && Objects.equals(nbt, other.nbt); }
    @Override public int hashCode() { return Objects.hash(state, nbt); }
    public Snapshot at(BlockPos pos) {
        if (nbt == null) return this;
        CompoundTag copy = nbt.copy(); copy.putInt("x", pos.getX()); copy.putInt("y", pos.getY()); copy.putInt("z", pos.getZ());
        return new Snapshot(state, copy);
    }
    public void apply(ServerLevel level, BlockPos pos) {
        BlockEntity restored = nbt == null ? null : BlockEntity.loadStatic(pos, state, at(pos).nbt, level.registryAccess());
        if (nbt != null && (restored == null || !restored.isValidBlockState(state))) {
            throw new IllegalStateException("Invalid block entity at " + pos.toShortString());
        }
        // Avoid neighbor cascades and item drops while restoring the exact saved layout.
        // 26.3 has explicit flags for block-entity side effects and onPlace callbacks.
        if (level.getBlockState(pos).equals(state)) level.removeBlockEntity(pos);
        if (!level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS) && !level.getBlockState(pos).equals(state)) {
            throw new IllegalStateException("World rejected block at " + pos.toShortString());
        }
        if (restored != null) {
            level.setBlockEntity(restored); restored.setChanged();
        }
        level.sendBlockUpdated(pos, state, state, 2);
    }
    public CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag(); tag.put("state", NbtUtils.writeBlockState(state));
        if (nbt != null) tag.put("nbt", nbt.copy()); return tag;
    }
    public static Snapshot fromNbt(CompoundTag tag) {
        return new Snapshot(NbtUtils.readBlockState(BuiltInRegistries.BLOCK, tag.getCompound("state").orElseThrow()), tag.getCompound("nbt").orElse(null));
    }
}
