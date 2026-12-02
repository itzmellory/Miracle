package miracle.schematics;
import arc.Core;
import arc.graphics.Color;
import arc.scene.ui.Image;
import arc.scene.ui.Button;
import arc.scene.ui.ScrollPane;
import arc.scene.ui.TextField;
import arc.scene.ui.layout.Table;
import arc.struct.Seq;
import arc.util.serialization.JsonReader;
import arc.util.serialization.JsonValue;
import arc.util.Align;
import arc.util.Time;
import mindustry.Vars;
import mindustry.game.Schematic;
import mindustry.type.Item;
import mindustry.gen.Building;
import arc.util.Strings;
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
        public int categoryIndex;
        public int column,row;
        public String customName="";
        public String iconType="";
        public String iconName="";
        public Schematic schematic;
        public boolean multi;
        public int sections=6;
        public Seq<Entry> entries=new Seq<>();
    }
    private static final String prefix="euvi-slot-";
    private static final Seq<String> categories=new Seq<>();
    private static final Seq<Slot> slots=new Seq<>();
    private static Table root;
    private static Table previewTable;
    private static Slot lastHoveredSlot;
    private static final Seq<Button> hoverButtons=new Seq<>();
    private static final Seq<Slot> hoverSlots=new Seq<>();
    private static int selectedCategory;
    private static boolean expanded=Core.settings.getBool("euvi-schem-panel-expanded",false);
    private static SchematicPanel instance;
    private SchematicPanel(){}
    public static void reload(){loadCategories();loadSlots();rebuild();}
    public static void rebuildNow(){rebuild();}
    public static void init(){
        if(Vars.headless)return;
        loadCategories();
        loadSlots();
        Vars.ui.hudGroup.fill(t->{
            t.center();
            Table previewRoot=t.table().get();
            previewRoot.background(Styles.black6).margin(8f);
            previewTable=previewRoot;
            t.visible(()->MiracleSettings.bool("eui-ShowSchematicsPreview",true)&&MiracleSettings.bool("euvi-show-schematics-table",true)&&lastHoveredSlot!=null&&lastHoveredSlot.schematic!=null);
        });
        Vars.ui.hudGroup.fill(t->{
            root=t;
            t.top().right().margin(8f);
            t.visible(()->MiracleSettings.bool("euvi-show-schematics-table",true)&&Vars.state.isPlaying());
            rebuild();
            t.update(()->{Slot hovered=null;if(expanded){for(int i=0;i<hoverButtons.size;i++){if(hoverButtons.get(i).hasMouse()){hovered=hoverSlots.get(i);break;}}}if(hovered!=lastHoveredSlot){lastHoveredSlot=hovered;rebuildPreviewTable(hovered);}});
        });
    }
    private static void loadCategories(){
        categories.clear();
        int count=Math.max(1,Math.min(10,Core.settings.getInt("euvi-table-cols",5)));
        for(int i=0;i<count;i++)categories.add(Core.settings.getString("category"+i+"name","Category "+(i+1)));
        selectedCategory=Math.min(selectedCategory,categories.size-1);
    }
    private static String defaultCategory(int i){return "Category "+(i+1);}
    private static void loadSlots(){
        slots.clear();
        int rows=rows(),cols=cols();
        for(int cat=0;cat<categories.size;cat++)for(int row=0;row<rows;row++)for(int col=0;col<cols;col++)slots.add(readSlot(cat,row,col));
    }
    private static int rows(){return Math.max(1,Math.min(30,Core.settings.getInt("euvi-table-rows",4)));}
    private static int cols(){return Math.max(1,Math.min(30,Core.settings.getInt("euvi-table-cols",5)));}
    private static Slot readSlot(int cat,int row,int col){
        Slot slot=new Slot();slot.category=categories.get(cat);slot.categoryIndex=cat;slot.row=row;slot.column=col;
        String raw=Core.settings.getString(slotKey(cat,row,col),"");
        if(raw.isEmpty())return slot;
        try{
            JsonValue data=new JsonReader().parse(raw);
            slot.customName=data.getString("customName","");
            slot.iconType=data.getString("iconType","");
            slot.iconName=data.getString("iconName","");
            slot.multi=data.getBoolean("isMulti",false);
            slot.sections=Math.max(2,Math.min(48,data.getInt("sections",6)));
            String schematicName=data.getString("schematicName",null);
            slot.schematic=findSchematic(schematicName);
            JsonValue subs=data.get("subSchematics");
            if(subs!=null&&!subs.isNull())for(JsonValue sub:subs){
                if(sub==null||sub.isNull()){slot.entries.add((Entry)null);continue;}
                Entry entry=new Entry();entry.name=sub.getString("customName","");entry.iconType=sub.getString("iconType","");entry.iconName=sub.getString("iconName","");
                entry.schematic=findSchematic(sub.getString("schematicName",null));
                if(entry.name.isEmpty()&&entry.schematic!=null)entry.name=entry.schematic.name();
                slot.entries.add(entry);
            }
        }catch(Throwable ignored){}
        return slot;
    }
    private static String slotKey(int cat,int row,int col){return prefix+cat+"-"+col+"-"+row;}
    private static Schematic findSchematic(String name){if(name==null||name.isEmpty())return null;final Schematic[] result={null};Vars.schematics.all().each(s->{if(s.name().equals(name))result[0]=s;});return result[0];}
    private static String json(String value){if(value==null)return "null";return "\""+value.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r")+"\"";}
    private static void save(Slot slot){
        int cat=Math.max(0,Math.min(categories.size-1,slot.categoryIndex));slot.category=categories.get(cat);
        StringBuilder out=new StringBuilder();out.append("{\"schematicName\":").append(json(slot.schematic==null?null:slot.schematic.name()));
        out.append(",\"customName\":").append(json(slot.customName));out.append(",\"iconType\":").append(json(slot.iconType));out.append(",\"iconName\":").append(json(slot.iconName));
        out.append(",\"isMulti\":").append(slot.multi).append(",\"sections\":").append(slot.sections).append(",\"subSchematics\":[");
        for(int i=0;i<slot.entries.size;i++){if(i>0)out.append(',');Entry entry=slot.entries.get(i);if(entry==null){out.append("null");continue;}out.append("{\"schematicName\":").append(json(entry.schematic==null?null:entry.schematic.name()));out.append(",\"customName\":").append(json(entry.name));out.append(",\"iconType\":").append(json(entry.iconType));out.append(",\"iconName\":").append(json(entry.iconName)).append('}');}
        out.append("]}");Core.settings.put(slotKey(cat,slot.row,slot.column),out.toString());Core.settings.forceSave();
    }
    private static Slot getSlot(int cat,int row,int col){for(Slot s:slots)if(s.categoryIndex==cat&&s.row==row&&s.column==col)return s;Slot s=readSlot(cat,row,col);slots.add(s);return s;}
    private static void rebuild(){
        if(root==null)return;root.clearChildren();hoverButtons.clear();hoverSlots.clear();
        Table wrapper=new Table();wrapper.background(Styles.black6).margin(8f);wrapper.color.a=MiracleSettings.number("euvi-schem-opacity",100f)/100f;
        wrapper.button(expanded?Icon.rightOpen:Icon.leftOpen,Styles.cleari,()->{expanded=!expanded;Core.settings.put("euvi-schem-panel-expanded",expanded);Core.settings.forceSave();rebuild();}).size(34f).right().row();
        if(expanded){
            Table categoryBar=new Table();
            float buttonSize=MiracleSettings.number("euvi-toggle-size",60f);
            for(int i=0;i<categories.size;i++){final int index=i;String categoryName=categories.get(i);Button button=categoryBar.button(b->{b.add(new Image(Icon.book)).size(buttonSize*.6f);},Styles.clearTogglei,()->{selectedCategory=index;rebuild();}).size(buttonSize).tooltip(categoryName).get();button.setChecked(selectedCategory==i);}
            wrapper.add(categoryBar).left().row();
            arc.scene.ui.Label categoryLabel=wrapper.add(categories.get(selectedCategory)).width(categories.size*buttonSize).center().padTop(6f).padBottom(6f).get();categoryLabel.setAlignment(Align.center);categoryLabel.clicked(()->showCatNameDialog(selectedCategory));
            wrapper.row();
            Table grid=new Table();float size=MiracleSettings.number("euvi-icon-size",48f);float spacing=1f;int columns=cols();
            for(int row=0;row<rows();row++){for(int col=0;col<cols();col++){Slot slot=getSlot(selectedCategory,row,col);addSlotCell(grid,slot,size,buttonSize,spacing);if((col+1)%columns==0)grid.row();}}
            ScrollPane pane=new ScrollPane(grid);pane.setFadeScrollBars(false);wrapper.add(pane).maxSize(Core.graphics.getWidth()*.48f,Core.graphics.getHeight()*.62f).row();
        }
        root.add(wrapper).right();
    }
    private static void addSlotCell(Table grid,Slot slot,float size,float buttonSize,float spacing){
        arc.scene.style.Drawable custom=resolveIcon(slot.iconType,slot.iconName);
        String displayName=slot.customName;
        if(displayName.isEmpty()){if(slot.schematic!=null)displayName=slot.schematic.name();else if(custom!=null)displayName=slot.iconName;else if(slot.multi)displayName="Multi";}
        Table inner=new Table();
        boolean useIcon=MiracleSettings.bool("euvi-icon-mode",false);
        if(custom!=null&&useIcon)inner.add(new Image(custom)).size(size*.7f);
        else if(slot.schematic!=null)inner.add(new SchematicsDialog.SchematicImage(slot.schematic)).size(size*.65f);
        else if(custom!=null)inner.add(new Image(custom)).size(size*.7f);
        else if(slot.multi)inner.image(Icon.rightOpen).size(size*.7f);
        else inner.image(Icon.add).size(size*.7f);
        if(!displayName.isEmpty()){inner.row();inner.add(displayName).fontScale(.45f).color(Color.lightGray).padTop(2f).width(buttonSize*.9f).center();}
        final boolean[] longPressed={false};
        final boolean[] wasPressed={false};
        final float[] pressTime={0f};
        Button button=grid.button(b->{b.add(inner).size(buttonSize);},Styles.squarei,()->{
            if(slot.schematic==null&&!slot.multi&&custom==null){editSlot(slot);return;}
            if(slot.schematic==null&&!slot.multi&&custom==null){editSlot(slot);return;}
            if(slot.multi)RadialMenu.show(slot,Core.input.mouseX(),Core.input.mouseY());
            else if(slot.schematic!=null)Vars.control.input.useSchematic(slot.schematic);
        }).size(buttonSize).pad(spacing).tooltip(displayName).get();
        button.update(()->{
            boolean pressed=button.isPressed();
            if(pressed&&!wasPressed[0]){pressTime[0]=0f;longPressed[0]=false;}
            if(pressed){
                pressTime[0]+=Time.delta;
                if(pressTime[0]>35f&&!longPressed[0]){longPressed[0]=true;editSlot(slot);}
            }else pressTime[0]=0f;
            wasPressed[0]=pressed;
        });
        if(!Vars.mobile)button.clicked(arc.input.KeyCode.mouseRight,()->editSlot(slot));
        hoverButtons.add(button);hoverSlots.add(slot);
    }
    private static void rebuildPreviewTable(Slot slot){
        if(previewTable==null)return;
        previewTable.clearChildren();
        if(slot==null||slot.schematic==null||!MiracleSettings.bool("eui-ShowSchematicsPreview",true))return;
        Schematic schematic=slot.schematic;
        previewTable.add(new SchematicsDialog.SchematicImage(schematic)).maxSize(800f).row();
        mindustry.world.blocks.storage.CoreBlock.CoreBuild core=Vars.player==null?null:Vars.player.core();
        Table requirements=new Table();int[] count={0};
        schematic.requirements().each((item,amount)->{
            requirements.image(item.uiIcon).left();
            String amountText=core==null||Vars.state.rules.infiniteResources||core.items.has(item,amount)?"[lightgray]"+amount:"[scarlet]"+Math.min(core.items.get(item),amount)+"[lightgray]/"+amount;
            requirements.add(amountText).padLeft(2f).left().padRight(4f);
            if(++count[0]%4==0)requirements.row();
        });
        previewTable.add(requirements).row();
        float consumption=schematic.powerConsumption()*60f;
        float production=schematic.powerProduction()*60f;
        if(consumption!=0f||production!=0f){Table power=new Table();if(production!=0f){power.image(Icon.powerSmall).color(mindustry.graphics.Pal.powerLight).padRight(3f);power.add("+"+Strings.autoFixed(production,2)).color(mindustry.graphics.Pal.powerLight).left();if(consumption!=0f)power.add().width(15f);}if(consumption!=0f){power.image(Icon.powerSmall).color(mindustry.graphics.Pal.remove).padRight(3f);power.add("-"+Strings.autoFixed(consumption,2)).color(mindustry.graphics.Pal.remove).left();}previewTable.add(power);}
        previewTable.pack();
    }
    private static void showCatNameDialog(int index){
        BaseDialog dialog=new BaseDialog("Category Name");dialog.addCloseButton();TextField field=new TextField(categories.get(index));dialog.cont.add(field).width(300f).pad(10f).row();
        dialog.cont.button("Save",Styles.defaultt,()->{categories.set(index,field.getText());Core.settings.put("category"+index+"name",field.getText());Core.settings.forceSave();dialog.hide();rebuild();}).size(200f,50f).pad(10f);dialog.show();
    }
    public static arc.scene.style.Drawable iconDrawable(String type,String name){return resolveIcon(type,name);}
    private static arc.scene.style.Drawable resolveIcon(String type,String name){
        if(type==null||name==null||name.isEmpty())return null;
        if(type.equals("ui"))return Icon.icons.get(name);
        mindustry.ctype.ContentType contentType=switch(type){case "block"->mindustry.ctype.ContentType.block;case "item"->mindustry.ctype.ContentType.item;case "liquid"->mindustry.ctype.ContentType.liquid;case "unit"->mindustry.ctype.ContentType.unit;default->null;};
        if(contentType==null)return null;
        var content=Vars.content.getByName(contentType,name);
        if(content instanceof mindustry.ctype.UnlockableContent unlockable&&unlockable.uiIcon!=null&&unlockable.uiIcon.found())return new arc.scene.style.TextureRegionDrawable(unlockable.uiIcon);
        return null;
    }
    private static void editSlot(Slot slot){
        BaseDialog dialog=new BaseDialog("Schematic Slot");dialog.addCloseButton();Table split=new Table();Table left=new Table();Table right=new Table();split.add(left).top().left().padRight(30f);split.add(right).grow().center();
        TextField name=new TextField(slot.customName);name.setMessageText("Custom Name");name.changed(()->{slot.customName=name.getText();save(slot);});left.add("Name:").left().row();left.add(name).width(240f).padBottom(10f).row();
        left.button("Select Custom Icon",Styles.defaultt,()->{dialog.hide();IconSelector.show((type,icon)->{slot.iconType=type;slot.iconName=icon;slot.customName=name.getText();save(slot);editSlot(slot);});}).size(240f,45f).padBottom(8f).row();
        left.button(slot.multi?"Mode: Multi":"Mode: Solo",Styles.flatTogglet,()->{slot.multi=!slot.multi;slot.customName=name.getText();save(slot);dialog.hide();editSlot(slot);}).size(240f,45f).padBottom(8f).row();
        left.button(slot.multi?"Change Center Preview":"Change Schematic",Styles.defaultt,()->{slot.customName=name.getText();save(slot);dialog.hide();showBrowser(slot,-1,()->editSlot(slot));}).size(240f,45f).padBottom(8f).row();
        if(slot.multi){Table sectionRow=new Table();sectionRow.add("Sections:").padRight(8f);sectionRow.add(String.valueOf(slot.sections)).width(35f);sectionRow.slider(2f,48f,1f,slot.sections,v->{slot.sections=(int)v;save(slot);}).width(140f);left.add(sectionRow).growX().padBottom(8f).row();left.button("Manage Multi Schematics",Icon.list,Styles.defaultt,()->{slot.customName=name.getText();save(slot);dialog.hide();editSections(slot);}).size(240f,45f).padBottom(8f).row();}
        left.button("Clear Slot",Styles.defaultt,()->{slot.schematic=null;slot.entries.clear();slot.customName="";slot.iconType="";slot.iconName="";slot.multi=false;save(slot);dialog.hide();rebuild();}).size(240f,45f).padBottom(8f).row();
        right.background(Styles.black6);right.add("Preview").padBottom(10f).row();Table preview=new Table();preview.background(Styles.black6);
        if(slot.multi){float previewSize=220f;Table radial=new Table();radial.setSize(previewSize,previewSize);Table center=new Table();center.setSize(50f,50f);center.setPosition(85f,85f);center.background(Styles.black6);arc.scene.style.Drawable centerIcon=resolveIcon(slot.iconType,slot.iconName);if(centerIcon!=null)center.image(centerIcon).grow().pad(4f);else if(slot.schematic!=null)center.add(new SchematicsDialog.SchematicImage(slot.schematic)).grow().pad(4f);radial.addChild(center);int count=Math.min(slot.sections,12);for(int i=0;i<count;i++){Entry entry=i<slot.entries.size?slot.entries.get(i):null;if(entry==null)continue;Table item=new Table();item.setSize(42f,42f);double angle=Math.toRadians(i*360f/count);item.setPosition(110f+(float)Math.cos(angle)*75f-21f,110f+(float)Math.sin(angle)*75f-21f);arc.scene.style.Drawable icon=resolveIcon(entry.iconType,entry.iconName);if(icon!=null)item.image(icon).grow().pad(4f);else if(entry.schematic!=null)item.add(new SchematicsDialog.SchematicImage(entry.schematic)).grow().pad(4f);radial.addChild(item);}preview.add(radial).size(previewSize).row();preview.add(name.getText().isEmpty()?"<Radial Menu>":name.getText()).width(260f).wrap().center();}
        else if(slot.schematic!=null){preview.add(new SchematicsDialog.SchematicImage(slot.schematic)).maxSize(220f).row();preview.add(slot.customName.isEmpty()?slot.schematic.name():slot.customName).padTop(10f).wrap().width(220f).center();}
        else if(resolveIcon(slot.iconType,slot.iconName)!=null){preview.image(resolveIcon(slot.iconType,slot.iconName)).size(100f).row();preview.add(slot.customName.isEmpty()?slot.iconName:slot.customName).padTop(10f).wrap().width(220f).center();}
        else preview.add("<No Schematic Selected>").center();
        right.add(preview).minSize(300f,300f);dialog.cont.add(split).grow().fill();dialog.hidden(()->{slot.customName=name.getText();save(slot);rebuild();});dialog.show();
    }
    private static void editSections(Slot slot){
        BaseDialog dialog=new BaseDialog("Radial menu sections");dialog.addCloseButton();Table list=new Table();ScrollPane pane=new ScrollPane(list);pane.setFadeScrollBars(false);
        Runnable[] rebuildList=new Runnable[1];rebuildList[0]=()->{list.clearChildren();for(int i=0;i<slot.sections;i++){final int index=i;while(slot.entries.size<=i)slot.entries.add(new Entry());Entry entryValue=slot.entries.get(i);if(entryValue==null){entryValue=new Entry();slot.entries.set(i,entryValue);}final Entry entry=entryValue;Table row=new Table();row.add("Slice "+(i+1)).width(70f).left();TextField customName=new TextField(entry.name);customName.setMessageText("Custom Name");customName.changed(()->{entry.name=customName.getText();save(slot);});row.add(customName).width(120f).height(42f).padRight(5f);row.button(entry.schematic==null?"Select schematic":entry.schematic.name(),Styles.defaultt,()->{dialog.hide();showBrowser(slot,index,()->editSections(slot));}).width(150f).height(42f);row.button(Icon.edit,Styles.cleari,()->{dialog.hide();IconSelector.show((type,icon)->{entry.iconType=type;entry.iconName=icon;save(slot);editSections(slot);});}).size(42f);row.button(Icon.trash,Styles.cleari,()->{slot.entries.set(index,new Entry());save(slot);rebuildList[0].run();}).size(42f);list.add(row).growX().row();}};
        dialog.cont.add(pane).size(540f,420f).row();dialog.cont.button("Back",Icon.left,Styles.flatt,()->{save(slot);dialog.hide();editSlot(slot);}).growX();rebuildList[0].run();dialog.show();
    }
    private static void showBrowser(Slot slot,int index,Runnable done){
        BaseDialog dialog=new BaseDialog("Schematics browser");dialog.addCloseButton();TextField search=new TextField();search.setMessageText("Search schematics");Table list=new Table();ScrollPane pane=new ScrollPane(list);pane.setFadeScrollBars(false);dialog.cont.add(search).growX().padBottom(8f).row();dialog.cont.add(pane).grow().row();
        Runnable rebuildList=()->{list.clearChildren();int count=0;String query=search.getText().toLowerCase();for(Schematic schematic:Vars.schematics.all()){if(!schematic.name().toLowerCase().contains(query))continue;list.button(b->{b.add(new SchematicsDialog.SchematicImage(schematic)).size(250f);},Styles.squarei,()->{Entry entry=new Entry();entry.name=schematic.name();entry.schematic=schematic;if(index<0){slot.schematic=schematic;slot.customName=slot.customName.isEmpty()?schematic.name():slot.customName;}else{while(slot.entries.size<=index)slot.entries.add(new Entry());slot.entries.set(index,entry);}save(slot);dialog.hide();rebuild();if(done!=null)done.run();}).size(260f).pad(5f).tooltip(schematic.name());if(++count%3==0)list.row();}};
        search.changed(rebuildList);rebuildList.run();dialog.show();
    }
}
