package cz.dejvax.structurebuilder.data;

import cz.dejvax.structurebuilder.core.Geometry;
import cz.dejvax.structurebuilder.placement.*;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class StructureDataTest {
    @BeforeAll static void bootstrap() { SharedConstants.tryDetectVersion(); Bootstrap.bootStrap(); }
    @TempDir Path temp;
    private StructureData fixture() {
        CompoundTag chest = new CompoundTag(); chest.putString("id", "minecraft:chest"); chest.putString("CustomName", "Archive");
        return new StructureData("house", "village", new Geometry.Size(3, 2, 1), List.of(
                new StructureData.Entry(new Geometry.Point(0, 0, 0), Blocks.OAK_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST), null),
                new StructureData.Entry(new Geometry.Point(1, 0, 0), Blocks.CHEST.defaultBlockState(), chest),
                new StructureData.Entry(new Geometry.Point(2, 0, 0), Blocks.AIR.defaultBlockState(), null)));
    }
    @Test void compressedVanillaNbtRoundTripKeepsStatesPropertiesAndBlockEntities() throws Exception {
        StructureData original = fixture(); Path path = temp.resolve("house.nbt");
        StructureCatalog.atomicWrite(original.toNbt(), path);
        StructureData loaded = StructureData.fromNbt("house", "village", StructureCatalog.read(path));
        assertEquals(original, loaded);
        assertEquals(Direction.WEST, loaded.blocks().getFirst().state().getValue(BlockStateProperties.HORIZONTAL_FACING));
    }
    @Test void legacyPaletteNamesAndPropertiesAreAccepted() {
        CompoundTag tag = fixture().toNbt(); ListTag palette = tag.getListOrEmpty("palette");
        for (int i = 0; i < palette.size(); i++) {
            CompoundTag state = palette.getCompoundOrEmpty(i);
            state.putString("Name", state.getString("id").orElseThrow()); state.remove("id");
            if (state.contains("properties")) { state.put("Properties", state.getCompoundOrEmpty("properties")); state.remove("properties"); }
        }
        assertEquals(fixture(), StructureData.fromNbt("house", "village", tag));
    }
    @Test void materialListExcludesAirAndKeepsBlockTypes() {
        assertEquals(Map.of("minecraft:oak_stairs", 1, "minecraft:chest", 1), fixture().materials());
        assertTrue(fixture().metadata().getBooleanOr("blockEntities", false));
    }
    @Test void unknownBlocksAreRejectedInsteadOfBecomingAir() {
        CompoundTag tag = fixture().toNbt(); tag.getListOrEmpty("palette").getCompoundOrEmpty(0).putString("id", "missing:no_such_block");
        assertThrows(IllegalArgumentException.class, () -> StructureData.fromNbt("house", "village", tag));
    }
    @Test void invalidPropertiesCannotSilentlyRevertToDefaults() {
        CompoundTag tag = fixture().toNbt();
        tag.getListOrEmpty("palette").getCompoundOrEmpty(0).getCompoundOrEmpty("properties").putString("facing", "invalid");
        assertThrows(IllegalArgumentException.class, () -> StructureData.fromNbt("house", "village", tag));
    }
    @Test void badPaletteIndicesDuplicatePositionsAndOversizeDataAreRejected() {
        CompoundTag index = fixture().toNbt(); index.getListOrEmpty("blocks").getCompoundOrEmpty(0).putInt("state", 9000);
        assertThrows(IllegalArgumentException.class, () -> StructureData.fromNbt("house", "village", index));
        CompoundTag duplicate = fixture().toNbt(); ListTag blocks = duplicate.getListOrEmpty("blocks"); blocks.add(blocks.getCompoundOrEmpty(0).copy());
        assertThrows(IllegalArgumentException.class, () -> StructureData.fromNbt("house", "village", duplicate));
        CompoundTag size = fixture().toNbt(); size.put("size", StructureData.ints(128, 128, 128));
        assertThrows(IllegalArgumentException.class, () -> StructureData.fromNbt("house", "village", size));
    }
    @Test void entitiesAreExplicitlyRejected() {
        CompoundTag tag = fixture().toNbt(); ListTag entities = new ListTag(); entities.add(new CompoundTag()); tag.put("entities", entities);
        assertThrows(IllegalArgumentException.class, () -> StructureData.fromNbt("house", "village", tag));
    }
    @Test void allFourBlockStateRotationsRestoreOriginalFacing() {
        var original = fixture().blocks().getFirst().state(); var rotated = original;
        for (int i = 0; i < 4; i++) rotated = rotated.rotate(Rotation.CLOCKWISE_90);
        assertEquals(original, rotated);
    }
    @Test void snapshotCopiesNbtAndRebasesCoordinatesWithoutMutatingSource() {
        CompoundTag nbt = new CompoundTag(); nbt.putString("id", "minecraft:chest"); nbt.putInt("x", 100);
        Snapshot snapshot = new Snapshot(Blocks.CHEST.defaultBlockState(), nbt);
        nbt.putInt("x", 999);
        Snapshot relocated = snapshot.at(new BlockPos(12, 64, -8));
        assertEquals(100, snapshot.nbt().getIntOr("x", 0)); assertEquals(12, relocated.nbt().getIntOr("x", 0));
        assertEquals(-8, relocated.nbt().getIntOr("z", 0));
        assertEquals(relocated, Snapshot.fromNbt(relocated.toNbt()));
    }
    @Test void journalChangeIsReversibleAndRoundTripsExactly() {
        Change change = new Change(new BlockPos(-5, 64, 15), new Snapshot(Blocks.AIR.defaultBlockState(), null), new Snapshot(Blocks.STONE.defaultBlockState(), null));
        assertEquals(change, Change.fromNbt(change.toNbt())); assertEquals(change, change.reversed().reversed());
    }
    @Test void regionProtectionPersistsAndHonorsDimensionsAndInclusiveEdges() throws Exception {
        Path file = temp.resolve("protections.dat"); Protections store = new Protections(file);
        var area = new Protections.Area("town", "minecraft:overworld", new BlockPos(-5, 0, -5), new BlockPos(5, 10, 5)); store.add(area);
        Protections reloaded = new Protections(file);
        assertTrue(reloaded.contains("minecraft:overworld", new BlockPos(5, 10, 5)));
        assertFalse(reloaded.contains("minecraft:overworld", new BlockPos(6, 10, 5)));
        assertFalse(reloaded.contains("minecraft:the_nether", new BlockPos(0, 5, 0)));
        assertThrows(IllegalArgumentException.class, () -> reloaded.add(area));
        reloaded.remove("town"); assertFalse(new Protections(file).contains("minecraft:overworld", BlockPos.ZERO));
    }
}
