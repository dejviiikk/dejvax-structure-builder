package cz.dejvax.structurebuilder;

import cz.dejvax.structurebuilder.generator.*;
import cz.dejvax.structurebuilder.placement.*;
import cz.dejvax.structurebuilder.data.*;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.*;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import java.util.*;

public final class GeneratorGameTests {
    private ServerPlayer player(GameTestHelper h,BlockPos origin){
        var p=h.makeMockServerPlayerInLevel();h.getLevel().getServer().getPlayerList().op(p.nameAndId(),Optional.of(LevelBasedPermissionSet.GAMEMASTER),Optional.empty());
        p.setPos(origin.getX(),origin.getY(),origin.getZ());return p;
    }
    private void rejected(GameTestHelper h,Throwing action)throws Exception{
        boolean failed=false;try{action.run();}catch(IllegalArgumentException e){failed=true;}h.assertTrue(failed,"Unsafe generation operation must be rejected");
    }
    @FunctionalInterface interface Throwing{void run()throws Exception;}
    private static final String PARAMS="house 9 11 2 gable 2 light front none bands modern 18";
    @GameTest(structure="dejvax-structure-builder-test:generator",maxTicks=100)
    public void generatedBuildingCanBePlacedSavedUndoneAndRedone(GameTestHelper h)throws Exception{
        var service=new BuilderService(h.getLevel().getServer());var origin=h.absolutePos(new BlockPos(2,2,2));var p=player(h,origin);
        service.generate(p,PARAMS);var session=service.session(p);
        h.assertTrue(session.variants.size()==3,"Must generate three variants");h.assertTrue(session.plan.blockers()==0,"Empty test area must fit");
        String id="generated_test_"+UUID.randomUUID().toString().substring(0,8);service.keepGenerated(p,id,"tests");
        var stored=new StructureCatalog(h.getLevel().getServer()).load(id);
        h.assertTrue(stored.properties().getCompoundOrEmpty("generator").getStringOr("seed","").equals("18"),"Generator parameters must survive disk reload");
        String stale=session.plan.token();
        h.runAfterDelay(3,()->{
            try{
                service.chooseVariant(p,2);rejected(h,()->service.confirm(p,stale));
                service.confirm(p,session.plan.token());for(int i=0;i<100;i++)service.tick();
                var building=session.variants.get(1);var door=origin.offset(StructureData.pos(building.entrance()));
                h.assertTrue(h.getLevel().getBlockState(door).getBlock() instanceof DoorBlock,"Actual entrance must be placed");
                for(var entry:building.structure().blocks())h.assertTrue(h.getLevel().getBlockState(origin.offset(StructureData.pos(entry.pos()))).equals(entry.state()),"Placed voxels must match selected variant");
                service.undo(p,false);for(int i=0;i<100;i++)service.tick();h.assertTrue(h.getLevel().getBlockState(origin).isAir(),"Undo must restore original air");
                service.undo(p,true);for(int i=0;i<100;i++)service.tick();h.assertTrue(h.getLevel().getBlockState(door).getBlock() instanceof DoorBlock,"Redo restores door");
                h.getLevel().getServer().getPlayerList().remove(p);h.succeed();
            }catch(Exception e){throw new RuntimeException(e);}
        });
    }
    @GameTest(structure="dejvax-structure-builder-test:generator")
    public void interiorObstacleAndSelectedAreaBlockGenerationPlacement(GameTestHelper h)throws Exception{
        var service=new BuilderService(h.getLevel().getServer());var origin=h.absolutePos(new BlockPos(2,2,2));var p=player(h,origin);
        // A non-shell obstruction must be considered, even in safe mode where catalog air is normally ignored.
        h.getLevel().setBlockAndUpdate(origin.offset(4,2,5),Blocks.STONE.defaultBlockState());
        service.generate(p,PARAMS);h.assertTrue(service.session(p).plan.blockers()>0,"Interior obstacle must block generated building");
        rejected(h,()->service.confirm(p,service.session(p).plan.token()));
        h.runAfterDelay(3,()->{
            try{
                var s=service.session(p);s.limit=new BuilderService.Selection(BuilderService.dimension(h.getLevel()),origin,origin.offset(7,20,7));
                service.chooseVariant(p,3);h.assertTrue(s.plan.blockers()>0,"Selected area smaller than rotated footprint must block placement");
                rejected(h,()->service.confirm(p,s.plan.token()));h.getLevel().getServer().getPlayerList().remove(p);h.succeed();
            }catch(Exception e){throw new RuntimeException(e);}
        });
    }
    @GameTest(structure="dejvax-structure-builder-test:generator")
    public void lateEntranceObstacleInvalidatesConfirmation(GameTestHelper h)throws Exception{
        var service=new BuilderService(h.getLevel().getServer());var origin=h.absolutePos(new BlockPos(2,2,2));var p=player(h,origin);
        service.generate(p,PARAMS);String token=service.session(p).plan.token();
        var entrance=service.session(p).variants.getFirst().entrance();
        var outside=origin.offset(entrance.x(),entrance.y(),entrance.z()-1);
        h.getLevel().setBlockAndUpdate(outside,Blocks.STONE.defaultBlockState());
        rejected(h,()->service.confirm(p,token));h.assertTrue(h.getLevel().getBlockState(origin).isAir(),"Failed confirmation must not start writing foundation");
        h.getLevel().getServer().getPlayerList().remove(p);h.succeed();
    }
    @GameTest(structure="dejvax-structure-builder-test:generator")
    public void obstacleDuringBatchStopsCompletionAndLeavesRecoverableChanges(GameTestHelper h)throws Exception{
        var service=new BuilderService(h.getLevel().getServer());var origin=h.absolutePos(new BlockPos(2,2,2));var p=player(h,origin);
        service.generate(p,PARAMS);service.confirm(p,service.session(p).plan.token());service.tick();
        var obstruction=origin.offset(4,2,5);h.getLevel().setBlockAndUpdate(obstruction,Blocks.STONE.defaultBlockState());
        for(int i=0;i<100;i++)service.tick();
        service.recover(p);for(int i=0;i<100;i++)service.tick();
        h.assertTrue(h.getLevel().getBlockState(origin).isAir(),"Recovery after clearance conflict must remove applied foundation");
        h.assertTrue(h.getLevel().getBlockState(obstruction).is(Blocks.STONE),"Recovery must preserve the third-party obstruction");
        h.getLevel().getServer().getPlayerList().remove(p);h.succeed();
    }
}
