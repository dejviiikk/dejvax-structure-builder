package cz.dejvax.structurebuilder.generator;

import cz.dejvax.structurebuilder.core.Geometry;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import java.util.*;

/** Checks the generated voxel model, including usable two-block-high circulation. */
public final class BuildingValidator {
    private BuildingValidator() {}
    public static void validate(BuildingGenerator.Building building) {
        var size=building.structure().size(); Map<Geometry.Point,BlockState> blocks=new HashMap<>();
        building.structure().blocks().forEach(e->blocks.put(e.pos(),e.state()));
        if(blocks.size()!=size.volume()) fail("Incomplete building volume.");
        java.util.function.Function<Geometry.Point,BlockState> at=p->blocks.getOrDefault(p,Blocks.AIR.defaultBlockState());
        for(int x=0;x<size.x();x++) for(int z=0;z<size.z();z++) if(at.apply(new Geometry.Point(x,0,z)).isAir()) fail("Missing foundation.");
        Geometry.Point door=building.entrance(); BlockState lower=at.apply(door),upper=at.apply(add(door,0,1,0));
        if(!(lower.getBlock() instanceof DoorBlock) || !upper.is(lower.getBlock())
                || lower.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF)!=DoubleBlockHalf.LOWER
                || upper.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF)!=DoubleBlockHalf.UPPER) fail("Broken entrance door.");
        var facing=lower.getValue(BlockStateProperties.HORIZONTAL_FACING);
        Geometry.Point outside=add(door,facing.getStepX(),0,facing.getStepZ());
        if(!walkable(outside,size,at)) fail("Entrance apron is obstructed or unsupported.");
        Set<Geometry.Point> reached=new HashSet<>(); ArrayDeque<Geometry.Point> queue=new ArrayDeque<>(); reached.add(outside);queue.add(outside);
        while(!queue.isEmpty()) {
            var p=queue.remove();
            for(int[] d:new int[][]{{1,0,0},{-1,0,0},{0,0,1},{0,0,-1},{0,1,0},{0,-1,0}}) {
                var next=add(p,d[0],d[1],d[2]);
                if(d[1]!=0 && !(at.apply(p).is(Blocks.LADDER) && at.apply(next).is(Blocks.LADDER))) continue;
                if(walkable(next,size,at)&&reached.add(next)) queue.add(next);
            }
            for(int[] horizontal:new int[][]{{1,0},{-1,0},{0,1},{0,-1}})for(int dy:new int[]{-1,1}){
                var next=add(p,horizontal[0],dy,horizontal[1]);
                boolean stairs=at.apply(add(p,0,-1,0)).getBlock() instanceof StairBlock || at.apply(add(next,0,-1,0)).getBlock() instanceof StairBlock;
                // Ascending also needs head clearance above the lower standing position.
                var lowerPosition=dy>0?p:next;
                if(stairs && passable(at.apply(add(lowerPosition,0,2,0))) && walkable(next,size,at)&&reached.add(next))queue.add(next);
            }
        }
        for(var landing:building.landings()) if(!reached.contains(landing)) fail("An upper floor or main circulation route is inaccessible.");
        for(int f=0;f<building.settings().floors();f++) {
            int y=2+f*building.settings().storeyHeight();
            for(int x=2;x<size.x()-2;x++) for(int z=2;z<size.z()-2;z++) {
                var p=new Geometry.Point(x,y,z);
                if(walkable(p,size,at)&&!reached.contains(p)) fail("A room has no accessible route to the entrance.");
            }
        }
        // Every non-air voxel must connect to the foundation, including roof, windows and fixtures.
        Set<Geometry.Point> connected=new HashSet<>(); queue.clear(); var root=new Geometry.Point(0,0,0);queue.add(root);connected.add(root);
        while(!queue.isEmpty()) {
            var p=queue.remove();
            for(int[] d:new int[][]{{1,0,0},{-1,0,0},{0,0,1},{0,0,-1},{0,1,0},{0,-1,0}}) {
                var next=add(p,d[0],d[1],d[2]);
                if(size.contains(next)&&!at.apply(next).isAir()&&connected.add(next)) queue.add(next);
            }
        }
        if(connected.size()!=blocks.values().stream().filter(b->!b.isAir()).count()) fail("Disconnected structural elements: "+blocks.entrySet().stream().filter(e->!e.getValue().isAir()&&!connected.contains(e.getKey())).limit(4).toList());
    }
    private static boolean walkable(Geometry.Point p,Geometry.Size size,java.util.function.Function<Geometry.Point,BlockState> at) {
        if(!size.contains(p)||!size.contains(add(p,0,1,0))||p.y()==0) return false;
        BlockState feet=at.apply(p),head=at.apply(add(p,0,1,0)),floor=at.apply(add(p,0,-1,0));
        return passable(feet)&&passable(head)&&(feet.is(Blocks.LADDER)||!passable(floor));
    }
    private static boolean passable(BlockState state) {return state.isAir()||state.is(Blocks.LADDER)||state.getBlock() instanceof DoorBlock;}
    public static Geometry.Point add(Geometry.Point p,int x,int y,int z){return new Geometry.Point(p.x()+x,p.y()+y,p.z()+z);}
    private static void fail(String text){throw new IllegalArgumentException("Generated building failed validation: "+text);}
}
