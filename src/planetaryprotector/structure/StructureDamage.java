package planetaryprotector.structure;
import com.thizthizzydizzy.dizzyengine.ResourceManager;
import planetaryprotector.game.GameState;
public class StructureDamage{
    private final Structure structure;
    public final Object layerKey1 = new Object();
    public final Object layerKey2 = new Object();
    public float opacity = 1;
    public float x,y;
    public final float size;
    public int tex1;
    public int tex2;
    public StructureDamage(Structure structure, float x, float y){
        this(structure, x, y, 50);
    }
    public StructureDamage(Structure structure, float x, float y, float size){
        this(structure, x, y, size, 1, structure.game.rand.nextInt(10), structure.game.rand.nextInt(10));
    }
    public StructureDamage(Structure structure, float x, float y, float size, float opacity, int tex1, int tex2){
        this.x = x;
        this.y = y;
        this.structure = structure;
        this.size = size;
        this.opacity = opacity;
        this.tex1 = tex1;
        this.tex2 = tex2;
    }
    public int getTexture1(){
        return ResourceManager.getTexture("/textures/structures/damage/"+(tex1+1)+".png");
    }
    public int getTexture2(){
        return ResourceManager.getTexture("/textures/structures/damage/"+(tex2+1)+".png");
    }
    public void render(){
    }
    public GameState.Structure.Damage save(){
        GameState.Structure.Damage damage = new GameState.Structure.Damage();
        damage.x = x;
        damage.y = y;
        damage.tex1 = tex1;
        damage.tex2 = tex2;
        damage.size = size;
        damage.opacity = opacity;
        return damage;
    }
    public static StructureDamage load(Structure s, GameState.Structure.Damage damage){
        return new StructureDamage(s, damage.x, damage.y, damage.size, damage.opacity, damage.tex1, damage.tex2);
    }
}