package miracle.schematics;
import arc.Core;
import arc.graphics.Color;
import arc.scene.ui.Image;
import arc.scene.ui.Label;
import arc.scene.ui.ScrollPane;
import arc.scene.ui.TextField;
import arc.scene.ui.layout.Table;
import arc.struct.Seq;
import mindustry.Vars;
import mindustry.game.Schematic;
import mindustry.game.EventType.ClientLoadEvent;
import mindustry.gen.Icon;
import mindustry.ui.Styles;
import mindustry.ui.dialogs.BaseDialog;
import mindustry.ui.dialogs.SchematicsDialog;
import miracle.settings.MiracleSettings;
public class SchematicPanel {
    public static class Entry {
        public String name="";
        public String iconType="";
        public String iconName="";
        public Schematic schematic;
    }
    public static class Slot {
        public String category;
        public int column,row;
        public String customName="";
        public boolean multi;
        public int sections=8;
        public Seq<Entry> entries=new Seq<>();
    }
    private static final String key="miracle.schematic.";
    private static final Seq<String> categories=new Seq<>();
    private static final Seq<Slot> slots=new Seq<>();
    private static Table panel;
    private static BaseDialog editor;
    private static int selectedCategory;
    private SchematicPanel() {}
    public static void init() {
        if(Vars.headless) return;
        load();
        Vars.ui.hudGroup.fill(t->{
            panel=t;
            t.top().right().margin(8f);
            t.visible(()->MiracleSettings.bool("schematic-panel",true)&&Vars.state.isPlaying());
            rebuild();
        });
    }
    private static void load() {
        if(categories.isEmpty()) {
            categories.add("Main");
            categories.add("Defense");
            categories.add("Production");
            categories.add("Other");
        }
        slots.clear();
        for(int c=0;c<categories.size;c++) for(int row=0;row<5;row++) for(int col=0;col<5;col++) {
            Slot slot=new Slot();
            slot.category=categories.get(c);slot.column=col;slot.row=row;
            String name=Core.settings.getString(key+c+"."+row+"."+col,"");
            if(!name.isEmpty()) {
                Entry entry=new Entry();entry.name=name;
                Vars.schematics.all().each(s->{if(s.name().equals(name)) entry.schematic=s;});
                if(entry.schematic!=null) slot.entries.add(entry);
            }
            slots.add(slot);
        }
    }
    private static Slot slot(int category,int row,int col) {
        return slots.get(category*25+row*5+col);
    }
    private static void rebuild() {
        if(panel==null) return;
        panel.clear();
        Table tabs=new Table();
        for(int i=0;i<categories.size;i++) {
            final int index=i;
            tabs.button(categories.get(i),Styles.flatTogglet,()->{selectedCategory=index;rebuild();}).checked(selectedCategory==i).size(90f,34f);
        }
        panel.add(tabs).row();
        Table grid=new Table();
        int columns=MiracleSettings.integer("schematic-columns",5);
        float iconSize=MiracleSettings.number("schematic-icon-size",48f);
        float spacing=MiracleSettings.number("schematic-spacing",5f);
        for(int row=0;row<5;row++) for(int col=0;col<5;col++) {
            Slot value=slot(selectedCategory,row,col);
            Table cell=new Table();
            if(value.entries.isEmpty()) {
                cell.button(Icon.add,Styles.cleari,()->edit(value)).size(iconSize+16f).tooltip("Add schematic");
            } else {
                Entry entry=value.entries.first();
                cell.button(button->button.add(new SchematicsDialog.SchematicImage(entry.schematic)).size(iconSize,iconSize),Styles.cleari,()->{
                    if(value.multi&&value.entries.size>1) RadialMenu.show(value,Core.input.mouseX(),Core.input.mouseY());
                    else if(entry.schematic!=null) Vars.control.input.useSchematic(entry.schematic);
                }).size(iconSize+16f).tooltip(entry.name);
                cell.button(Icon.pencilSmall,Styles.cleari,()->edit(value)).size(20f).row();
            }
            grid.add(cell).pad(spacing);
            if((col+1)%columns==0) grid.row();
        }
        panel.add(grid).row();
        panel.button("Edit categories",Icon.edit,Styles.flatt,()->editCategories()).growX();
    }
    private static void edit(Slot slot) {
        BaseDialog dialog=new BaseDialog("Schematic slot");
        dialog.addCloseButton();
        TextField name=new TextField(slot.entries.isEmpty()?"":slot.entries.first().name);
        name.setMessageText("Schematic name");
        dialog.cont.add(name).growX().row();
        dialog.cont.check("Radial multi-schematic slot",slot.multi,v->{slot.multi=v;}).left().row();
        dialog.cont.add("Radial sections").left().row();
        dialog.cont.slider(2,48,1,slot.sections,v->slot.sections=(int)v).growX().row();
        dialog.cont.button("Choose schematic",Icon.folder,()->chooseSchematic(slot,dialog)).growX().row();
        dialog.cont.button("Save",Icon.save,()->{
            if(!slot.entries.isEmpty()) slot.entries.first().name=name.getText();
            Core.settings.put(key+selectedCategory+"."+slot.row+"."+slot.column,name.getText());
            Core.settings.forceSave();dialog.hide();load();rebuild();
        }).growX().row();
        dialog.cont.button("Clear slot",Icon.trash,()->{
            slot.entries.clear();Core.settings.remove(key+selectedCategory+"."+slot.row+"."+slot.column);
            Core.settings.forceSave();dialog.hide();rebuild();
        }).growX();
        dialog.show();
    }
    private static void chooseSchematic(Slot slot,BaseDialog parent) {
        BaseDialog choose=new BaseDialog("Choose schematic");
        choose.addCloseButton();
        TextField search=new TextField();search.setMessageText("Search schematics");
        Table list=new Table();
        ScrollPane pane=new ScrollPane(list);
        choose.cont.add(search).growX().row();choose.cont.add(pane).size(480f,400f);
        Runnable rebuildList=()->{
            list.clear();
            String query=search.getText().toLowerCase();
            Vars.schematics.all().each(s->{
                if(!s.name().toLowerCase().contains(query)) return;
                list.button(button->button.add(new SchematicsDialog.SchematicImage(s)).size(48f,48f),Styles.cleari,()->{
                    Entry entry=new Entry();entry.name=s.name();entry.schematic=s;
                    slot.entries.clear();slot.entries.add(entry);
                    Core.settings.put(key+selectedCategory+"."+slot.row+"."+slot.column,s.name());
                    Core.settings.forceSave();choose.hide();parent.hide();rebuild();
                }).size(64f).tooltip(s.name());
                list.add(s.name()).left().row();
            });
        };
        search.changed(rebuildList);rebuildList.run();choose.show();
    }
    private static void editCategories() {
        BaseDialog d=new BaseDialog("Schematic categories");
        d.addCloseButton();
        for(int i=0;i<categories.size;i++) {
            final int idx=i;
            TextField field=new TextField(categories.get(i));
            d.cont.add(field).width(260f);
            d.cont.button(Icon.save,()->{categories.set(idx,field.getText());rebuild();}).size(42f).row();
        }
        d.cont.button("Add category",Icon.add,()->{categories.add("Category "+(categories.size+1));rebuild();d.hide();editCategories();}).growX();
        d.show();
    }
}
