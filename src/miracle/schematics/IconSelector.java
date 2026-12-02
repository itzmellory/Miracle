package miracle.schematics;
import arc.Core;
import arc.scene.ui.Button;
import arc.scene.ui.Image;
import arc.scene.ui.ScrollPane;
import arc.scene.ui.TextField;
import arc.scene.ui.layout.Table;
import arc.scene.style.Drawable;
import arc.scene.style.TextureRegionDrawable;
import arc.util.Scaling;
import mindustry.Vars;
import mindustry.ctype.ContentType;
import mindustry.gen.Icon;
import mindustry.type.Item;
import mindustry.type.Liquid;
import mindustry.type.UnitType;
import mindustry.world.Block;
import mindustry.world.Category;
import mindustry.ui.Styles;
import mindustry.ui.dialogs.BaseDialog;
import arc.struct.Seq;
import java.util.function.BiConsumer;
public class IconSelector{
    private static class IconEntry{
        String group;
        String type;
        String name;
        Drawable drawable;
        IconEntry(String group,String type,String name,Drawable drawable){this.group=group;this.type=type;this.name=name;this.drawable=drawable;}
    }
    private IconSelector(){}
    public static void show(BiConsumer<String,String> selected){
        BaseDialog dialog=new BaseDialog("Select Icon");
        dialog.addCloseButton();
        Seq<String> groups=new Seq<>();
        Seq<IconEntry> all=new Seq<>();
        Seq<IconEntry> uiIcons=new Seq<>();
        addGroup(groups,"All Icons");
        for(Block block:Vars.content.blocks()){
            if(block==null||block.name.equals("air")||block.uiIcon==null||!block.uiIcon.found())continue;
            String group=blockGroup(block);
            if(group!=null)addEntry(groups,all,group,"block",block.name,new TextureRegionDrawable(block.uiIcon));
            boolean environment=block.isEnvironment()||block.isFloor()||block.isOverlay()||block.category==null||block.name.startsWith("ore-");
            if(environment)addEntry(groups,all,"Environment","block",block.name,new TextureRegionDrawable(block.uiIcon));
        }
        for(Item item:Vars.content.items())if(item.uiIcon!=null&&item.uiIcon.found())addEntry(groups,all,"Items","item",item.name,new TextureRegionDrawable(item.uiIcon));
        for(Liquid liquid:Vars.content.liquids())if(liquid.uiIcon!=null&&liquid.uiIcon.found())addEntry(groups,all,"Fluids","liquid",liquid.name,new TextureRegionDrawable(liquid.uiIcon));
        for(UnitType unit:Vars.content.units())if(unit.uiIcon!=null&&unit.uiIcon.found()&&!unit.isHidden())addEntry(groups,all,"Unit Types","unit",unit.name,new TextureRegionDrawable(unit.uiIcon));
        try{
            for(var entry:Icon.icons.entries()){
                if(entry.key==null||entry.value==null)continue;
                IconEntry icon=new IconEntry("UI Icons","ui",entry.key,entry.value);
                all.add(icon);
                uiIcons.add(icon);
            }
        }catch(Throwable ignored){}
        uiIcons.sort((a,b)->a.name.compareToIgnoreCase(b.name));
        if(!uiIcons.isEmpty()&&!groups.contains("UI Icons"))groups.add("UI Icons");
        TextField search=new TextField("");
        search.setMessageText("Search icon...");
        dialog.cont.add(search).growX().padBottom(10f).row();
        Table tabs=new Table();
        Table content=new Table();
        Table main=dialog.cont.table().grow().get();
        ScrollPane tabsPane=new ScrollPane(tabs);
        ScrollPane contentPane=new ScrollPane(content);
        main.add(tabsPane).width(200f).growY().left();
        main.add(contentPane).grow().left();
        final String[] current={"All Icons"};
        Runnable[] rebuildRef=new Runnable[1];
        Runnable rebuild=()->{
            tabs.clearChildren();
            tabs.top();
            for(String group:groups){
                var button=tabs.button(group,Styles.flatTogglet,()->{current[0]=group;if(rebuildRef[0]!=null)rebuildRef[0].run();}).growX().height(50f).get();
                button.setChecked(current[0].equals(group));
                tabs.row();
            }
            content.clearChildren();
            content.top().left();
            String query=search.getText().toLowerCase();
            int col=0;
            int maxCols=Math.max(6,(Core.graphics.getWidth()-200)/60);
            Seq<IconEntry> source=current[0].equals("All Icons")?all:all.select(e->e.group.equals(current[0]));
            for(IconEntry item:source){
                if(!query.isEmpty()&&!item.name.toLowerCase().contains(query))continue;
                Button button=new Button(Styles.cleari);
                Image image=new Image(item.drawable);
                image.setScaling(Scaling.fit);
                button.add(image).size(36f);
                button.clicked(()->{dialog.hide();selected.accept(item.type,item.name);});
                content.add(button).size(52f).pad(2f).tooltip(item.name);
                if(++col%maxCols==0)content.row();
            }
        };
        rebuildRef[0]=rebuild;
        search.changed(rebuild);
        rebuild.run();
        dialog.show();
    }
    private static void addGroup(Seq<String> groups,String group){if(!groups.contains(group))groups.add(group);}
    private static void addEntry(Seq<String> groups,Seq<IconEntry> all,String group,String type,String name,Drawable drawable){addGroup(groups,group);all.add(new IconEntry(group,type,name,drawable));}
    private static String blockGroup(Block block){
        if(block.category==Category.turret)return "Turrets";
        if(block.category==Category.production)return "Drills";
        if(block.category==Category.crafting)return "Crafting";
        if(block.category==Category.distribution)return "Distribution";
        if(block.category==Category.liquid)return "Liquids";
        if(block.category==Category.power)return "Power";
        if(block.category==Category.defense)return "Defense";
        if(block.category==Category.units)return "Units";
        if(block.category==Category.logic)return "Logic";
        if(block.category==Category.effect)return "Effect";
        return null;
    }
                                                                                                                                        }
