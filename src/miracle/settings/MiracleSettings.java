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
public final class MiracleSettings{
    private static final String[] sections={"Schematic Table","UI Constructor","Better Unit Movement"};
    private static final boolean[] expanded={true,false,false};
    private MiracleSettings(){}
    public static boolean bool(String key,boolean def){return Core.settings.getBool(key,def);}
    public static int integer(String key,int def){return Core.settings.getInt(key,def);}
    public static float number(String key,float def){return Core.settings.getFloat(key,def);}
    public static void init(){
        if(Vars.headless)return;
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
            header.clicked(()->{expanded[index]=!expanded[index];rebuild(root);});
            root.add(header).growX().height(42f).padTop(4f).row();
            root.image().color(Color.valueOf("454b59")).height(2f).growX().padBottom(5f).row();
            if(!expanded[i])continue;
            Table body=new Table();
            body.left().top();
            if(i==0){
                check(body,"Show Schematic Table","euvi-show-schematics-table",true);
                slider(body,"Selector Opacity",10f,100f,5f,"euvi-schem-opacity",100f,"%");
                slider(body,"Grid Button Size",30f,100f,2f,"euvi-toggle-size",60f," px");
                slider(body,"Icon Size",10f,100f,2f,"euvi-icon-size",48f," px");
                slider(body,"Radial Menu Size",100f,500f,10f,"euvi-radial-size",250f," px");
                slider(body,"Grid Rows",1f,30f,1f,"euvi-table-rows",4f,"");
                slider(body,"Grid Columns",1f,30f,1f,"euvi-table-cols",5f,"");
                check(body,"Show Hover Preview","eui-ShowSchematicsPreview",true);
                check(body,"Show Icons","euvi-icon-mode",false);
                check(body,"Hover Selection (PC)","euvi-hover-selection",false);
                body.button("Clear Table Data",Icon.trash,Styles.flatt,MiracleSettings::confirmClear).growX().height(42f).pad(5f).row();
            }else if(i==1){
                body.button("Open UI Constructor",Icon.settings,Styles.flatt,UIConstructor::open).growX().height(44f).pad(5f).row();
            }else{
                check(body,"Instant 90-Degree Turning","euvi-move-snap",false);
                check(body,"No Unit Collision","euvi-move-nocoll",false);
                check(body,"Instant Stop (No Drift)","euvi-move-instastop",false);
            }
            root.add(body).growX().padLeft(12f).padBottom(8f).row();
        }
    }
    private static void check(Table table,String title,String key,boolean def){
        table.check(title,bool(key,def),value->{Core.settings.put(key,value);Core.settings.forceSave();}).left().pad(5f).row();
    }
    private static void slider(Table table,String title,float min,float max,float step,String key,float def,String suffix){
        Table row=new Table();
        row.add(title).left().width(170f);
        Label value=row.add(format(number(key,def))+suffix).right().width(65f).get();
        row.slider(min,max,step,number(key,def),v->{
            float rounded=Math.round(v/step)*step;
            Core.settings.put(key,rounded);
            value.setText(format(rounded)+suffix);
            Core.settings.forceSave();
            if(key.equals("euvi-table-rows")||key.equals("euvi-table-cols"))miracle.schematics.SchematicPanel.reload();else if(key.startsWith("euvi-"))miracle.schematics.SchematicPanel.rebuildNow();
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
            for(Object key:Core.settings.keys())if(String.valueOf(key).startsWith("euvi-slot-")||String.valueOf(key).startsWith("category"))keys.add(String.valueOf(key));
            for(String key:keys)Core.settings.remove(key);
            Core.settings.forceSave();
            dialog.hide();
            miracle.schematics.SchematicPanel.reload();
        }).size(160f,44f);
        dialog.show();
    }
                       }
