package miracle.settings;
import arc.Core;
import arc.graphics.Color;
import arc.scene.ui.Label;
import arc.scene.ui.layout.Table;
import mindustry.Vars;
import mindustry.gen.Icon;
import mindustry.ui.Styles;
import mindustry.ui.dialogs.BaseDialog;
import miracle.ui.UIConstructor;
public class MiracleSettings {
    private static final String prefix="miracle.";
    private MiracleSettings() {}
    public static boolean bool(String key,boolean def){return Core.settings.getBool(prefix+key,def);}
    public static int integer(String key,int def){return Core.settings.getInt(prefix+key,def);}
    public static float number(String key,float def){return Core.settings.getFloat(prefix+key,def);}
    public static void init() {
        if(Vars.headless) return;
        Vars.ui.settings.addCategory("Miracle",Icon.settings,table->table.button("Open settings",Icon.settings,Styles.flatt,46f,MiracleSettings::show).growX().row());
    }
    private static void show() {
        BaseDialog dialog=new BaseDialog("[accent]Miracle");
        dialog.addCloseButton();
        Table body=new Table();
        body.top().left();
        section(body,"Schematic panel","Customize the schematic panel and icon grid");
        slider(body,"Icon size",24f,112f,4f,"schematic-icon-size",48f);
        slider(body,"Grid columns",2f,5f,1f,"schematic-columns",5f);
        slider(body,"Cell spacing",0f,18f,1f,"schematic-spacing",5f);
        check(body,"Show schematic panel","schematic-panel",true);
        section(body,"Movement","Player movement options");
        check(body,"Snap rotation to 90 degrees","move-snap",false);
        check(body,"Instant stop","move-instant-stop",false);
        section(body,"Interface","Additional interface features");
        body.button("Open UI Constructor",Icon.move,Styles.flatt,46f,UIConstructor::open).growX().pad(5f).row();
        check(body,"Show player cursors","player-cursors",true);
        check(body,"Show block information","block-overlay",true);
        dialog.cont.add(body).width(620f).pad(8f);
        dialog.show();
    }
    private static void section(Table table,String title,String subtitle) {
        table.add(title).color(Color.valueOf("ffc66d")).fontScale(1.25f).left().padTop(12f).row();
        table.add(subtitle).color(Color.lightGray).left().padBottom(6f).row();
        table.image().color(Color.valueOf("454b59")).height(2f).growX().padBottom(8f).row();
    }
    private static void check(Table table,String title,String key,boolean def) {
        table.check(title,bool(key,def),value->{Core.settings.put(prefix+key,value);Core.settings.forceSave();}).left().pad(5f).row();
    }
    private static void slider(Table table,String title,float min,float max,float step,String key,float def) {
        Table row=new Table();
        row.add(title).left().width(170f);
        Label value=row.add(String.valueOf(number(key,def))).right().width(50f).get();
        row.slider(min,max,step,number(key,def),v->{Core.settings.put(prefix+key,v);value.setText(String.valueOf((int)v));Core.settings.forceSave();}).growX();
        table.add(row).growX().pad(5f).row();
    }
}
