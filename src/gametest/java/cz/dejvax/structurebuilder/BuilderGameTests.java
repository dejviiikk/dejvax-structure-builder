package cz.dejvax.structurebuilder;

import cz.dejvax.structurebuilder.core.Geometry;
import cz.dejvax.structurebuilder.data.*;
import cz.dejvax.structurebuilder.placement.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import java.util.*;

public final class BuilderGameTests {
    private static String id() { return "test_" + UUID.randomUUID().toString().substring(0, 8); }
    private static StructureData structure(String id, int count) {
        List<StructureData.Entry> blocks = new ArrayList<>();
        for (int i = 0; i < count; i++) blocks.add(new StructureData.Entry(new Geometry.Point(i, 0, 0), Blocks.STONE_BRICKS.defaultBlockState(), null));
        return new StructureData(id, "tests", new Geometry.Size(count, 1, 1), blocks);
    }
    private static ServerPlayer player(GameTestHelper helper, BlockPos pos) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        // GameTestServer's default operator permissions are level 0; request level 2 explicitly.
        helper.getLevel().getServer().getPlayerList().op(player.nameAndId(), Optional.of(net.minecraft.server.permissions.LevelBasedPermissionSet.GAMEMASTER), Optional.empty());
        player.setPos(pos.getX(), pos.getY(), pos.getZ());
        helper.assertTrue(player.isCreative(), "Test player must be creative");
        helper.assertTrue(player.createCommandSourceStack().permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER), "Test player must have builder permission");
        helper.assertTrue(helper.getLevel().getServer().getPlayerList().getPlayer(player.getUUID()) != null, "Test player must be in the player list");
        return player;
    }
    private static void rejected(GameTestHelper helper, Throwing action) throws Exception {
        boolean rejected = false;
        try { action.run(); } catch (IllegalArgumentException e) { rejected = true; }
        helper.assertTrue(rejected, "Unsafe operation should have been rejected");
    }
    @FunctionalInterface interface Throwing { void run() throws Exception; }

    @GameTest public void snapshotRestoresChestInventoryWithoutDrops(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        helper.getLevel().setBlockAndUpdate(pos, Blocks.CHEST.defaultBlockState());
        ChestBlockEntity chest = (ChestBlockEntity) helper.getLevel().getBlockEntity(pos);
        chest.setItem(0, new ItemStack(Items.DIAMOND, 3));
        Snapshot original = Snapshot.capture(helper.getLevel(), pos);
        new Snapshot(Blocks.STONE.defaultBlockState(), null).apply(helper.getLevel(), pos);
        original.apply(helper.getLevel(), pos);
        helper.assertTrue(original.matches(helper.getLevel(), pos), "Chest NBT should round trip through a real world");
        helper.assertItemEntityNotPresent(Items.DIAMOND);
        helper.succeed();
    }
    @GameTest public void placementUndoRedoAndConfirmationToken(GameTestHelper helper) throws Exception {
        BuilderService service = new BuilderService(helper.getLevel().getServer()); String id = id(); service.catalog.save(structure(id, 2));
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2)); ServerPlayer player = player(helper, pos);
        service.preview(player, id);
        rejected(helper, () -> service.confirm(player, "invalid"));
        service.confirm(player, service.session(player).plan.token()); service.tick();
        helper.assertTrue(helper.getLevel().getBlockState(pos).is(Blocks.STONE_BRICKS), "Placement should set its first block");
        helper.assertTrue(helper.getLevel().getBlockState(pos.east()).is(Blocks.STONE_BRICKS), "Placement should set its second block");
        service.undo(player, false); service.tick();
        helper.assertTrue(helper.getLevel().getBlockState(pos).isAir(), "Undo should restore air");
        service.undo(player, true); service.tick();
        helper.assertTrue(helper.getLevel().getBlockState(pos).is(Blocks.STONE_BRICKS), "Redo should restore the structure");
        helper.getLevel().getServer().getPlayerList().remove(player); helper.succeed();
    }
    @GameTest public void changedWorldAndNewProtectionInvalidateConfirmation(GameTestHelper helper) throws Exception {
        BuilderService service = new BuilderService(helper.getLevel().getServer()); String id = id(); service.catalog.save(structure(id, 1));
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2)); ServerPlayer player = player(helper, pos);
        service.preview(player, id); String token = service.session(player).plan.token();
        helper.getLevel().setBlockAndUpdate(pos, Blocks.GLASS.defaultBlockState());
        rejected(helper, () -> service.confirm(player, token));
        helper.assertTrue(helper.getLevel().getBlockState(pos).is(Blocks.GLASS), "World conflict must not overwrite the new block");
        helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        service.protections.add(new Protections.Area(id, BuilderService.dimension(helper.getLevel()), pos, pos));
        rejected(helper, () -> service.confirm(player, token));
        helper.assertTrue(helper.getLevel().getBlockState(pos).isAir(), "Protection added after preview must be rechecked");
        service.protections.remove(id); helper.getLevel().getServer().getPlayerList().remove(player); helper.succeed();
    }
    @GameTest public void collisionAndValuableBlockAreBlocked(GameTestHelper helper) throws Exception {
        BuilderService service = new BuilderService(helper.getLevel().getServer()); String id = id(); service.catalog.save(structure(id, 1));
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2)); helper.getLevel().setBlockAndUpdate(pos, Blocks.DIAMOND_BLOCK.defaultBlockState());
        ServerPlayer player = player(helper, pos); service.preview(player, id);
        helper.assertTrue(service.session(player).plan.blockers() > 0, "Valuable target must block safe placement");
        rejected(helper, () -> service.confirm(player, service.session(player).plan.token()));
        helper.assertTrue(helper.getLevel().getBlockState(pos).is(Blocks.DIAMOND_BLOCK), "Diamond block must survive");
        helper.getLevel().getServer().getPlayerList().remove(player); helper.succeed();
    }
    @GameTest public void interruptedBatchRecoversUsingPersistedJournal(GameTestHelper helper) throws Exception {
        BuilderService service = new BuilderService(helper.getLevel().getServer()); String id = id(); service.catalog.save(structure(id, 2));
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2)); ServerPlayer player = player(helper, pos);
        service.preview(player, id); service.confirm(player, service.session(player).plan.token());
        // Simulate a crash after a prefix was written, then create a fresh service.
        new Snapshot(Blocks.STONE_BRICKS.defaultBlockState(), null).apply(helper.getLevel(), pos);
        service.shutdown();
        BuilderService restored = new BuilderService(helper.getLevel().getServer()); restored.recover(player); restored.tick();
        helper.assertTrue(helper.getLevel().getBlockState(pos).isAir(), "Recovery must restore applied blocks");
        helper.assertTrue(helper.getLevel().getBlockState(pos.east()).isAir(), "Recovery must leave unapplied blocks unchanged");
        helper.getLevel().getServer().getPlayerList().remove(player); helper.succeed();
    }
    @GameTest public void placementPreservesChestInventoryThroughUndoRedo(GameTestHelper helper) throws Exception {
        var level = helper.getLevel(); BlockPos source = helper.absolutePos(new BlockPos(1, 2, 1));
        level.setBlockAndUpdate(source, Blocks.CHEST.defaultBlockState());
        ((ChestBlockEntity) level.getBlockEntity(source)).setItem(0, new ItemStack(Items.DIAMOND, 3));
        Snapshot chest = Snapshot.capture(level, source);
        String id = id(); BuilderService service = new BuilderService(level.getServer());
        service.catalog.save(new StructureData(id, "tests", new Geometry.Size(1, 1, 1), List.of(new StructureData.Entry(new Geometry.Point(0, 0, 0), chest.state(), chest.nbt()))));
        BlockPos target = helper.absolutePos(new BlockPos(4, 2, 4)); ServerPlayer player = player(helper, target);
        service.preview(player, id); service.confirm(player, service.session(player).plan.token()); service.tick();
        helper.assertTrue(((ChestBlockEntity) level.getBlockEntity(target)).getItem(0).getCount() == 3, "Placed chest must keep its inventory");
        service.undo(player, false); service.tick(); helper.assertTrue(level.getBlockState(target).isAir(), "Undo must remove placed chest");
        helper.assertItemEntityNotPresent(Items.DIAMOND);
        service.undo(player, true); service.tick();
        helper.assertTrue(((ChestBlockEntity) level.getBlockEntity(target)).getItem(0).getCount() == 3, "Redo must restore inventory exactly once");
        level.getServer().getPlayerList().remove(player); helper.succeed();
    }
    @GameTest public void largePlacementSpansBatchesAndCanBeUndone(GameTestHelper helper) throws Exception {
        var level = helper.getLevel(); String id = id(); List<StructureData.Entry> blocks = new ArrayList<>();
        for (int x = 0; x < 8; x++) for (int y = 0; y < 8; y++) for (int z = 0; z < 8; z++) blocks.add(new StructureData.Entry(new Geometry.Point(x, y, z), Blocks.STONE_BRICKS.defaultBlockState(), null));
        BuilderService service = new BuilderService(level.getServer()); service.catalog.save(new StructureData(id, "tests", new Geometry.Size(8, 8, 8), blocks));
        BlockPos min = helper.absolutePos(BlockPos.ZERO); ServerPlayer player = player(helper, min);
        service.preview(player, id); service.confirm(player, service.session(player).plan.token()); service.tick();
        int changed = 0;
        for (BlockPos pos : BlockPos.betweenClosed(min, min.offset(7, 7, 7))) if (level.getBlockState(pos).is(Blocks.STONE_BRICKS)) changed++;
        helper.assertTrue(changed > 0 && changed <= 256, "First batch must change between 1 and 256 blocks");
        for (int i = 0; i < 50; i++) service.tick();
        for (BlockPos pos : BlockPos.betweenClosed(min, min.offset(7, 7, 7))) helper.assertTrue(level.getBlockState(pos).is(Blocks.STONE_BRICKS), "All blocks must eventually be placed");
        service.undo(player, false); for (int i = 0; i < 50; i++) service.tick();
        for (BlockPos pos : BlockPos.betweenClosed(min, min.offset(7, 7, 7))) helper.assertTrue(level.getBlockState(pos).isAir(), "Batched undo must restore every block");
        level.getServer().getPlayerList().remove(player); helper.succeed();
    }
}
