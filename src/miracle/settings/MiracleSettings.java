package miracle.settings;
import arc.Core;
import arc.graphics.Color;
import arc.scene.ui.Label;
import arc.scene.ui.TextButton;
import arc.scene.ui.layout.Table;
import mindustry.Vars;
import mindustry.gen.Icon;
import mindustry.ui.Styles;
import mindustry.ui.dialogs.BaseDialog;
import miracle.ui.UIConstructor;
public final class MiracleSettings {
    private static final String prefix="miracle.";
    private static final String[] sections={"Schematic Table","UI Constructor","Better Unit Movement"};
    private static final boolean[] expanded={true,false,false};
    private static String expandedKey(int index){return prefix+"settings.category."+index+".expanded";}
    private MiracleSettings(){}
    public static boolean bool(String key,boolean def){return Core.settings.getBool(prefix+key,def);}
    public static int integer(String key,int def){return Core.settings.getInt(prefix+key,def);}
    public static float number(String key,float def){
        Object value=Core.settings.get(prefix+key,Float.valueOf(def));
        return value instanceof Number?((Number)value).floatValue():def;
    }
    public static void init(){
        if(Vars.headless)return;
        for(int i=0;i<expanded.length;i++)expanded[i]=Core.settings.getBool(expandedKey(i),i==0);
        Vars.ui.settings.addCategory("Miracle",Icon.settings,settings->{
            Table root=new Table();
            root.top().left();
            rebuild(root);
            settings.add(root).growX().top().left();
        });
    }
    private static void rebuild(Table root){
        root.clearChildren();
        for(int i=0;i<sections.length;i++){
            final int index=i;
            TextButton header=new TextButton((expanded[i]?"▼ ":"▶ ")+sections[i],Styles.flatt);
            header.left();
            header.clicked(()->{expanded[index]=!expanded[index];Core.settings.put(expandedKey(index),expanded[index]);Core.settings.forceSave();rebuild(root);});
            root.add(header).growX().height(42f).padTop(4f).row();
            root.image().color(Color.valueOf("454b59")).height(2f).growX().padBottom(5f).row();
            if(!expanded[i])continue;
            Table body=new Table();
            body.left().top();
            switch(i){
                case 0->{
                    check(body,"Show Schematic Table","schematic-panel",true);
                    slider(body,"Icon Size",16f,96f,2f,"schematic-icon-size",48f," px");
                    slider(body,"Cell Size",30f,100f,2f,"schematic-button-size",60f," px");
                    slider(body,"Rows",1f,12f,1f,"schematic.rows",4f,"");
                    slider(body,"Columns",1f,12f,1f,"schematic.columns",5f,"");
                    body.button("Open Schematic Table",Icon.grid,Styles.flatt,()->Vars.ui.showInfo("Use the schematic table in the in-game HUD." )).growX().height(42f).pad(5f).row();
                    body.button("Clear Schematic Table Data",Icon.trash,Styles.flatt,MiracleSettings::confirmClear).growX().height(42f).pad(5f).row();
                }
                case 1->{
                    body.button("Open UI Constructor",Icon.settings,Styles.flatt,UIConstructor::open).growX().height(44f).pad(5f).row();
                }
                case 2->{
                    check(body,"Instant 90-Degree Turning","move-snap",false);
                    check(body,"No Unit Collision","move-nocollision",false);
                    check(body,"Instant Stop (No Drift)","move-instant-stop",false);
                }
            }
            root.add(body).growX().padLeft(12f).padBottom(8f).row();
        }
    }
    private static void check(Table table,String title,String key,boolean def){
        table.check(title,bool(key,def),value->{Core.settings.put(prefix+key,value);Core.settings.forceSave();}).left().pad(5f).row();
    }
    private static void slider(Table table,String title,float min,float max,float step,String key,float def,String suffix){
        Table row=new Table();
        row.add(title).left().width(150f);
        Label value=row.add(format(number(key,def))+suffix).right().width(65f).get();
        row.slider(min,max,step,number(key,def),v->{
            float rounded=Math.round(v/step)*step;
            Core.settings.put(prefix+key,rounded);
            value.setText(format(rounded)+suffix);
            Core.settings.forceSave();
            if(key.startsWith("schematic."))Vars.ui.hudGroup.invalidateHierarchy();
        }).growX().padLeft(8f);
        table.add(row).growX().pad(5f).row();
    }
    private static String format(float value){return value==(int)value?Integer.toString((int)value):Float.toString(value);}
    private static void confirmClear(){
        BaseDialog dialog=new BaseDialog("Clear Schematic Table");
        dialog.addCloseButton();
        dialog.cont.add("Clear all saved schematic slots and categories?").wrap().width(360f).pad(10f).row();
        dialog.cont.button("Clear",Icon.trash,Styles.flatt,()->{
            arc.struct.Seq<String> keys=new arc.struct.Seq<>();
            for(Object key:Core.settings.keys())if(String.valueOf(key).startsWith("miracle.schematic."))keys.add(String.valueOf(key));
            for(String key:keys)Core.settings.remove(key);
            Core.settings.forceSave();
            dialog.hide();
        }).size(160f,44f);
        dialog.show();
    }
}
