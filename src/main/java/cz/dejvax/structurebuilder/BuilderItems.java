package cz.dejvax.structurebuilder;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

public final class BuilderItems {
    public static Item TOOL;
    public static CreativeModeTab TAB;
    public static Identifier id(String path) { return Identifier.fromNamespaceAndPath(StructureBuilder.MOD_ID,path); }
    public static void initialize() {
        var key=ResourceKey.create(Registries.ITEM,id("structure_builder_tool"));
        TOOL=Registry.register(BuiltInRegistries.ITEM,key,new Item(new Item.Properties().setId(key).stacksTo(1)) {
            @Override public InteractionResult use(Level level,Player player,InteractionHand hand) {
                if(player instanceof ServerPlayer p) StructureBuilder.editor(p,"home","");
                return InteractionResult.SUCCESS;
            }
        });
        TAB=Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB,id("structure_builder"),FabricCreativeModeTab.builder()
            .title(Component.translatable("itemGroup.dejvax_structure_builder"))
            .icon(()->TOOL.getDefaultInstance()).displayItems((parameters,output)->output.accept(TOOL)).build());
    }
    private BuilderItems() {}
}
