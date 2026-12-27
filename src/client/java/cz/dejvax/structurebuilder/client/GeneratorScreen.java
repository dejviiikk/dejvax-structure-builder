package cz.dejvax.structurebuilder.client;

import cz.dejvax.structurebuilder.generator.BuildingSettings;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import java.util.*;
import static cz.dejvax.structurebuilder.client.StructureBuilderClient.*;

/** Local form validation is advisory; the server parses and validates all settings again. */
public final class GeneratorScreen extends BuilderScreens.Panel {
    private final Map<String,String> values=new LinkedHashMap<>();
    private final List<EditBox> fields=new ArrayList<>();
    private int page;
    private String error="";
    public GeneratorScreen(CompoundTag tag) {
        super("generator");
        var defaults=BuildingSettings.defaults();
        for(String key:BuildingSettings.KEYS) values.put(key,tag.getStringOr(key.equals("type")?"buildingType":key,defaults.value(key)));
    }
    @Override protected void init() {
        super.init();fields.clear(); int fieldWidth=(panelWidth-36)/2;
        for(int i=0;i<6;i++) {
            String key=BuildingSettings.KEYS.get(page*6+i);
            int x=left+12+(i%2)*(fieldWidth+12),y=top+56+(i/2)*40;
            EditBox field=new EditBox(font,x,y,fieldWidth,18,tr("setting_"+key));
            field.setMaxLength(32);field.setValue(values.get(key));field.setResponder(value->{values.put(key,value);error="";});
            addRenderableWidget(field);fields.add(field);
            String[] choices=choices(key);
            if(choices.length>0){
                field.setWidth(fieldWidth-26);
                button(Component.literal(">"),x+fieldWidth-22,y,22,()->{
                    int current=java.util.Arrays.asList(choices).indexOf(values.get(key));field.setValue(choices[(current+1)%choices.length]);
                    if(key.equals("type")&&(values.get(key).equals("hall")||values.get(key).equals("warehouse"))){values.put("floors","1");if(page==0)fields.get(3).setValue("1");}
                });
            }
        }
        int y=top+panelHeight-32,buttonWidth=(panelWidth-36)/3;
        button(tr(page==0?"more_settings":"previous_settings"),left+12,y,buttonWidth,()->{page=1-page;rebuildWidgets();});
        button(tr("generate"),left+18+buttonWidth,y,buttonWidth,this::generate);
        button(tr("close"),left+24+buttonWidth*2,y,buttonWidth,this::onClose);
    }
    private static String[] choices(String key){
        return switch(key){
            case "type"->new String[]{"house","apartments","supermarket","shop","warehouse","hall"};
            case "roof"->new String[]{"flat","gable","hip"};case "palette"->new String[]{"light","warm","dark","brick"};
            case "entrance"->new String[]{"front","back","left","right"};case "garage"->new String[]{"none","left","right"};
            case "facade"->new String[]{"plain","bands","pillars"};case "style"->new String[]{"modern","traditional"};
            default->new String[0];
        };
    }
    private void generate() {
        String arguments=String.join(" ",BuildingSettings.KEYS.stream().map(values::get).map(String::trim).toList());
        try {BuildingSettings.parse(arguments); request("generate "+arguments); minecraft.gui.setScreen(null);}
        catch(IllegalArgumentException e){error=e.getMessage();}
    }
    @Override public void extractRenderState(GuiGraphicsExtractor graphics,int mouseX,int mouseY,float delta) {
        super.extractRenderState(graphics,mouseX,mouseY,delta);
        for(int i=0;i<fields.size();i++) {
            EditBox field=fields.get(i);String key=BuildingSettings.KEYS.get(page*6+i);
            graphics.text(font,tr("setting_"+key),field.getX(),field.getY()-10,0xffa7bbc6);
            if(field.isHoveredOrFocused()) graphics.setTooltipForNextFrame(font,tr("hint_"+key),mouseX,mouseY);
        }
        if(!error.isEmpty()) graphics.text(font,font.plainSubstrByWidth(error,panelWidth-24),left+12,top+panelHeight-48,0xffff5d73);
    }
    public static final class Variants extends BuilderScreens.Panel {
        private EditBox id,category;
        private String error="";
        public Variants(){super("variants");}
        @Override protected void init(){
            super.init();int w=(panelWidth-36)/3;
            for(int i=1;i<=3;i++){final int variant=i;button(tr("variant_button",i),left+12+(i-1)*(w+6),top+54,w,()->{request("variant "+variant);minecraft.gui.setScreen(null);});}
            id=new EditBox(font,left+12,top+106,(panelWidth-30)/2,20,tr("save_name"));id.setMaxLength(64);id.setHint(tr("save_name"));addRenderableWidget(id);
            category=new EditBox(font,left+18+(panelWidth-30)/2,top+106,(panelWidth-30)/2,20,tr("category"));category.setMaxLength(64);category.setValue("generated");addRenderableWidget(category);
            button(tr("keep"),left+12,top+136,panelWidth-24,()->{
                try{cz.dejvax.structurebuilder.core.Geometry.validId(id.getValue());cz.dejvax.structurebuilder.core.Geometry.validId(category.getValue());request("keep "+id.getValue()+" "+category.getValue());minecraft.gui.setScreen(null);}
                catch(IllegalArgumentException e){error=e.getMessage();}
            });
            button(tr("generator"),left+12,top+panelHeight-32,w,()->request("generator"));
            button(tr("back"),left+panelWidth-w-12,top+panelHeight-32,w,()->minecraft.gui.setScreen(new BuilderScreens.Controls()));
        }
        @Override public void extractRenderState(GuiGraphicsExtractor graphics,int mouseX,int mouseY,float delta){
            super.extractRenderState(graphics,mouseX,mouseY,delta);
            graphics.text(font,tr("variant_label",selectedVariant),left+12,top+40,0xff58e4b7);
            graphics.text(font,tr("save_name"),left+12,top+94,0xffa7bbc6);
            if(!error.isEmpty())graphics.text(font,font.plainSubstrByWidth(error,panelWidth-24),left+12,top+162,0xffff5d73);
        }
    }
}
