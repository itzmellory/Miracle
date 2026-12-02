package miracle.schematics;
import arc.struct.IntSet;
import arc.struct.Seq;
import arc.struct.StringMap;
import mindustry.Vars;
import mindustry.game.Schematic;
import mindustry.world.blocks.ConstructBlock;
import mindustry.world.blocks.storage.CoreBlock;
public final class SchematicTools {
    private SchematicTools() {}
    public static Schematic create(int x, int y, int x2, int y2) {
        if (x == x2 && y == y2) return null;
        int minX=x2,minY=y2,maxX=x,maxY=y;
        boolean found=false;
        for(int cx=x;cx<=x2;cx++) for(int cy=y;cy<=y2;cy++) {
            var build=Vars.world.build(cx,cy);
            var block=build==null?null:build instanceof ConstructBlock.ConstructBuild?((ConstructBlock.ConstructBuild)build).current:build.block;
            if(build!=null&&block!=null&&(block.isVisible()||block instanceof CoreBlock)) {
                int top=block.size/2;
                int bottom=block.size%2==1?-block.size/2:-(block.size-1)/2;
                minX=Math.min(build.tileX()+bottom,minX);
                minY=Math.min(build.tileY()+bottom,minY);
                maxX=Math.max(build.tileX()+top,maxX);
                maxY=Math.max(build.tileY()+top,maxY);
                found=true;
            }
        }
        if(!found) return new Schematic(new Seq<>(),new StringMap(),1,1);
        int width=maxX-minX+1,height=maxY-minY+1;
        Seq<Schematic.Stile> tiles=new Seq<>();
        IntSet counted=new IntSet();
        for(int cx=x;cx<=x2;cx++) for(int cy=y;cy<=y2;cy++) {
            var build=Vars.world.build(cx,cy);
            var block=build==null?null:build instanceof ConstructBlock.ConstructBuild?((ConstructBlock.ConstructBuild)build).current:build.block;
            if(build==null||block==null||counted.contains(build.pos())||(!block.isVisible()&&!(block instanceof CoreBlock))) continue;
            Object config=build instanceof ConstructBlock.ConstructBuild?((ConstructBlock.ConstructBuild)build).lastConfig:build.config();
            try {
                tiles.add(new Schematic.Stile(block,build.tileX()-minX,build.tileY()-minY,config,build.rotation));
                counted.add(build.pos());
            } catch(Throwable ignored) {}
        }
        return new Schematic(tiles,new StringMap(),width,height);
    }
                  }
