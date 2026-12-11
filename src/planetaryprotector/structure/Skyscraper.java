package planetaryprotector.structure;
import com.thizthizzydizzy.dizzyengine.graphics.Renderer;
import com.thizthizzydizzy.dizzyengine.graphics.composite.CompositeLayer;
import com.thizthizzydizzy.dizzyengine.graphics.mesh.Mesh;
import com.thizthizzydizzy.dizzyengine.graphics.mesh.builder.AxialQuadMeshBuilder;
import com.thizthizzydizzy.dizzyengine.world.flat.object.ThreeQuarterWorldObject;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import planetaryprotector.Options;
import planetaryprotector.enemy.Enemy;
import planetaryprotector.enemy.EnemyAlien;
import planetaryprotector.friendly.Worker;
import planetaryprotector.game.Action;
import planetaryprotector.game.Game;
import planetaryprotector.game.GameState;
import planetaryprotector.menu.MenuGame;
import planetaryprotector.particle.Particle;
import planetaryprotector.particle.ParticleEffectType;
import planetaryprotector.structure.task.TaskSkyscraperAddFloor;
public class Skyscraper extends Structure implements StructureDemolishable{
    public static final int floorHeight = 10;
    public int floorCount = 0;
    public boolean falling;
    public boolean right = true;
    //public int fallen; // Y value should not change
    public static final int maxHeight = 100;
    private boolean falled = false;
    private int distanceFallen = 0;
    public double pop = 0;
    public int fallSpeed = 3;
    private ArrayList<SkyscraperDecal> decals = new ArrayList<>();
    public Skyscraper(Game game, int x, int y, int floors){
        super(StructureType.SKYSCRAPER, game, x, y, 100, 100);
        this.floorCount = floors;
        //briefly make it not static to supress the warning
        setStatic(false);
        setSize(new Vector3f(100, 100, getStructureHeight()));
        setStatic(!game.hideSkyscrapers);
    }
    @Override
    public void tick(){
        if(!falling&&!falled){
            super.tick();
        }
        pop *= 1.000001;
        if(pop>getMaxPop()){
            pop = getMaxPop();
        }
        if(falling){
            right = !right;
            float dx = right?1:-1;
            setPosition(getPosition().add(dx, 0, -fallSpeed));
            for(StructureDamage damage : damages){
                damage.x += dx;
            }
            distanceFallen += fallSpeed;
            float frontY = getPosition().y+getSize().y/2;
            for(Iterator<Particle> it = fires.iterator(); it.hasNext();){
                Particle fire = it.next();
                Vector3f firePos = fire.getPosition().add(dx, 0, -fallSpeed);
                fire.setPosition(firePos);
                // Façade fire billboards are shifted along the view ray to render in front of the wall.
                float fireGroundZ = Math.max(0, firePos.y-frontY)/game.getShearFactor();
                if(firePos.z<=fireGroundZ){
                    it.remove();
                    fire.fading = true;
                }
            }
            var center = getPosition();
            var footprint = getSize();
            for(int i = 0; i<Options.options.particles*4+1; i++){
                float sx = center.x-footprint.x/2+game.rand.nextInt((int)footprint.x);
                float sy = center.y-footprint.y/2+game.rand.nextInt((int)footprint.y);
                Particle smoke = new Particle(game, (int)sx, (int)sy, ParticleEffectType.SMOKE, 1);
                // The legacy renderer doubled the 50-unit particle dimensions.
                smoke.setSize(new Vector3f(100));
                // Carry dust past the front edge and lift the front of the cloud along the view ray.
                float smokeHeight = Math.max(0, sy-center.y);
                smoke.setPosition(new Vector3f(sx, sy+5+smokeHeight*game.getShearFactor(), smokeHeight));
                game.addParticleEffect(smoke);
            }
            var bbox = getAxisAlignedBoundingBox();
            for(Worker worker : game.workers){
                if(worker.x+worker.width>bbox.min.x&&worker.x<bbox.max.x&&worker.y+worker.height>bbox.min.y&&worker.y<bbox.max.y){
                    worker.dead = true;
                }
            }
            for(Enemy alien : game.enemies){
                if(alien instanceof EnemyAlien&&alien.x+alien.width>bbox.min.x&&alien.x<bbox.max.x&&alien.y+alien.height>bbox.min.y&&alien.y<bbox.max.y){
                    alien.dead = true;
                }
            }
        }
        if(falling&&distanceFallen>=floorHeight*floorCount){
            damages.clear();
            updateCompositeState();
            clearFires();
            fire = 0;
            fireIncreaseRate = 0;
            distanceFallen = 0;
            falling = false;
            falled = true;
            int finalX = (int)getPosition().x+(right?0:1);
            game.replaceStructure(this, new Wreck(game, finalX, (int)getPosition().y, floorCount*floorHeight));
        }
    }
    @Override
    public void destroy(){
        if(!falling&&!falled){
            falling = true;
            setStatic(false);
        }
    }
//    @Override
//    public void renderBackground(){
//        Renderer.setColor(1, 1, 1, 1);
//        Renderer.fillRect(x, y, x+width, y+height, StructureType.WRECK.getTexture());
//        double fallenPercent = distanceFallen/(floorHeight*(floorCount+0D));
//        Renderer.setColor(1, 1, 1, 1-distanceFallen);
//        Renderer.fillRect(x, y, x+width, y+height, StructureType.EMPTY_PLOT.getTexture());
//        Renderer.setColor(1, 1, 1, 1);
//    }
//    @Override
//    public void drawOverlay(){
//        Renderer.fillRect(x, y-getStructureHeight(), x+width, y+height, 0);
//    }
//    @Override
//    public void render(){
//        Renderer.setColor(1, 1, 1, game.hideSkyscrapers?.2f:1);
//        if(falled){
//            Renderer.fillRect(x, y, x+width, y+height, StructureType.WRECK.getTexture());
//            return;
//        }
//        if(falling){
//            Renderer.bound(x, y-(floorHeight*floorCount)+distanceFallen, x+width, y+height);
//            Renderer.translate(0, distanceFallen);
//        }
//        for(int i = 0; i<floorCount; i++){
//            boolean l = true, r = true, t = true;
//            FOR:
//            for(SkyscraperDecal d : decals){
//                switch(d.type){
//                    case TOP:
//                        t = false;
//                        break;
//                    case LEFT:
//                        int floorMin = floorCount-(d.y/10-5);
//                        int floorMax = floorCount-(d.y/10-9);
//                        if(i>=floorMin&&i<=floorMax)l = false;
//                        break;
//                    case RIGHT:
//                        floorMin = floorCount-(d.y/10-5);
//                        floorMax = floorCount-(d.y/10-9);
//                        if(i>=floorMin&&i<=floorMax)r = false;
//                        break;
//                    case WINDOW:
//                    case DUST:
//                        break FOR;
//                }
//            }
//            if(l&&r)Renderer.fillRect(x, y-(floorHeight*(i+1))+height, x+width, y-(floorHeight*i)+height, type.getTexture(), 0, 10/11f, 1, 1);//front face only
//            else if(l){
//                Renderer.fillRect(x, y-(floorHeight*(i+1))+height, x+width/2, y-(floorHeight*i)+height, type.getTexture(), 0, 10/11f, .5f, 1);//front face only
//            }else if(r){
//                Renderer.fillRect(x+width/2, y-(floorHeight*(i+1))+height, x+width, y-(floorHeight*i)+height, type.getTexture(), 0.5f, 10/11f, 1, 1);//front face only
//            }
//            if(i==floorCount-1){
//                if(t)Renderer.fillRect(x, y-(floorHeight*(i+1)), x+width, y-(floorHeight*(i+1))+height, type.getTexture(), 0, 0, 1, 10/11f);//top face
//            }
//        }
//        for(SkyscraperDecal decal : decals){
//            decal.render(this);
//        }
//        Renderer.setColor(1, 1, 1, 1);
//        renderDamages();
//        if(falling){
//            Renderer.unTranslate();
//            Renderer.unBound();
//        }
//    }
    @Override
    protected void fakeDrawBar(float percent, float r, float g, float b){
        if(falling)return;
        super.fakeDrawBar(percent, r, g, b);
    }
    @Override
    public boolean onDamage(int x, int y){
        pop *= 0.95;
        return super.onDamage(x, y);
    }
    @Override
    public GameState.Structure save(){
        var state = super.save();
        state.skyscraper = new GameState.Structure.Skyscraper();
        state.skyscraper.floors = floorCount;
        state.skyscraper.falling = falling;
        state.skyscraper.fallen = distanceFallen;
        state.skyscraper.falled = falled;
        state.skyscraper.population = pop;
        for(SkyscraperDecal decal : decals)state.skyscraper.decals.add(decal.save());
        return state;
    }
    public static Skyscraper loadSpecific(GameState.Structure state, Game game, int x, int y){
        Skyscraper sky = new Skyscraper(game, x, y, state.skyscraper.floors);
        sky.falling = state.skyscraper.falling;
        sky.distanceFallen = state.skyscraper.fallen;
        sky.falled = state.skyscraper.falled;
        if(sky.falling){
            sky.setStatic(false);
            sky.setPosition(sky.getPosition().add(0, 0, -sky.distanceFallen));
        }
        sky.pop = state.skyscraper.population;
        for(var decal : state.skyscraper.decals){
            sky.decals.add(SkyscraperDecal.load(decal));
        }
        sky.updateCompositeState();
        return sky;
    }
    public int getMaxPop(){
        int pop = 0;
        pop += game.popPerFloor*floorCount;
        pop -= game.popPerFloor*damages.size()*floorCount/5;
        pop = Math.max(0, pop);
        return pop;
    }
    public int addPop(int amount){
        while(pop<getMaxPop()&&amount>0){
            amount--;
            pop++;
        }
        return amount;
    }
    @Override
    public String getName(){
        return floorCount+" Floor Skyscraper";
    }
    @Override
    public void getDebugInfo(ArrayList<String> data){
        super.getDebugInfo(data);
        data.add("Floor Count: "+floorCount);
        data.add("Falling: "+falling);
        data.add("Right: "+right);
        data.add("Fallen: "+distanceFallen);
        data.add("Falled: "+falled);
        data.add("Pop: "+pop);
    }
    @Override
    public int getStructureHeight(){
        return floorHeight*floorCount-distanceFallen;
    }
    @Override
    public void getActions(MenuGame menu, ArrayList<Action> actions){
        actions.add(new Action("Add Floor", new TaskSkyscraperAddFloor(this)));
        actions.add(new Action("Add 10 Floors", new TaskSkyscraperAddFloor(this, 10)));
    }
    private void tryAdd(SkyscraperDecal decal){
        if(!decal.isValid(this))return;
        for(SkyscraperDecal d : decals)if(decal.conflictsWith(d))return;
        decals.add(decal);
        updateCompositeState();
    }
    public void generateApocolypseDecals(){
        while(game.rand.nextInt(6)>0){
            SkyscraperDecal.Type type = new SkyscraperDecal.Type[]{SkyscraperDecal.Type.LEFT, SkyscraperDecal.Type.RIGHT, SkyscraperDecal.Type.TOP}[game.rand.nextInt(3)];
            int x = 0, y = 0;
            if(type==SkyscraperDecal.Type.RIGHT)x = 50;
            if(type==SkyscraperDecal.Type.LEFT||type==SkyscraperDecal.Type.RIGHT)y = 100+game.rand.nextInt(floorCount)*floorHeight;
            tryAdd(new SkyscraperDecal(x, y, type, game.rand.nextInt(type.variants)));
        }
        for(int x = 0; x<12; x++){
            for(int y = 0; y<floorCount; y++){
                int X = 2+x*8;
                int Y = 100+y*floorHeight;
                if(game.rand.nextBoolean())tryAdd(new SkyscraperDecal(X, Y, SkyscraperDecal.Type.WINDOW, game.rand.nextInt(SkyscraperDecal.Type.WINDOW.variants)));
            }
        }
        int dusts = game.rand.nextInt((10+floorCount)*10);
        for(int i = 0; i<dusts; i++){
            tryAdd(new SkyscraperDecal(game.rand.nextInt(150)-50, game.rand.nextInt(100+floorCount*floorHeight+50)-50, SkyscraperDecal.Type.DUST, game.rand.nextInt(SkyscraperDecal.Type.DUST.variants)));
        }
    }
    @Override
    public boolean usesComposite(){
        return super.usesComposite()||(decals!=null&&!decals.isEmpty());
    }
    @Override
    public boolean canInstance(ThreeQuarterWorldObject other){
        return other instanceof Skyscraper s&&s.getSize().equals(getSize())&&s.isStatic()==isStatic()&&!usesComposite()&&!s.usesComposite();
    }
    @Override
    public void preRender(){
        if(game.hideSkyscrapers){
            GL11.glDepthMask(false);
            Renderer.setColor(1, 1, 1, .2f);
        }
    }
    @Override
    public void postRender(){
        if(game.hideSkyscrapers){
            GL11.glDepthMask(true);
            Renderer.setColor(1, 1, 1, 1);
        }
    }
    @Override
    protected float getRenderAlpha(){
        return game.hideSkyscrapers?.2f:1f;
    }
    @Override
    protected void collectTopFaceLayers(List<CompositeLayer> layers){
        ArrayList<SkyscraperDecal> decalSnapshot = new ArrayList<>(decals);
        SkyscraperDecal topDecal = null;
        for(SkyscraperDecal d : decalSnapshot){
            if(d.type==SkyscraperDecal.Type.TOP){
                topDecal = d;
                break;
            }
        }
        if(topDecal!=null){
            layers.add(new CompositeLayer(topDecal.topLayerKey, topDecal.getTexture(), 0, 0, 1, 1));
        }else{
            layers.add(new CompositeLayer("base:top", type.getTexture(), 0, 0, 1, 1, 1, 1, 1, 1, false, 0, 0, 1, 10f/11f));
        }
        for(SkyscraperDecal d : decalSnapshot){
            if(d.type==SkyscraperDecal.Type.DUST&&d.y<100&&d.y+50>0){
                layers.add(new CompositeLayer(d.topLayerKey, d.getTexture(), d.x/100f, d.y/100f, (d.x+50)/100f, (d.y+50)/100f, 0, 0, 0, 0.02f, false));
            }
        }
        addDamageLayers(layers, true);
    }
    @Override
    protected void collectFrontFaceLayers(List<CompositeLayer> layers){
        if(floorCount<=0)return;
        float H = floorCount*floorHeight;
        ArrayList<SkyscraperDecal> decalSnapshot = new ArrayList<>(decals);
        int baseTex = type.getTexture();
        for(int i = 0; i<floorCount; i++){
            boolean l = true, r = true;
            for(SkyscraperDecal d : decalSnapshot){
                if(d.type==SkyscraperDecal.Type.LEFT){
                    int floorMin = floorCount-(d.y/10-5);
                    int floorMax = floorCount-(d.y/10-9);
                    if(i>=floorMin&&i<=floorMax)l = false;
                }else if(d.type==SkyscraperDecal.Type.RIGHT){
                    int floorMin = floorCount-(d.y/10-5);
                    int floorMax = floorCount-(d.y/10-9);
                    if(i>=floorMin&&i<=floorMax)r = false;
                }
            }
            float floorTop = (float)(floorCount-1-i)/floorCount;
            float floorBottom = (float)(floorCount-i)/floorCount;
            if(l&&r){
                layers.add(new CompositeLayer("floor:"+i+":full", baseTex, 0, floorTop, 1, floorBottom, 1, 1, 1, 1, false, 0, 10f/11f, 1, 1));
            }else if(l){
                layers.add(new CompositeLayer("floor:"+i+":left", baseTex, 0, floorTop, 0.5f, floorBottom, 1, 1, 1, 1, false, 0, 10f/11f, 0.5f, 1));
            }else if(r){
                layers.add(new CompositeLayer("floor:"+i+":right", baseTex, 0.5f, floorTop, 1, floorBottom, 1, 1, 1, 1, false, 0.5f, 10f/11f, 1, 1));
            }
        }
        for(SkyscraperDecal d : decalSnapshot){
            switch(d.type){
                case LEFT -> layers.add(new CompositeLayer(d.frontLayerKey, d.getTexture(), 0, (d.y-100)/H, 0.5f, (d.y-100+50)/H));
                case RIGHT -> layers.add(new CompositeLayer(d.frontLayerKey, d.getTexture(), 0.5f, (d.y-100)/H, 1, (d.y-100+50)/H));
                case WINDOW -> {
                    int X = d.variant%10;
                    int Y = d.variant/10;
                    layers.add(new CompositeLayer(d.frontLayerKey, d.getTexture(), d.x/100f, (d.y-100)/H, (d.x+8)/100f, (d.y-100+10)/H, 1, 1, 1, 1, false, X/10f, Y/3f, (X+1)/10f, (Y+1)/3f));
                }
                case DUST -> {
                    if(d.y+50>100&&d.y<100+H){
                        layers.add(new CompositeLayer(d.frontLayerKey, d.getTexture(), d.x/100f, (d.y-100)/H, (d.x+50)/100f, (d.y-100+50)/H, 0, 0, 0, 0.02f, false));
                    }
                }
                case TOP -> {}
            }
        }
        addDamageLayers(layers, false);
    }
    @Override
    protected Mesh generateMesh(){
        var builder = new AxialQuadMeshBuilder();
        builder.quadXY(-getSize().x/2, -getSize().y/2, getSize().x/2, getSize().y/2, getSize().z, true, 0, 10/110f, 1, 1);
        for(int i = 0; i<floorCount; i++){
            builder.quadXZ(-getSize().x/2, floorHeight*i, getSize().x/2, floorHeight*(i+1), getSize().y/2, true, 0, 0, 1, 10/110f);
        }
        return builder.build();
    }
}
