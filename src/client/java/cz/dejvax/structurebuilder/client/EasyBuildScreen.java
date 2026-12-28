package cz.dejvax.structurebuilder.client;

import cz.dejvax.structurebuilder.generator.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import java.util.*;
import static cz.dejvax.structurebuilder.client.StructureBuilderClient.*;

/** A retained client draft and a short sequence of screens around the existing server generator. */
public final class EasyBuildScreen extends BuilderScreens.Panel {
    public enum Step { TYPE, SIZE, STYLE }
    public static boolean active,awaitingPreview;
    private static boolean template;
    private static EasyBuildScreen draft;
    private BuildingSettings settings=EasyBuildingPresets.apply(BuildingSettings.defaults(),BuildingSettings.Type.HOUSE,EasyBuildingPresets.Size.SMALL);
    private EasyBuildingPresets.Size size=EasyBuildingPresets.Size.SMALL;
    private Step step=Step.TYPE;
    private final Map<String,String> advanced=new LinkedHashMap<>();
    private boolean expanded;
    private int advancedPage;
    private final List<Card> cards=new ArrayList<>();
    private record Card(int x,int y,int width,int height,Component label,Component detail,Item icon,boolean selected){}
    private EasyBuildScreen(){super("easy_build");syncAdvanced();}
    public static void open(){active=true;template=false;if(draft==null)draft=new EasyBuildScreen();EditorNavigation.open(draft);}
    public static void template(net.minecraft.client.gui.screens.Screen parent){active=true;awaitingPreview=true;template=true;EditorNavigation.remember(parent);}
    public static void reset(){draft=null;active=false;awaitingPreview=false;}
    public static void returnToDraft(){awaitingPreview=false;pickMode="";request("unarm");if(template){active=false;EditorNavigation.back();}else if(draft!=null)Minecraft.getInstance().gui.setScreen(draft);}
    public static void controls(){Minecraft.getInstance().gui.setScreen(new Review());}
    public static void afterReady(){if(awaitingPreview){awaitingPreview=false;request("arm position");}}
    public static void afterError(){if(awaitingPreview){awaitingPreview=false;if(template){active=false;EditorNavigation.back();}else if(draft!=null)Minecraft.getInstance().gui.setScreen(draft);}}
    public BuildingSettings settings(){return settings;}
    public Step step(){return step;}
    private void syncAdvanced(){for(String key:BuildingSettings.KEYS)advanced.put(key,settings.value(key));}
    @Override protected void init(){
        super.init();cards.clear();int bottom=top+panelHeight-34;
        if(step==Step.TYPE)types();else if(step==Step.SIZE)sizes();else style();
        int w=(panelWidth-30)/2;
        button(tr("back"),left+12,bottom,w,this::onClose);
        button(tr(step==Step.STYLE?"easy_choose_position":"next"),left+18+w,bottom,w,()->{
            if(step==Step.TYPE)step=Step.SIZE;else if(step==Step.SIZE)step=Step.STYLE;else {place();return;}
            rebuildWidgets();
        });
    }
    private void card(int x,int y,int w,int h,Component label,Component detail,Item icon,boolean selected,Runnable action){
        var b=button(Component.empty(),x,y,w,action);b.setHeight(h);b.setTooltip(Tooltip.create(label.copy().append(" — ").append(detail)));
        b.setMessage(label); // Native narration includes the full localized name.
        cards.add(new Card(x,y,w,h,label,detail,icon,selected));
    }
    private void types(){
        var icons=List.of(Blocks.OAK_DOOR.asItem(),Blocks.BRICKS.asItem(),Blocks.EMERALD_BLOCK.asItem(),Blocks.CRAFTING_TABLE.asItem(),Blocks.CHEST.asItem(),Blocks.IRON_BLOCK.asItem());
        int w=(panelWidth-30)/2,h=Math.min(68,(panelHeight-100)/3);
        for(var type:BuildingSettings.Type.values()){
            int i=type.ordinal();card(left+12+i%2*(w+6),top+52+i/2*(h+6),w,h,option("type",type.name().toLowerCase(Locale.ROOT)),tr("easy_type_hint_"+type.name().toLowerCase(Locale.ROOT)),icons.get(i),settings.type()==type,()->{
                settings=EasyBuildingPresets.apply(settings,type,size);syncAdvanced();rebuildWidgets();
            });
        }
    }
    private void sizes(){
        int h=Math.min(68,(panelHeight-100)/3);
        for(var value:EasyBuildingPresets.Size.values()){
            var candidate=EasyBuildingPresets.apply(settings,settings.type(),value);
            card(left+12,top+52+value.ordinal()*(h+6),panelWidth-24,h,tr("easy_size_"+value.name().toLowerCase(Locale.ROOT)),dimensions(candidate),Blocks.STONE_BRICKS.asItem(),size==value,()->{size=value;settings=EasyBuildingPresets.apply(settings,settings.type(),value);syncAdvanced();rebuildWidgets();});
        }
    }
    private void style(){
        int w=(panelWidth-30)/2;
        cycle("style",new String[]{"modern","traditional"},left+12,top+54,w);
        cycle("palette",new String[]{"light","warm","dark","brick"},left+18+w,top+54,w);
        button(tr(expanded?"easy_advanced_close":"easy_advanced"),left+12,top+82,panelWidth-24,()->{expanded=!expanded;rebuildWidgets();});
        if(!expanded)return;
        String[][] pages={{"width","length","floors","roof"},{"windows","facade","entrance","garage"},{"seed"}};
        String[] keys=pages[advancedPage];
        for(int i=0;i<keys.length;i++){
            String key=keys[i];int x=left+12+i%2*(w+6),y=top+112+i/2*32;
            String[] options=choices(key);
            if(options.length>0)cycle(key,options,x,y,w);
            else {var field=new EditBox(font,x,y,w,20,tr("setting_"+key));field.setMaxLength(20);field.setValue(advanced.get(key));field.setResponder(v->advanced.put(key,v));addRenderableWidget(field);}
        }
        button(tr("easy_advanced_page",advancedPage+1,3),left+12,top+panelHeight-60,panelWidth-24,()->{advancedPage=(advancedPage+1)%3;rebuildWidgets();});
    }
    private void cycle(String key,String[] values,int x,int y,int w){
        button(tr("easy_option",tr("setting_"+key),option(key,advanced.get(key))),x,y,w,()->{
            int index=Arrays.asList(values).indexOf(advanced.get(key));advanced.put(key,values[(index+1)%values.length]);
            if(key.equals("style")||key.equals("palette"))settings=settings.with(key,advanced.get(key));rebuildWidgets();
        });
    }
    private void place(){
        try{settings=BuildingSettings.parse(String.join(" ",BuildingSettings.KEYS.stream().map(advanced::get).map(String::trim).toList()));}
        catch(IllegalArgumentException e){editorError=tr("easy_invalid_settings").getString();return;}
        active=true;awaitingPreview=true;request("generate "+EasyBuildingPresets.arguments(settings));minecraft.gui.setScreen(null);
    }
    @Override public void onClose(){
        if(step==Step.STYLE){
            // Keep valid advanced preferences when a subsequent type/size selection reapplies a preset.
            try{settings=BuildingSettings.parse(String.join(" ",BuildingSettings.KEYS.stream().map(advanced::get).map(String::trim).toList()));}
            catch(IllegalArgumentException ignored){} // The retained fields still allow correcting an unfinished value.
            step=Step.SIZE;expanded=false;
        }else if(step==Step.SIZE)step=Step.TYPE;else {active=false;EditorNavigation.back();return;}
        rebuildWidgets();
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        super.extractRenderState(g,mx,my,dt);
        g.text(font,tr("easy_step",step.ordinal()+1,3),left+12,top+40,0xffa7bbc6);
        for(var card:cards){
            // Draw the card on top of the native button, preserving its focus/input/narration.
            g.fill(card.x+1,card.y+1,card.x+card.width-1,card.y+card.height-1,card.selected?0xff28564f:0xff24343e);
            if(card.selected)g.fill(card.x+1,card.y+1,card.x+3,card.y+card.height-1,0xff58e4b7);
            g.item(card.icon.getDefaultInstance(),card.x+7,card.y+(card.height-16)/2);
            g.text(font,font.plainSubstrByWidth(card.label.getString(),card.width-38),card.x+30,card.y+7,0xffffffff);
            if(card.height>=34)g.text(font,font.plainSubstrByWidth(card.detail.getString(),card.width-38),card.x+30,card.y+22,0xffa7bbc6);
        }
        if(step==Step.STYLE){
            if(!expanded)g.text(font,dimensions(settings),left+12,top+114,0xffa7bbc6);
            else {String[][] pages={{"width","length","floors","roof"},{"windows","facade","entrance","garage"},{"seed"}};var keys=pages[advancedPage];for(int i=0;i<keys.length;i++)g.text(font,tr("setting_"+keys[i]),left+12+i%2*((panelWidth-30)/2+6),top+101+i/2*32,0xffa7bbc6);}
        }
    }
    public static Component option(String key,String value){return tr("option_"+key+"_"+value);}
    public static Component dimensions(BuildingSettings s){return tr("easy_dimensions",s.width(),s.length(),s.size().y(),s.floors());}
    public static String[] choices(String key){return switch(key){case "roof"->new String[]{"flat","gable","hip"};case "facade"->new String[]{"plain","bands","pillars"};case "entrance"->new String[]{"front","back","left","right"};case "garage"->new String[]{"none","left","right"};case "windows"->new String[]{"1","2","3"};default->new String[0];};}

    public static void confirm(){
        var p=preview;if(p==null||!p.valid())return;String token=p.token();var parent=Minecraft.getInstance().gui.screen();
        Minecraft.getInstance().gui.setScreen(new ConfirmScreen(approved->{if(approved){request("confirm "+token);active=false;Minecraft.getInstance().gui.setScreen(null);}else Minecraft.getInstance().gui.setScreen(parent);},tr("confirm_title"),tr("confirm_message",tr("easy_selected_building"),p.changes())));
    }
    public static final class Review extends BuilderScreens.Panel {
        private Button build;
        private boolean refreshing;
        public Review(){super("easy_preview");}
        @Override protected void init(){super.init();int w=(panelWidth-30)/2;
            button(tr("easy_pick_again"),left+12,top+68,w,()->request("arm position"));
            button(tr("rotate"),left+18+w,top+68,w,()->request("rotate"));
            button(tr("view_world"),left+12,top+98,w,()->minecraft.gui.setScreen(null));
            button(tr("easy_next_variant"),left+18+w,top+98,w,()->request("variant "+(selectedVariant%3+1))).active=generatedPreview;
            build=button(tr("confirm"),left+12,top+132,panelWidth-24,EasyBuildScreen::confirm);
            button(tr("back"),left+12,top+panelHeight-34,w,this::onClose);
            button(tr("cancel"),left+18+w,top+panelHeight-34,w,()->{active=false;request("cancel");});
        }
        @Override public void tick(){
            if(preview!=null&&System.currentTimeMillis()>preview.expires()&&!refreshing){refreshing=true;request("refresh");}
            if(preview!=null&&preview.ready()&&System.currentTimeMillis()<=preview.expires())refreshing=false;
            build.active=preview!=null&&preview.valid();
        }
        @Override public void onClose(){if(draft!=null&&!template)request("arm position");else {active=false;request("unarm");EditorNavigation.back();}}
        @Override public void extractRenderState(GuiGraphicsExtractor g,int x,int y,float dt){super.extractRenderState(g,x,y,dt);var p=preview;if(p!=null)g.text(font,tr("summary",p.changes(),p.blockers()),left+12,top+48,p.blockers()>0?0xffff5d73:0xff58e4b7);}
    }
}
