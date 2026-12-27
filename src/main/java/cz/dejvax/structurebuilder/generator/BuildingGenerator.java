package cz.dejvax.structurebuilder.generator;

import cz.dejvax.structurebuilder.core.Geometry;
import cz.dejvax.structurebuilder.data.StructureData;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import java.util.*;

/** Deterministic composition. No world access and no mutation of the catalog. */
public final class BuildingGenerator {
    public record Building(StructureData structure, BuildingSettings settings, int variant, Geometry.Point entrance,
                           List<Geometry.Point> landings, List<Geometry.Point> clearance) {}
    private final BuildingSettings s;
    private final int variant, w, l, top;
    private final BlockState[] grid;
    private final BlockState wall, accent, floor, roof;
    private final Random random;
    private final List<Geometry.Point> landings = new ArrayList<>();
    private Geometry.Point entrance;

    private BuildingGenerator(BuildingSettings settings, int variant) {
        if (variant < 1 || variant > 3) throw new IllegalArgumentException("Variant must be 1â€“3.");
        s = settings; this.variant = variant; w = s.width(); l = s.length(); top = s.roofBase();
        grid = new BlockState[s.size().volume()]; Arrays.fill(grid, Blocks.AIR.defaultBlockState());
        random = new Random(s.seed()); long base = random.nextLong(); random.setSeed(base + variant * 104729L);
        wall = switch (s.palette()) {
            case LIGHT -> (s.style() == BuildingSettings.Style.MODERN ? Blocks.CONCRETE.pick(DyeColor.WHITE) : Blocks.SMOOTH_SANDSTONE).defaultBlockState();
            case WARM -> Blocks.TERRACOTTA.defaultBlockState(); case DARK -> Blocks.CONCRETE.pick(DyeColor.GRAY).defaultBlockState(); case BRICK -> Blocks.BRICKS.defaultBlockState();
        };
        accent = (s.style() == BuildingSettings.Style.MODERN ? Blocks.POLISHED_ANDESITE : Blocks.STRIPPED_SPRUCE_LOG).defaultBlockState();
        floor = (s.type() == BuildingSettings.Type.HALL || s.type() == BuildingSettings.Type.WAREHOUSE ? Blocks.SMOOTH_STONE : s.style() == BuildingSettings.Style.TRADITIONAL ? Blocks.OAK_PLANKS : Blocks.POLISHED_DIORITE).defaultBlockState();
        roof = (s.style() == BuildingSettings.Style.MODERN ? Blocks.DEEPSLATE_TILES : Blocks.BRICKS).defaultBlockState();
    }
    public static Building generate(BuildingSettings settings, int variant) { return new BuildingGenerator(settings, variant).build(); }
    private int index(int x, int y, int z) { return (y * l + z) * w + x; }
    private void set(int x, int y, int z, BlockState state) { grid[index(x,y,z)] = state; }
    private BlockState get(int x, int y, int z) { return grid[index(x,y,z)]; }
    private void box(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        for (int y=y0; y<=y1; y++) for (int z=z0; z<=z1; z++) for (int x=x0; x<=x1; x++) set(x,y,z,state);
    }
    private Building build() {
        foundationAndFloors(); wallsAndWindows(); interior(); verticalAccess(); roofing(); entrances();
        List<StructureData.Entry> entries = new ArrayList<>(grid.length); List<Geometry.Point> clearance = new ArrayList<>();
        for (int y=0; y<s.size().y(); y++) for (int z=0; z<l; z++) for (int x=0; x<w; x++) {
            Geometry.Point point = new Geometry.Point(x,y,z); BlockState state = get(x,y,z);
            entries.add(new StructureData.Entry(point, state, null));
            if (state.isAir() && y > 0 && y < top) clearance.add(point);
        }
        String id = "generated_" + s.type().name().toLowerCase(Locale.ROOT) + "_" + Long.toUnsignedString(s.seed(), 36) + "_v" + variant;
        CompoundTag properties = new CompoundTag(), settings = new CompoundTag();
        for(String key:BuildingSettings.KEYS) settings.putString(key,s.value(key));
        properties.put("generator",settings); properties.putInt("variant",variant); properties.putInt("generatorVersion",2);
        properties.putString("verticalAccess",s.floors()==1?"none":hasStairs()?"stairs":"ladder");
        Building building = new Building(new StructureData(id, "generated", s.size(), entries, properties), s, variant, entrance, List.copyOf(landings), List.copyOf(clearance));
        BuildingValidator.validate(building);
        return building;
    }
    private void foundationAndFloors() {
        box(0,0,0,w-1,0,l-1, Blocks.STONE_BRICKS.defaultBlockState());
        for (int f=0; f<s.floors(); f++) {
            int y=1+f*s.storeyHeight(); box(1,y,1,w-2,y,l-2,floor);
            landings.add(new Geometry.Point(w/2,y+1,l/2));
        }
        // The apron is at the same level as the interior floor: no floating doorstep.
        box(0,1,0,w-1,1,0, floor); box(0,1,l-1,w-1,1,l-1,floor);
        box(0,1,0,0,1,l-1,floor); box(w-1,1,0,w-1,1,l-1,floor);
    }
    private void wallsAndWindows() {
        int phase = variant - 1 + (int)Math.floorMod(s.seed(),3);
        for (int y=2; y<top; y++) for (int z=1; z<l-1; z++) for (int x=1; x<w-1; x++) {
            if (x != 1 && x != w-2 && z != 1 && z != l-2) continue;
            int localY=(y-1)%s.storeyHeight(), axis=(z==1 || z==l-2)?x:z;
            boolean corner=(x==1 || x==w-2)&&(z==1 || z==l-2);
            BlockState state=wall;
            if (s.facade()==BuildingSettings.Facade.BANDS && localY==0 || s.facade()==BuildingSettings.Facade.PILLARS && (axis+phase)%4==0 || corner) state=accent;
            boolean industrial=s.type()==BuildingSettings.Type.WAREHOUSE || s.type()==BuildingSettings.Type.HALL;
            boolean glazing=industrial?localY>=3 && localY<=4:localY>=2 && localY<=3;
            if (!corner && glazing && Math.floorMod(axis-2+phase,s.windows()+2)<s.windows()) state=Blocks.STAINED_GLASS.pick(DyeColor.LIGHT_BLUE).defaultBlockState();
            set(x,y,z,state);
        }
        // Continuous headers above every storey and perimeter beams under the roof.
        for (int y=1; y<=top; y+=s.storeyHeight()) {
            box(1,y,1,w-2,y,1,accent); box(1,y,l-2,w-2,y,l-2,accent);
            box(1,y,1,1,y,l-2,accent); box(w-2,y,1,w-2,y,l-2,accent);
        }
    }
    private void interior() {
        for (int f=0; f<s.floors(); f++) {
            int y=2+f*s.storeyHeight();
            // Fixtures stay off the middle cross-shaped circulation route and the access shaft.
            switch (s.type()) {
                case HOUSE -> {
                    set(w-3,y,l-3,Blocks.CRAFTING_TABLE.defaultBlockState());
                    set(w-4,y,l-3,Blocks.BOOKSHELF.defaultBlockState());
                    set(w-3,y,3,(variant==2?Blocks.WOOL.pick(DyeColor.RED):variant==3?Blocks.WOOL.pick(DyeColor.BLUE):Blocks.WOOL.pick(DyeColor.GREEN)).defaultBlockState());
                    if(w>=11 && l>=11){
                        set(w-4,y,3,Blocks.OAK_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH));
                        set(w-4,y+1,l-3,Blocks.BOOKSHELF.defaultBlockState());
                        set(w-3,y,l-4,Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState());
                    }
                }
                case APARTMENTS -> {
                    // Four open-door rooms around a central hall on each floor.
                    for(int x=3;x<w-3;x++) if(Math.abs(x-w/2)>1) {
                        for(int dy=0;dy<3;dy++) set(x,y+dy,l/2-2,wall);
                    }
                    for(int z=3;z<l-3;z++) if(Math.abs(z-l/2)>2) for(int dy=0;dy<3;dy++) set(w/2,y+dy,z,wall);
                    for(int x: new int[]{3,w-4}) for(int z: new int[]{3,l-4}) if (x!=w/2 && z!=l/2) set(x,y,z,Blocks.BOOKSHELF.defaultBlockState());
                }
                case SUPERMARKET, SHOP -> {
                    for(int x=3;x<w-3;x+=s.type()==BuildingSettings.Type.SHOP?5:3) for(int z=3;z<l-3;z++)
                        if(Math.abs(x-w/2)>1 && Math.abs(z-l/2)>1) set(x,y,z,Blocks.BOOKSHELF.defaultBlockState());
                    set(w-3,y,l-3,(s.type()==BuildingSettings.Type.SHOP?Blocks.CRAFTING_TABLE:Blocks.SMOOTH_QUARTZ).defaultBlockState());
                    if(w>=11){set(w-3,y,3,Blocks.SMOOTH_QUARTZ.defaultBlockState());set(w-4,y,3,Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState());}
                }
                case WAREHOUSE -> {
                    for(int x=3;x<w-3;x+=3) for(int z=3;z<l-3;z+=3) if(Math.abs(x-w/2)>1 && Math.abs(z-l/2)>1) {
                        box(x,y,z,x,y+1,z,(random.nextBoolean()?Blocks.OAK_PLANKS:Blocks.SPRUCE_PLANKS).defaultBlockState());
                    }
                }
                case HALL -> {
                    for(int x:new int[]{3,w-4}) for(int z=3;z<l-3;z+=4) if(Math.abs(x-w/2)>1 && Math.abs(z-l/2)>1) {
                        box(x,y,z,x,top-1,z,Blocks.IRON_BLOCK.defaultBlockState());
                        set(x,y,z,Blocks.POLISHED_ANDESITE.defaultBlockState());
                    }
                }
            }
            // Ceiling lighting differs between variants and never occupies headroom.
            int lampX = Math.max(2, Math.min(w-3,w/2+variant-2));
            set(lampX,y+s.storeyHeight()-2,l/2,Blocks.SEA_LANTERN.defaultBlockState());
            // Keep the central landing free even for narrow apartment plans.
            set(w/2,y,l/2,Blocks.AIR.defaultBlockState()); set(w/2,y+1,l/2,Blocks.AIR.defaultBlockState());
        }
    }
    private void verticalAccess() {
        if(s.floors()==1) return;
        if(hasStairs()){staircase();return;}
        int shaftZ=l-3;
        // A ladder core attached to the west load-bearing wall; landings open on every floor.
        for(int y=2;y<=2+(s.floors()-1)*s.storeyHeight();y++) {
            set(1,y,shaftZ,accent);
            set(2,y,shaftZ,Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.EAST));
            set(3,y,shaftZ,Blocks.AIR.defaultBlockState());
        }
        for(int f=0;f<s.floors();f++) {
            int y=1+f*s.storeyHeight();
            set(3,y,shaftZ,floor);
            set(3,y+1,shaftZ,Blocks.AIR.defaultBlockState()); set(3,y+2,shaftZ,Blocks.AIR.defaultBlockState());
            // Horizontal corridor from ladder to the middle of the floor.
            for(int x=3;x<=w/2;x++) for(int z=l/2;z<=shaftZ;z++) if(x==3 || z==l/2) {
                set(x,y,z,floor); set(x,y+1,z,Blocks.AIR.defaultBlockState()); set(x,y+2,z,Blocks.AIR.defaultBlockState());
            }
        }
    }
    private boolean hasStairs(){return w>=11 && l>=12;}
    private void staircase(){
        int start=l-4;
        // Two-wide, four-riser flights with real stair block shapes and full landings.
        for(int f=0;f<s.floors();f++){
            int floorY=1+f*s.storeyHeight();
            for(int z=start-4;z<=start+1;z++) {
                set(4,floorY,z,floor);set(4,floorY+1,z,Blocks.AIR.defaultBlockState());set(4,floorY+2,z,Blocks.AIR.defaultBlockState());
            }
            for(int x=2;x<=4;x++)for(int z:new int[]{start-4,start+1}) {
                set(x,floorY,z,floor);set(x,floorY+1,z,Blocks.AIR.defaultBlockState());set(x,floorY+2,z,Blocks.AIR.defaultBlockState());
            }
        }
        for(int f=0;f<s.floors()-1;f++)for(int i=0;i<4;i++)for(int x=2;x<=3;x++){
            // Fixtures and floor slabs may never remain suspended above the stair opening.
            // Clear each shaft column before installing all stacked flights below.
            if(f==0)for(int y=2;y<top;y++)set(x,y,start-i,Blocks.AIR.defaultBlockState());
        }
        for(int f=0;f<s.floors()-1;f++)for(int i=0;i<4;i++)for(int x=2;x<=3;x++){
            int y=2+f*s.storeyHeight()+i,z=start-i;
            set(x,y,z,Blocks.OAK_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH));
            for(int head=1;head<=3;head++)set(x,y+head,z,Blocks.AIR.defaultBlockState());
        }
    }
    private void roofing() {
        for(int z=1;z<l-1;z++) for(int x=1;x<w-1;x++) {
            int distance=Math.min(x-1,w-2-x);
            if(s.roof()==BuildingSettings.Roof.HIP) distance=Math.min(distance,Math.min(z-1,l-2-z));
            int rise=s.roof()==BuildingSettings.Roof.FLAT?0:distance;
            // Solid gables/hip volume prevent unsupported floating ridge details.
            for(int y=top;y<=top+rise;y++) set(x,y,z,roof);
        }
        if(s.roof()==BuildingSettings.Roof.FLAT) {
            // Flush skylights avoid adding unaccounted height outside the configured bounds.
            for(int x=3;x<w-3;x++) if((x+variant)%3==0) set(x,top,l/2,Blocks.GLASS.defaultBlockState());
        }
    }
    private void entrances() {
        int offset=variant-2;
        int midX=Math.max(3,Math.min(w-4,w/2+offset)), midZ=Math.max(3,Math.min(l-4,l/2+offset));
        if(s.garage()!=BuildingSettings.Garage.NONE) midX=w/2;
        int x=midX,z=1; Direction facing=Direction.NORTH;
        switch(s.entrance()) {
            case FRONT -> {} case BACK -> {z=l-2;facing=Direction.SOUTH;}
            case LEFT -> {x=1;z=midZ;facing=Direction.WEST;} case RIGHT -> {x=w-2;z=midZ;facing=Direction.EAST;}
        }
        entrance=new Geometry.Point(x,2,z);
        BlockState door=(s.style()==BuildingSettings.Style.MODERN?Blocks.BIRCH_DOOR:Blocks.SPRUCE_DOOR).defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING,facing).setValue(BlockStateProperties.OPEN,false);
        set(x,2,z,door.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF,DoubleBlockHalf.LOWER));
        set(x,3,z,door.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF,DoubleBlockHalf.UPPER));
        // Clear a two-high corridor from the apron all the way to the central circulation cross.
        for(int xx=Math.min(x,w/2);xx<=Math.max(x,w/2);xx++) clearCorridor(xx,z);
        for(int zz=Math.min(z,l/2);zz<=Math.max(z,l/2);zz++) clearCorridor(w/2,zz);
        int outsideX=x+facing.getStepX(), outsideZ=z+facing.getStepZ(); clearCorridor(outsideX,outsideZ);
        // Reinstall the actual door after corridor clearing.
        set(x,2,z,door.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF,DoubleBlockHalf.LOWER)); set(x,3,z,door.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF,DoubleBlockHalf.UPPER));
        if(s.garage()!=BuildingSettings.Garage.NONE) {
            int start=s.garage()==BuildingSettings.Garage.LEFT?2:w-5;
            // Open vehicle portal with a contrasting lintel; no pretending to implement a moving garage door.
            for(int xx=start;xx<start+3;xx++) for(int zz=0;zz<=4;zz++) {
                box(xx,2,zz,xx,4,zz,Blocks.AIR.defaultBlockState()); set(xx,1,zz,Blocks.SMOOTH_STONE.defaultBlockState());
            }
            for(int xx=start;xx<start+3;xx++) set(xx,4,1,accent);
        }
    }
    private void clearCorridor(int x,int z) { set(x,1,z,floor); set(x,2,z,Blocks.AIR.defaultBlockState()); set(x,3,z,Blocks.AIR.defaultBlockState()); }
}
