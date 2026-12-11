package planetaryprotector.structure;
import com.thizthizzydizzy.dizzyengine.ResourceManager;
import planetaryprotector.game.Game;
import planetaryprotector.game.GameState;
public class SkyscraperDecal{
    public final Object topLayerKey = new Object();
    public final Object frontLayerKey = new Object();
    public final int x;
    public final int y;
    public final Type type;
    public final int variant;
    public SkyscraperDecal(int x, int y, Type type, int variant){
        if(variant>=type.variants||variant<0)throw new IllegalArgumentException("Invalid skyscraper decal variant: "+type.toString()+" "+variant);
        this.x = x;
        this.y = y;
        this.type = type;
        this.variant = variant;
    }
    public GameState.Structure.Skyscraper.Decal save(){
        var decal = new GameState.Structure.Skyscraper.Decal();
        decal.x = x;
        decal.y = y;
        decal.type = type;
        decal.variant = variant;
        return decal;
    }
    public static SkyscraperDecal load(GameState.Structure.Skyscraper.Decal decal){
        return new SkyscraperDecal(decal.x, decal.y, decal.type, decal.variant);
    }
    public boolean conflictsWith(SkyscraperDecal decal){
        switch(type){
            case DUST:
                return false;
            case TOP:
                return decal.type==Type.TOP;
            case LEFT:
                if(decal.type==Type.LEFT){
                    return Math.abs(y-decal.y)<50;
                }
                if(decal.type==Type.WINDOW){
                    if(decal.y<y)return false;
                    if(decal.y>y+50)return false;
                    return decal.x<35;
                }
                return false;
            case RIGHT:
                if(decal.type==Type.RIGHT){
                    return Math.abs(y-decal.y)<50;
                }
                if(decal.type==Type.WINDOW){
                    if(decal.y<y)return false;
                    if(decal.y>y+50)return false;
                    return decal.x>65;
                }
                return false;
            case WINDOW:
                if(decal.type==Type.WINDOW)return decal.x==x&&decal.y==y;
                return decal.conflictsWith(this);//easier this way
        }
        return false;
    }
    boolean isValid(Skyscraper sky){
        switch(type){
            case DUST:
                return true;
            case LEFT:
                if(y<100)return false;
                if(y>100+(sky.floorCount-15)*Skyscraper.floorHeight)return false;
                return x==0;
            case RIGHT:
                if(y<100)return false;
                if(y>100+(sky.floorCount-15)*Skyscraper.floorHeight)return false;
                return x==50;
            case TOP:
                return x==0&&y==0;
            case WINDOW:
                if(y<100)return false;
                if(y>100+(sky.floorCount-1)*Skyscraper.floorHeight)return false;
                return true;
        }
        return true;
    }
    private static final java.util.HashMap<String, String> resolvedDecalPaths = new java.util.HashMap<>();
    private static int getThemedTexture(String file){
        String themedPath = "/textures/structures/skyscraper/decals/"+Game.theme.tex()+"/"+file;
        String resolved = resolvedDecalPaths.computeIfAbsent(themedPath, path -> {
            try(var in = ResourceManager.getInternalResource(path)){
                if(in!=null)return path;
            }catch(Exception ignored){}
            return "/textures/structures/skyscraper/decals/normal/"+file;
        });
        return ResourceManager.getTexture(resolved);
    }
    public int getTexture(){
        return switch(type){
            case LEFT, RIGHT, TOP -> getThemedTexture(type.tex+" "+(variant+1)+".png");
            case DUST -> ResourceManager.getTexture("/textures/structures/damage/"+(variant+1)+".png");
            case WINDOW -> getThemedTexture("windows.png");
        };
    }
    public void render(Skyscraper sky){
        type.render(this, sky);
    }
    public static enum Type{
        LEFT("left", 1){
            @Override
            void render(SkyscraperDecal decal, Skyscraper sky){
            }
        },
        RIGHT("right", 1){
            @Override
            void render(SkyscraperDecal decal, Skyscraper sky){
            }
        },
        TOP("top", 2){
            @Override
            void render(SkyscraperDecal decal, Skyscraper sky){
            }
        },
        DUST("dust", 10){
            @Override
            void render(SkyscraperDecal decal, Skyscraper sky){
            }
        },
        WINDOW("window", 30){
            @Override
            void render(SkyscraperDecal decal, Skyscraper sky){
            }
        };
        public final String tex;
        public final int variants;
        private Type(String tex, int variants){
            this.tex = tex;
            this.variants = variants;
        }
        abstract void render(SkyscraperDecal decal, Skyscraper sky);
    }
}
