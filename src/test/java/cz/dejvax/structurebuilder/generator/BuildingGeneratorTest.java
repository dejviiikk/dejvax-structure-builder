package cz.dejvax.structurebuilder.generator;

import cz.dejvax.structurebuilder.core.Geometry;
import cz.dejvax.structurebuilder.data.StructureData;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class BuildingGeneratorTest {
    @BeforeAll static void bootstrap(){SharedConstants.tryDetectVersion();Bootstrap.bootStrap();}
    private BuildingSettings settings(BuildingSettings.Type type,int width,int length,int floors,BuildingSettings.Roof roof,
                                      BuildingSettings.Entrance entrance,BuildingSettings.Garage garage,BuildingSettings.Style style,long seed){
        return new BuildingSettings(type,width,length,floors,roof,2,BuildingSettings.Palette.LIGHT,entrance,garage,BuildingSettings.Facade.BANDS,style,seed);
    }
    @ParameterizedTest @EnumSource(BuildingSettings.Type.class)
    void allTypesHaveThreeDistinctRepeatableStructurallyValidVariants(BuildingSettings.Type type){
        var s=settings(type,13,15,type==BuildingSettings.Type.HALL||type==BuildingSettings.Type.WAREHOUSE?1:2,BuildingSettings.Roof.GABLE,BuildingSettings.Entrance.FRONT,BuildingSettings.Garage.NONE,BuildingSettings.Style.MODERN,18);
        Set<List<StructureData.Entry>> variants=new HashSet<>();
        for(int variant=1;variant<=3;variant++){
            var building=BuildingGenerator.generate(s,variant);
            assertEquals(building,BuildingGenerator.generate(s,variant));assertTrue(variants.add(building.structure().blocks()));
            assertEquals(s.size().volume(),building.structure().blocks().size());
            assertEquals(s.floors(),building.landings().size());
            assertEquals(building.structure(),StructureData.fromNbt(building.structure().id(),"generated",building.structure().toNbt()));
        }
    }
    @ParameterizedTest @EnumSource(BuildingSettings.Entrance.class)
    void allEntrancesConnectToEveryFloorAtMinimumFootprint(BuildingSettings.Entrance entrance){
        for(var type:BuildingSettings.Type.values()) for(var roof:BuildingSettings.Roof.values()) for(int variant=1;variant<=3;variant++){
            var s=settings(type,9,9,type==BuildingSettings.Type.HALL||type==BuildingSettings.Type.WAREHOUSE?1:2,roof,entrance,BuildingSettings.Garage.NONE,BuildingSettings.Style.TRADITIONAL,123);
            int chosen=variant; assertDoesNotThrow(()->BuildingGenerator.generate(s,chosen),type+" "+roof+" "+entrance+" v"+variant);
        }
    }
    @ParameterizedTest @EnumSource(BuildingSettings.Garage.class)
    void garagesAndRoofsValidateAcrossStylesAndFacades(BuildingSettings.Garage garage){
        for(var roof:BuildingSettings.Roof.values())for(var style:BuildingSettings.Style.values())for(var facade:BuildingSettings.Facade.values()){
            var s=new BuildingSettings(BuildingSettings.Type.HOUSE,15,13,3,roof,3,BuildingSettings.Palette.BRICK,BuildingSettings.Entrance.BACK,garage,facade,style,-7);
            for(int variant=1;variant<=3;variant++)BuildingGenerator.generate(s,variant);
        }
    }
    @Test void broadDeterministicSettingsMatrixHasAccessibleFloors(){
        Random random=new Random(1818);
        for(int i=0;i<60;i++){
            var type=BuildingSettings.Type.values()[random.nextInt(6)];
            int floors=type==BuildingSettings.Type.HALL||type==BuildingSettings.Type.WAREHOUSE?1: type==BuildingSettings.Type.HOUSE||type==BuildingSettings.Type.APARTMENTS?1+random.nextInt(5):1+random.nextInt(2);
            var s=new BuildingSettings(type,9+random.nextInt(12),9+random.nextInt(12),floors,BuildingSettings.Roof.values()[random.nextInt(3)],1+random.nextInt(3),BuildingSettings.Palette.values()[random.nextInt(4)],BuildingSettings.Entrance.values()[random.nextInt(4)],BuildingSettings.Garage.NONE,BuildingSettings.Facade.values()[random.nextInt(3)],BuildingSettings.Style.values()[random.nextInt(2)],random.nextLong());
            BuildingGenerator.generate(s,1+random.nextInt(3));
        }
    }
    @Test void validatorRejectsAnObstructedEntrance(){
        var original=BuildingGenerator.generate(BuildingSettings.defaults(),1);var entrance=original.entrance();
        var corrupt=original.structure().blocks().stream().map(e->e.pos().equals(entrance)?new StructureData.Entry(e.pos(),Blocks.STONE.defaultBlockState(),null):e).toList();
        var data=new StructureData("broken","generated",original.structure().size(),corrupt);
        assertThrows(IllegalArgumentException.class,()->BuildingValidator.validate(new BuildingGenerator.Building(data,original.settings(),1,entrance,original.landings(),original.clearance())));
    }
    @Test void validatorRejectsMissingFoundationAndBlockedUpperFloor(){
        var original=BuildingGenerator.generate(BuildingSettings.defaults(),1);
        for(var target:List.of(new Geometry.Point(0,0,0),original.landings().get(1))){
            var corrupt=original.structure().blocks().stream().map(e->e.pos().equals(target)?new StructureData.Entry(e.pos(),target.y()==0?Blocks.AIR.defaultBlockState():Blocks.STONE.defaultBlockState(),null):e).toList();
            var data=new StructureData("broken","generated",original.structure().size(),corrupt);
            assertThrows(IllegalArgumentException.class,()->BuildingValidator.validate(new BuildingGenerator.Building(data,original.settings(),1,original.entrance(),original.landings(),original.clearance())));
        }
    }
    @Test void invalidSettingsAreRejectedBeforeAllocation(){
        for(String text:List.of("house 0 13 2 gable 2 light front none bands modern 18","house 32 32 5 gable 2 light front none bands modern 18","hall 13 13 2 flat 2 light front none bands modern 18","house 9 9 1 flat 2 light front left bands modern 18","house 13 13 1 flat 2 light left left bands modern 18","unknown 13 13 1 flat 2 light front none bands modern 18"))assertThrows(IllegalArgumentException.class,()->BuildingSettings.parse(text));
        assertEquals(BuildingSettings.defaults(),BuildingSettings.parse("house 13 13 2 gable 2 light front none bands modern 18"));
        assertThrows(IllegalArgumentException.class,()->BuildingGenerator.generate(BuildingSettings.defaults(),4));
    }
}
