package cz.dejvax.structurebuilder.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import java.util.*;

import static cz.dejvax.structurebuilder.client.StructureBuilderClient.*;

/** Native Minecraft widgets retain keyboard navigation, narration and user key bindings. */
public final class BuilderScreens {
    private BuilderScreens() {}
    static abstract class Panel extends Screen {
        int left, top, panelWidth, panelHeight;
        Panel(String title) { super(tr(title)); }
        @Override public void onClose(){EditorNavigation.back();}
        @Override public boolean isPauseScreen() { return false; }
        @Override protected void init() {
            panelWidth = Math.min(620, width - 16); panelHeight = Math.min(360, height - 16);
            left = (width - panelWidth) / 2; top = (height - panelHeight) / 2;
        }
        Button button(Component text, int x, int y, int w, Runnable action) {
            return addRenderableWidget(Button.builder(text, b -> action.run()).bounds(x, y, w, 20).build());
        }
        @Override public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
            graphics.fill(left, top, left + panelWidth, top + panelHeight, 0xee101c23);
            graphics.fill(left, top, left + panelWidth, top + 2, 0xff58e4b7);
            graphics.text(font, "DEJVAX / STRUCTURE BUILDER", left + 12, top + 10, 0xff58e4b7);
            graphics.text(font, title, left + 12, top + 25, 0xffffffff);
            graphics.text(font, "0.3.1 BETA", left + panelWidth - 80, top + 10, 0xffa7bbc6);
            if(!editorError.isEmpty())graphics.text(font,font.plainSubstrByWidth(editorError,panelWidth-24),left+12,top+panelHeight-12,0xffff5d73);
            super.extractRenderState(graphics, mouseX, mouseY, delta);
        }
    }

    public static final class Catalog extends Panel {
        private final List<CompoundTag> entries;
        private List<CompoundTag> filtered = List.of();
        private String search = "", category = "";
        private int page, rows;
        private EditBox searchBox, categoryBox;
        public Catalog(List<CompoundTag> entries) { super("catalog"); this.entries = List.copyOf(entries); }
        @Override protected void init() {
            super.init(); rows = Math.max(1, (panelHeight - 124) / 30);
            int available = panelWidth - 24; int searchWidth = available * 2 / 3 - 3;
            searchBox = new EditBox(font, left + 12, top + 44, searchWidth, 20, tr("search"));
            searchBox.setMaxLength(64); searchBox.setHint(tr("search")); searchBox.setValue(search); addRenderableWidget(searchBox);
            categoryBox = new EditBox(font, left + 18 + searchWidth, top + 44, available - searchWidth - 6, 20, tr("category"));
            categoryBox.setMaxLength(64); categoryBox.setHint(tr("category")); categoryBox.setValue(category); addRenderableWidget(categoryBox);
            searchBox.setResponder(value -> { search = value; page = 0; rebuildRows(); });
            categoryBox.setResponder(value -> { category = value; page = 0; rebuildRows(); });
            rebuildRows();
        }
        private final List<Button> rowButtons = new ArrayList<>();
        private void rebuildRows() {
            rowButtons.forEach(this::removeWidget); rowButtons.clear();
            filtered = entries.stream().filter(e -> e.getStringOr("id", "").contains(search.toLowerCase(Locale.ROOT)))
                    .filter(e -> category.isBlank() || e.getStringOr("category", "").contains(category.toLowerCase(Locale.ROOT))).toList();
            page = Math.max(0, Math.min(page, Math.max(0, (filtered.size() - 1) / rows)));
            for (int i = 0; i < rows && page * rows + i < filtered.size(); i++) {
                CompoundTag entry = filtered.get(page * rows + i); String id = entry.getStringOr("id", "");
                int y = top + 74 + i * 30;
                var props=entry.getCompoundOrEmpty("properties");
                String label = id + " / " + entry.getStringOr("category", "") + " / " + entry.getIntOr("x", 0) + "×" + entry.getIntOr("y", 0) + "×" + entry.getIntOr("z", 0)
                    +(props.contains("generator")?" / "+EasyBuildScreen.option("type",props.getCompoundOrEmpty("generator").getStringOr("type","")).getString()+" v"+props.getIntOr("variant",1):"");
                rowButtons.add(button(Component.literal(font.plainSubstrByWidth(label, panelWidth - 126)), left + 12, y, panelWidth - 112,
                        () -> {EasyBuildScreen.template(this);minecraft.gui.setScreen(null); request("preview " + id); }));
                rowButtons.add(button(tr("materials"), left + panelWidth - 94, y, 82, () -> request("materials " + id)));
            }
            int y = top + panelHeight - 34;
            rowButtons.add(button(Component.literal("<"), left + 12, y, 28, () -> { page--; rebuildRows(); }));
            rowButtons.add(button(Component.literal(">"), left + 44, y, 28, () -> { page++; rebuildRows(); }));
            rowButtons.add(button(tr("back"), left + panelWidth - 84, y, 72, this::onClose));
            rowButtons.add(button(tr("easy_build"),left+panelWidth-198,y,108,EasyBuildScreen::open));
        }
        @Override public void extractRenderState(GuiGraphicsExtractor graphics, int x, int y, float delta) {
            super.extractRenderState(graphics, x, y, delta);
            if (filtered.isEmpty()) graphics.text(font, tr("empty"), left + 12, top + 80, 0xffa7bbc6);
            graphics.text(font, (page + 1) + " / " + Math.max(1, (filtered.size() + rows - 1) / rows) + "  ·  " + filtered.size(), left + 84, top + panelHeight - 28, 0xffa7bbc6);
        }
    }

    public static final class Materials extends Panel {
        private final CompoundTag entry;
        private final Screen parent;
        private final List<String> lines;
        private int page, rows;
        public Materials(CompoundTag entry, Screen parent) {
            super("materials"); this.entry = entry; this.parent = parent;
            CompoundTag materials = entry.getCompoundOrEmpty("materials");
            lines = materials.keySet().stream().sorted().map(key -> materials.getIntOr(key, 0) + " × " + key).toList();
        }
        @Override protected void init() {
            super.init(); rows = Math.max(1, (panelHeight - 112) / 13);
            button(Component.literal("<"), left + 12, top + panelHeight - 32, 28, () -> { page = Math.max(0, page - 1); });
            button(Component.literal(">"), left + 44, top + panelHeight - 32, 28, () -> { page = Math.min(Math.max(0, (lines.size() - 1) / rows), page + 1); });
            button(tr("back"), left + panelWidth - 84, top + panelHeight - 32, 72, this::onClose);
        }
        @Override public void onClose() { minecraft.gui.setScreen(parent); }
        @Override public void extractRenderState(GuiGraphicsExtractor graphics, int x, int y, float delta) {
            super.extractRenderState(graphics, x, y, delta);
            graphics.text(font, entry.getStringOr("id", ""), left + 12, top + 44, 0xff58e4b7);
            for (int i = 0; i < rows && page * rows + i < lines.size(); i++) graphics.text(font, font.plainSubstrByWidth(lines.get(page * rows + i), panelWidth - 24), left + 12, top + 60 + i * 13, 0xffe6edf2);
            graphics.text(font, tr("material_note"), left + 12, top + panelHeight - 48, 0xffa7bbc6);
        }
    }

    public static final class Controls extends Panel {
        private Button confirm;
        public Controls() { super("placement"); }
        @Override protected void init() {
            super.init();
            int w = (panelWidth - 36) / 3, y = top + 91;
            String[] labels = {"X −1", "Y −1", "Z −1", "X +1", "Y +1", "Z +1"};
            int[][] offsets = {{-1,0,0},{0,-1,0},{0,0,-1},{1,0,0},{0,1,0},{0,0,1}};
            for (int i = 0; i < labels.length; i++) {
                int[] offset = offsets[i];
                button(Component.literal(labels[i]), left + 12 + i % 3 * (w + 6), y + i / 3 * 24, w,
                        () -> request("move " + offset[0] + " " + offset[1] + " " + offset[2]));
            }
            button(tr("rotate"), left + 12, y + 50, w, () -> request("rotate"));
            button(tr("mode"), left + 18 + w, y + 50, w, () -> {
                var p = preview; if (p != null) request("mode " + switch (p.mode()) { case "safe" -> "replace"; case "replace" -> "carve"; default -> "safe"; });
            });
            button(tr("refresh"), left + 24 + w * 2, y + 50, w, () -> request("refresh"));
            button(tr(generatedPreview?"variants":"home"),left+12,y+74,w,()->{if(generatedPreview)minecraft.gui.setScreen(new GeneratorScreen.Variants());else request("home");});
            button(tr("exact_position"),left+18+w,y+74,w,()->minecraft.gui.setScreen(new EditorScreens.Position()));
            button(tr("pick_position"),left+24+w*2,y+74,w,()->request("arm position"));
            confirm = button(tr("confirm"), left + 12, top + panelHeight - 34, w, () -> {
                var p = preview; if (p == null || !p.valid()) return;
                String token = p.token();
                minecraft.gui.setScreen(new ConfirmScreen(approved -> {
                    if (approved) { request("confirm " + token); minecraft.gui.setScreen(null); }
                    else minecraft.gui.setScreen(this);
                }, tr("confirm_title"), tr("confirm_message", p.id(), p.changes())));
            });
            button(tr("cancel"), left + 18 + w, top + panelHeight - 34, w, () -> { request("cancel"); minecraft.gui.setScreen(null); });
            button(tr("view_world"), left + 24 + w * 2, top + panelHeight - 34, w, () -> minecraft.gui.setScreen(null));
        }
        @Override public void tick() { confirm.active = preview != null && preview.valid(); }
        @Override public void extractRenderState(GuiGraphicsExtractor graphics, int x, int y, float delta) {
            super.extractRenderState(graphics, x, y, delta);
            var p = preview;
            if (p == null) { graphics.text(font, tr("no_preview"), left + 12, top + 46, 0xffff5d73); return; }
            graphics.text(font, font.plainSubstrByWidth(p.id() + " / " + p.rotation() + "° / " + tr("option_mode_"+p.mode()).getString(), panelWidth - 24), left + 12, top + 44, 0xffe6edf2);
            graphics.text(font, tr("summary", p.changes(), p.blockers()), left + 12, top + 58, p.blockers() > 0 ? 0xffff5d73 : 0xff58e4b7);
            graphics.text(font, p.min().toShortString() + " · " + Math.max(0, (p.expires() - System.currentTimeMillis()) / 1000) + " s", left + 12, top + 72, 0xffa7bbc6);
            if(panelHeight >= 290) {
                graphics.text(font, tr("legend_place"), left + 12, top + 194, 0xff58e4b7);
                graphics.text(font, tr("legend_replace"), left + 12, top + 208, 0xffffb347);
                graphics.text(font, tr("legend_blocked"), left + 12, top + 222, 0xffff5d73);
                graphics.text(font, tr("legend_erase"), left + 12, top + 236, 0xff65c9ff);
            }
        }
    }
}
