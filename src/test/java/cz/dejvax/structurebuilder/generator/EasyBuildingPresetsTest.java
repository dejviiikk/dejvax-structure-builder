package cz.dejvax.structurebuilder.generator;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EasyBuildingPresetsTest {
    @Test void allEighteenTypeAndSizePresetsAreValidAndRoundTrip(){
        for(var type:BuildingSettings.Type.values())for(var size:EasyBuildingPresets.Size.values()){
            var settings=EasyBuildingPresets.apply(BuildingSettings.defaults(),type,size);
            assertEquals(type,settings.type());assertTrue(settings.size().volume()<=32768);
            assertEquals(settings,BuildingSettings.parse(EasyBuildingPresets.arguments(settings)));
            for(int variant=1;variant<=3;variant++){
                final int selected=variant;
                assertDoesNotThrow(()->BuildingGenerator.generate(settings,selected),type+" "+size+" variant "+variant);
            }
        }
    }
    @Test void changingSizePreservesOptionalAndAdvancedStylePreferences(){
        var settings=BuildingSettings.defaults().with("palette","warm").with("style","traditional").with("seed","193").with("facade","pillars");
        var changed=EasyBuildingPresets.apply(settings,BuildingSettings.Type.SHOP,EasyBuildingPresets.Size.LARGE);
        assertEquals(settings.style(),changed.style());assertEquals(settings.palette(),changed.palette());assertEquals(193,changed.seed());assertEquals(settings.facade(),changed.facade());assertEquals(2,changed.floors());
    }
}
