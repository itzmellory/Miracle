package miracle.schematics;
import arc.scene.ui.Image;
import arc.scene.ui.ScrollPane;
import arc.scene.ui.TextField;
import arc.scene.ui.layout.Table;
import arc.scene.style.TextureRegionDrawable;
import arc.util.Scaling;
import mindustry.Vars;
import mindustry.gen.Icon;
import mindustry.ui.Styles;
import mindustry.ui.dialogs.BaseDialog;
import java.util.function.BiConsumer;
public class IconSelector {
    private IconSelector() {}
    public static void show(BiConsumer<String,String> selected) {
        BaseDialog dialog=new BaseDialog("Select icon");
        dialog.addCloseButton();
        TextField search=new TextField();
        search.setMessageText("Search icons");
        Table list=new Table();
        ScrollPane pane=new ScrollPane(list);
        dialog.cont.add(search).growX().padBottom(8f).row();
        dialog.cont.add(pane).size(680f,480f);
        Runnable rebuild=()->{
            list.clear();list.top().left();
            String query=search.getText().toLowerCase();
            int col=0;
            for(var block:Vars.content.blocks()) if(block.uiIcon!=null&&block.uiIcon.found()&&block.name.toLowerCase().contains(query)) {
                add(list,new TextureRegionDrawable(block.uiIcon),block.name,"block",selected,dialog);
                if(++col%8==0) list.row();
            }
            for(var item:Vars.content.items()) if(item.uiIcon!=null&&item.uiIcon.found()&&item.name.toLowerCase().contains(query)) {
                add(list,new TextureRegionDrawable(item.uiIcon),item.name,"item",selected,dialog);
                if(++col%8==0) list.row();
            }
            for(var liquid:Vars.content.liquids()) if(liquid.uiIcon!=null&&liquid.uiIcon.found()&&liquid.name.toLowerCase().contains(query)) {
                add(list,new TextureRegionDrawable(liquid.uiIcon),liquid.name,"liquid",selected,dialog);
                if(++col%8==0) list.row();
            }
            for(var unit:Vars.content.units()) if(unit.uiIcon!=null&&unit.uiIcon.found()&&!unit.isHidden()&&unit.name.toLowerCase().contains(query)) {
                add(list,new TextureRegionDrawable(unit.uiIcon),unit.name,"unit",selected,dialog);
                if(++col%8==0) list.row();
            }
            for(var entry:Icon.icons.entries()) if(entry.key.toLowerCase().contains(query)) {
                var drawable=entry.value;
                var button=list.button(drawable,Styles.cleari,()->{dialog.hide();selected.accept("ui",entry.key);}).size(52f).pad(2f).tooltip(entry.key).get();
                if(++col%8==0) list.row();
            }
        };
        search.changed(rebuild);
        rebuild.run();
        dialog.show();
    }
    private static void add(Table table,TextureRegionDrawable drawable,String name,String type,BiConsumer<String,String> selected,BaseDialog dialog) {
        table.button(button->{
            Image image=new Image(drawable);
            image.setScaling(Scaling.fit);
            button.add(image).size(40f);
        },Styles.cleari,()->{dialog.hide();selected.accept(type,name);}).size(52f).pad(2f).tooltip(name);
    }
                    }
