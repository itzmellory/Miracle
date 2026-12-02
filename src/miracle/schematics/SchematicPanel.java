package miracle.schematics;
import arc.Core;
import arc.graphics.Color;
import arc.scene.ui.Image;
import arc.scene.ui.ScrollPane;
import arc.scene.ui.TextField;
import arc.scene.ui.layout.Table;
import arc.struct.Seq;
import arc.util.Align;
import mindustry.Vars;
import mindustry.game.Schematic;
import mindustry.gen.Icon;
import mindustry.ui.Styles;
import mindustry.ui.dialogs.BaseDialog;
import mindustry.ui.dialogs.SchematicsDialog;
import miracle.settings.MiracleSettings;
public class SchematicPanel{
    public static class Entry{
        public String name="";
        public String iconType="";
        public String iconName="";
        public Schematic schematic;
    }
    public static class Slot{
        public String category;
        public int column,row;
        public String customName="";
        public String iconType="";
        public String iconName="";
        public boolean multi;
        public int sections=6;
        public Seq<Entry> entries=new Seq<>();
    }
    private static final String prefix="miracle.schematic.";
    private static final Seq<String> categories=new Seq<>();
    private static final Seq<Slot> slots=new Seq<>();
    private static Table root;
    private static int selectedCategory;
    private static boolean expanded=true;
    private static SchematicPanel instance;
    private SchematicPanel(){}
    public static void init(){
        if(Vars.headless)return;
        loadCategories();
        loadSlots();
        Vars.ui.hudGroup.fill(t->{
            root=t;
            t.top().right().margin(8f);
            t.visible(()->MiracleSettings.bool("schematic-panel",true)&&Vars.state.isPlaying());
            rebuild();
        });
    }
    private static void loadCategories(){
        categories.clear();
        int count=Core.settings.getInt(prefix+"category-count",4);
        for(int i=0;i<count;i++)categories.add(Core.settings.getString(prefix+"category-"+i,defaultCategory(i)));
        if(categories.isEmpty())categories.add("Main");
        selectedCategory=Math.min(selectedCategory,categories.size-1);
    }
    private static String defaultCategory(int i){return switch(i){case 0->"Main";case 1->"Defense";case 2->"Production";case 3->"Other";default->"Category "+(i+1);};}
    private static void loadSlots(){
        slots.clear();
        int rows=rows(),cols=cols();
        for(int cat=0;cat<categories.size;cat++)for(int row=0;row<rows;row++)for(int col=0;col<cols;col++)slots.add(readSlot(cat,row,col));
    }
    private static int rows(){return Math.max(1,Math.min(12,Core.settings.getInt(prefix+"rows",4)));}
    private static int cols(){return Math.max(1,Math.min(12,Core.settings.getInt(prefix+"columns",5)));}
    private static Slot readSlot(int cat,int row,int col){
        Slot slot=new Slot();slot.category=categories.get(cat);slot.row=row;slot.column=col;
        String raw=Core.settings.getString(slotKey(cat,row,col),"");
        if(raw.isEmpty())return slot;
        String[] parts=raw.split("\\|",-1);
        if(parts.length>0)slot.customName=decode(parts[0]);
        if(parts.length>1)slot.iconType=decode(parts[1]);
        if(parts.length>2)slot.iconName=decode(parts[2]);
        if(parts.length>3)slot.multi=Boolean.parseBoolean(parts[3]);
        if(parts.length>4)try{slot.sections=Math.max(2,Math.min(48,Integer.parseInt(parts[4])));}catch(Exception ignored){}
        if(parts.length>5){String[] entries=parts[5].split(";",-1);for(String entry:entries){if(entry.isEmpty()){slot.entries.add(new Entry());continue;}String[] data=entry.split(",",-1);Entry e=new Entry();e.name=data.length>0?decode(data[0]):"";e.iconType=data.length>1?decode(data[1]):"";e.iconName=data.length>2?decode(data[2]):"";e.schematic=findSchematic(e.name);slot.entries.add(e);}}
        return slot;
    }
    private static String encode(String s){return s==null?"":s.replace("%","%25").replace("|","%7C").replace(";","%3B").replace(",","%2C");}
    private static String decode(String s){return s.replace("%2C",",").replace("%3B",";").replace("%7C","|").replace("%25","%");}
    private static String slotKey(int cat,int row,int col){return prefix+"slot-"+cat+"-"+col+"-"+row;}
    private static Schematic findSchematic(String name){if(name==null||name.isEmpty())return null;final Schematic[] result={null};Vars.schematics.all().each(s->{if(s.name().equals(name))result[0]=s;});return result[0];}
    private static void save(Slot s){
        int cat=categories.indexOf(s.category);
        if(cat<0)cat=selectedCategory;
        StringBuilder b=new StringBuilder();b.append(encode(s.customName)).append('|').append(encode(s.iconType)).append('|').append(encode(s.iconName)).append('|').append(s.multi).append('|').append(s.sections).append('|');
        for(int i=0;i<s.entries.size;i++){if(i>0)b.append(';');Entry e=s.entries.get(i);if(e==null)continue;b.append(encode(e.name)).append(',').append(encode(e.iconType)).append(',').append(encode(e.iconName));}
        Core.settings.put(slotKey(cat,s.row,s.column),b.toString());Core.settings.forceSave();
    }
    private static Slot getSlot(int cat,int row,int col){for(Slot s:slots)if(categories.indexOf(s.category)==cat&&s.row==row&&s.column==col)return s;Slot s=readSlot(cat,row,col);slots.add(s);return s;}
    private static void rebuild(){
        if(root==null)return;root.clearChildren();
        Table wrapper=new Table();wrapper.background(Styles.black6).margin(8f);
        wrapper.button(expanded?Icon.rightOpen:Icon.leftOpen,Styles.cleari,()->{expanded=!expanded;rebuild();}).size(34f).right().row();
        if(expanded){
            Table categoryBar=new Table();
            for(int i=0;i<categories.size;i++){final int index=i;categoryBar.button(categories.get(i),Styles.flatTogglet,()->{selectedCategory=index;rebuild();}).checked(selectedCategory==i).size(92f,34f).pad(2f);}
            categoryBar.button(Icon.edit,Styles.cleari,()->editCategories()).size(34f).pad(2f);
            wrapper.add(categoryBar).left().row();
            wrapper.add(categories.get(selectedCategory)).color(Color.valueOf("ffc66d")).center().pad(5f).row();
            Table grid=new Table();float size=MiracleSettings.number("schematic-icon-size",48f);float buttonSize=MiracleSettings.number("schematic-button-size",60f);float spacing=MiracleSettings.number("schematic-spacing",3f);int columns=Math.max(1,Math.min(cols(),MiracleSettings.integer("schematic-columns",cols())));
            for(int row=0;row<rows();row++){for(int col=0;col<cols();col++){Slot slot=getSlot(selectedCategory,row,col);addSlotCell(grid,slot,size,buttonSize,spacing);if((col+1)%columns==0)grid.row();}if(cols()%columns!=0)grid.row();}
            ScrollPane pane=new ScrollPane(grid);pane.setFadeScrollBars(false);wrapper.add(pane).maxSize(Core.graphics.getWidth()*.48f,Core.graphics.getHeight()*.62f).row();
            Table footer=new Table();footer.button("Add category",Icon.add,Styles.flatt,()->addCategory()).growX().pad(2f);footer.button(Icon.settings,Styles.cleari,()->panelOptions()).size(38f);wrapper.add(footer).growX();
        }
        root.add(wrapper).right();
    }
    private static void addSlotCell(Table grid,Slot slot,float size,float buttonSize,float spacing){
        Table cell=new Table();Entry primary=slot.entries.isEmpty()?null:slot.entries.first();String title=slot.customName;
        if(title.isEmpty()&&primary!=null)title=primary.name;
        if(slot.multi){cell.button(b->{b.add(new Image(Icon.rightOpen)).size(size*.55f);},Styles.squarei,()->RadialMenu.show(slot,Core.input.mouseX(),Core.input.mouseY())).size(buttonSize).tooltip(title.isEmpty()?"Radial schematics":title);}
        else if(primary!=null&&primary.schematic!=null){cell.button(b->b.add(new SchematicsDialog.SchematicImage(primary.schematic)).size(size*.82f),Styles.squarei,()->Vars.control.input.useSchematic(primary.schematic)).size(buttonSize).tooltip(title);}
        else if(!slot.iconName.isEmpty()){cell.button(Icon.edit,Styles.squarei,()->editSlot(slot)).size(buttonSize).tooltip(title);}
        else cell.button(Icon.add,Styles.squarei,()->editSlot(slot)).size(buttonSize).tooltip("Add schematic");
        cell.row();cell.button(Icon.pencilSmall,Styles.cleari,()->editSlot(slot)).size(24f).padTop(1f);grid.add(cell).pad(spacing);
    }
    private static void editSlot(Slot slot){
        BaseDialog dialog=new BaseDialog("Edit schematic slot");dialog.addCloseButton();
        Table body=new Table();body.top().left();TextField name=new TextField(slot.customName);name.setMessageText("Custom slot name");body.add("Slot name").left().row();body.add(name).width(300f).padBottom(6f).row();
        body.button("Choose schematic",Icon.folder,Styles.flatt,()->{dialog.hide();showBrowser(slot,-1,()->editSlot(slot));}).growX().row();
        body.button("Choose custom icon",Icon.pencil,Styles.flatt,()->{dialog.hide();IconSelector.show((type,icon)->{slot.iconType=type;slot.iconName=icon;slot.customName=name.getText();save(slot);rebuild();editSlot(slot);});}).growX().row();
        body.check("Radial multi-schematic mode",slot.multi,v->{slot.multi=v;if(v&&slot.entries.isEmpty())slot.entries.add(new Entry());}).left().row();
        body.add("Radial sections: "+slot.sections).left().row();body.slider(2f,48f,1f,slot.sections,v->{slot.sections=(int)v;}).growX().row();
        body.button("Manage radial sections",Icon.list,Styles.flatt,()->{slot.customName=name.getText();save(slot);dialog.hide();editSections(slot);}).growX().row();
        body.button("Clear slot",Icon.trash,Styles.flatt,()->{slot.entries.clear();slot.customName="";slot.iconName="";slot.iconType="";slot.multi=false;save(slot);dialog.hide();rebuild();}).growX().row();
        body.button("Save",Icon.save,Styles.flatt,()->{slot.customName=name.getText();save(slot);dialog.hide();loadSlots();rebuild();}).growX().row();
        dialog.cont.add(body).width(380f).pad(8f);dialog.show();
    }
    private static void editSections(Slot slot){
        BaseDialog dialog=new BaseDialog("Radial menu sections");dialog.addCloseButton();Table list=new Table();ScrollPane pane=new ScrollPane(list);pane.setFadeScrollBars(false);
        Runnable[] rebuildList=new Runnable[1];rebuildList[0]=()->{list.clearChildren();for(int i=0;i<slot.sections;i++){final int index=i;Entry entry=slot.entries.size>i?slot.entries.get(i):new Entry();while(slot.entries.size<=i)slot.entries.add(new Entry());Table row=new Table();row.add("Slice "+(i+1)).width(70f).left();row.button(entry.name.isEmpty()?"Select schematic":entry.name,Styles.flatt,()->{dialog.hide();showBrowser(slot,index,()->editSections(slot));}).width(180f).height(42f);row.button(Icon.edit,Styles.cleari,()->{dialog.hide();IconSelector.show((type,icon)->{entry.iconType=type;entry.iconName=icon;save(slot);editSections(slot);});}).size(42f);row.button(Icon.trash,Styles.cleari,()->{slot.entries.set(index,new Entry());save(slot);rebuildList[0].run();}).size(42f);list.add(row).growX().row();}};
        dialog.cont.add(pane).size(540f,420f).row();dialog.cont.button("Back",Icon.left,Styles.flatt,()->{save(slot);dialog.hide();editSlot(slot);}).growX();rebuildList[0].run();dialog.show();
    }
    private static void showBrowser(Slot slot,int index,Runnable done){
        BaseDialog dialog=new BaseDialog("Schematics browser");dialog.addCloseButton();TextField search=new TextField();search.setMessageText("Search schematics");Table list=new Table();ScrollPane pane=new ScrollPane(list);pane.setFadeScrollBars(false);dialog.cont.add(search).growX().padBottom(8f).row();dialog.cont.add(pane).size(650f,480f);
        Runnable rebuildList=()->{list.clearChildren();int count=0;String query=search.getText().toLowerCase();for(Schematic schematic:Vars.schematics.all()){if(!schematic.name().toLowerCase().contains(query))continue;list.button(b->b.add(new SchematicsDialog.SchematicImage(schematic)).size(72f),Styles.squarei,()->{Entry entry=new Entry();entry.name=schematic.name();entry.schematic=schematic;if(index<0){slot.entries.clear();slot.entries.add(entry);}else{while(slot.entries.size<=index)slot.entries.add(new Entry());slot.entries.set(index,entry);}save(slot);dialog.hide();rebuild();if(done!=null)done.run();}).size(92f).pad(4f).tooltip(schematic.name());if(++count%5==0)list.row();}};
        search.changed(rebuildList);rebuildList.run();dialog.hidden(()->{});dialog.show();
    }
    private static void editCategories(){
        BaseDialog dialog=new BaseDialog("Schematic categories");dialog.addCloseButton();Table list=new Table();ScrollPane pane=new ScrollPane(list);dialog.cont.add(pane).size(420f,360f).row();
        Runnable rebuildList=()->{list.clearChildren();for(int i=0;i<categories.size;i++){final int index=i;TextField field=new TextField(categories.get(i));list.add(field).width(270f);list.button(Icon.save,Styles.cleari,()->{categories.set(index,field.getText());Core.settings.put(prefix+"category-"+index,field.getText());Core.settings.forceSave();rebuild();}).size(40f);list.button(Icon.trash,Styles.cleari,()->{categories.remove(index);Core.settings.put(prefix+"category-count",categories.size);for(int n=0;n<categories.size;n++)Core.settings.put(prefix+"category-"+n,categories.get(n));Core.settings.forceSave();dialog.hide();loadCategories();loadSlots();rebuild();editCategories();}).size(40f).row();}};
        dialog.cont.button("Add category",Icon.add,Styles.flatt,()->{categories.add("Category "+(categories.size+1));Core.settings.put(prefix+"category-count",categories.size);Core.settings.put(prefix+"category-"+(categories.size-1),categories.peek());Core.settings.forceSave();rebuildList.run();}).growX().row();dialog.cont.add(pane).size(420f,360f);rebuildList.run();dialog.show();
    }
    private static void addCategory(){categories.add("Category "+(categories.size+1));Core.settings.put(prefix+"category-count",categories.size);Core.settings.put(prefix+"category-"+(categories.size-1),categories.peek());Core.settings.forceSave();loadSlots();rebuild();}
    private static void panelOptions(){BaseDialog d=new BaseDialog("Schematic table layout");d.addCloseButton();d.cont.add("Rows: "+rows()).row();d.cont.slider(1f,12f,1f,rows(),v->{Core.settings.put(prefix+"rows",(int)v);Core.settings.forceSave();}).growX().row();d.cont.add("Columns: "+cols()).row();d.cont.slider(1f,12f,1f,cols(),v->{Core.settings.put(prefix+"columns",(int)v);Core.settings.forceSave();}).growX().row();d.cont.button("Apply",Icon.ok,Styles.flatt,()->{d.hide();loadSlots();rebuild();}).growX();d.show();}
                                                                                                                    }
