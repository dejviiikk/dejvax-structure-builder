package cz.dejvax.structurebuilder.generator;

/** Small validated presets feed the existing generator; no new generation algorithm. */
public final class EasyBuildingPresets {
    public enum Size { SMALL, MEDIUM, LARGE }
    public static BuildingSettings apply(BuildingSettings current, BuildingSettings.Type type, Size size) {
        int width=switch(size){case SMALL->11;case MEDIUM->15;case LARGE->21;};
        int length=switch(size){case SMALL->12;case MEDIUM->17;case LARGE->23;};
        int floors=switch(size){case SMALL->1;case MEDIUM->2;case LARGE->3;};
        if(type==BuildingSettings.Type.HALL||type==BuildingSettings.Type.WAREHOUSE)floors=1;
        if(type==BuildingSettings.Type.SHOP||type==BuildingSettings.Type.SUPERMARKET)floors=Math.min(2,floors);
        var garage=width<13?BuildingSettings.Garage.NONE:current.garage();
        return new BuildingSettings(type,width,length,floors,current.roof(),current.windows(),current.palette(),current.entrance(),garage,current.facade(),current.style(),current.seed());
    }
    public static String arguments(BuildingSettings settings){return String.join(" ",BuildingSettings.KEYS.stream().map(settings::value).toList());}
    private EasyBuildingPresets(){}
}
