package planetaryprotector.game;
import com.thizthizzydizzy.dizzyengine.DizzyEngine;
import com.thizthizzydizzy.dizzyengine.MathUtil;
import com.thizthizzydizzy.dizzyengine.ResourceManager;
import com.thizthizzydizzy.dizzyengine.collision.AxisAlignedBoundingBox;
import com.thizthizzydizzy.dizzyengine.debug.performance.PerformanceTracker;
import com.thizthizzydizzy.dizzyengine.graphics.Material;
import com.thizthizzydizzy.dizzyengine.graphics.Renderer;
import com.thizthizzydizzy.dizzyengine.graphics.Shader;
import com.thizthizzydizzy.dizzyengine.graphics.image.Color;
import com.thizthizzydizzy.dizzyengine.logging.Logger;
import com.thizthizzydizzy.dizzyengine.world.flat.ThreeQuarterWorldLayer;
import com.thizthizzydizzy.dizzyengine.world.object.WorldObject;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.GregorianCalendar;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.joml.Vector3i;
import org.lwjgl.opengl.GL11;
import planetaryprotector.Expedition;
import planetaryprotector.GameObject;
import planetaryprotector.Options;
import planetaryprotector.Sounds;
import planetaryprotector.VersionManager;
import planetaryprotector.enemy.Asteroid;
import planetaryprotector.enemy.AsteroidMaterial;
import planetaryprotector.enemy.Enemy;
import planetaryprotector.enemy.EnemyAlien;
import planetaryprotector.enemy.EnemyMothership;
import planetaryprotector.event.StructureChangeEventListener;
import planetaryprotector.friendly.Drone;
import planetaryprotector.friendly.ShootingStar;
import planetaryprotector.friendly.Worker;
import planetaryprotector.item.DroppedItem;
import planetaryprotector.item.Item;
import planetaryprotector.item.ItemStack;
import planetaryprotector.menu.MenuGame;
import planetaryprotector.particle.Particle;
import planetaryprotector.particle.ParticleDepth;
import planetaryprotector.particle.ParticleFog;
import planetaryprotector.research.Research;
import planetaryprotector.research.ResearchEvent;
import planetaryprotector.structure.Base;
import planetaryprotector.structure.Laboratory;
import planetaryprotector.structure.PowerNetwork;
import planetaryprotector.structure.ShieldGenerator;
import planetaryprotector.structure.Skyscraper;
import planetaryprotector.structure.StarlightNetwork;
import planetaryprotector.structure.Structure;
import planetaryprotector.structure.Structure.Upgrade;
import planetaryprotector.structure.StructureDemolishable;
import planetaryprotector.structure.StructureType;
import planetaryprotector.structure.task.Task;
import planetaryprotector.structure.task.TaskAnimated;
import planetaryprotector.structure.task.TaskAnimation;
import planetaryprotector.structure.task.TaskDemolish;
import planetaryprotector.structure.task.TaskRepair;
import planetaryprotector.structure.task.TaskRepairAll;
import planetaryprotector.structure.task.TaskSpecialUpgrade;
import planetaryprotector.structure.task.TaskType;
import planetaryprotector.structure.task.TaskUpgrade;
public class Game extends ThreeQuarterWorldLayer{
    private static Shader worldTextureShader;
    //<editor-fold defaultstate="collapsed" desc="Variables">
    public List<DroppedItem> droppedItems;
    public int droppedItemStaticTimer = 0;
    public Random rand = new Random();
    public boolean lost = false;
    public boolean meteorShower;
    public int meteorShowerTimer = 100;
    public ArrayList<Worker> workers = new ArrayList<>();
    public final List<Structure> structures;
    public Structure selectedStructure;
    private Structure hoveredStructure;
    public int actionUpdateRequired = 0;
    @Deprecated
    HashMap<Structure, Structure> structuresToReplace = new HashMap<>();
    public boolean paused;
    public int workerCooldown = 1020;
    private final int phaseShowerPadding = 600;//30 seconds
    private final int phaseTime = 200;//10 seconds
    public int phaseCounter;
    public int phase;
    public final int level;
    public int targetPopulation = 8_000_000;
    public int popPerFloor = -1;
    private final double METEOR_INTENSITY = 1/20_000d;//default meteors per tick per 100x100 pixels
    private final double METEOR_SHOWER_MULT = 50;//multiplier during meteor showers
    public double meteorPhaseIntensityMult = 1;//modified by phase
    public double meteorManualIntensityMult = 1;//modified by cheats
    public double meteorShowerDelayMultiplier = 1;//time between meteor showers
    //number of ticks until the next meteor drops
    public double meteorTimer = 0;
    @Deprecated
    public Expedition pendingExpedition;
    public ArrayList<Expedition> activeExpeditions = new ArrayList<>();
    public ArrayList<Expedition> finishedExpeditions = new ArrayList<>();
    //enemy stuff
    public ArrayList<Enemy> enemies = new ArrayList<>();
    public ArrayList<Enemy> nextEnemies = new ArrayList<>();
    public ArrayList<Drone> drones = new ArrayList<>();
    private int enemyTimer = 20*30;

    public float damageReportTimer = 0;
    public float damageReportTime = 20*10;
    public int civilianCooldown = rand.nextInt(20*60*5);
    public double civilianIncreasePerSec = 0;
    public int civilianTimer = 0;
    public boolean doNotDisturb = false;
    public int winTimer = -1;
    public boolean fading;
    public float blackScreenOpacity = 0;
    public boolean cheats = false;
    public int tick;
    public boolean won;
    private int cloudTimer = rand.nextInt(750)+500;
    //FOG
    private static final int maxFogTime = 20*60*15;
    private static final int minFogTime = 20*60*5;
    private int fogTimer = rand.nextInt(maxFogTime-minFogTime)+minFogTime;
    @Deprecated
    private static final double fogWinter = .7;//less fog in winter
    @Deprecated
    private static final double fogSpooky = 1.2;//more fog around spookytime
    double fogTime = 0; //from 0 to 1
    double fogTimeIncrease = 0;
    double fogIntensity = .75;
    double fogHeightIntensity = 0.5;
    public int losing = -1;
    public int lostTimer;
    public boolean allowArmogeddon = true;
    public int loseSongLength = 20*60*8;
    public int secretWaiting = -1;
    private static final int secrets = 1;
    private static final int maxSecretTime = 20*60*60*6;//6 hours
    private static final int minSecretTime = 20*60*30;//30 minutes
    public int secretTimer = rand.nextInt(maxSecretTime-minSecretTime)+minSecretTime;
    public boolean observatory;
    public int time = 0;
    private static final int dayNightCycle = 12000;
    private ArrayList<PowerNetwork> powerNetworks = new ArrayList<>();
    private ArrayList<StarlightNetwork> starlightNetworks = new ArrayList<>();
    public ArrayList<Notification> notifications = new ArrayList<>();
    public ArrayList<TaskAnimation> taskAnimations = new ArrayList<>();
    public List<Asteroid> asteroids;
    public ArrayList<ShootingStar> shootingStars = new ArrayList<>();
    public final List<Particle> particles;
    private static final ParticleDepth particleDepth = new ParticleDepth();
    public boolean hideSkyscrapers = false;
    public boolean showPowerNetworks = false;
    private int saveTimer = 0;
    private static final int saveInterval = 20*60;
    public static Theme theme = Theme.NORMAL;
    public ShieldGenerator setTarget;
    public ArrayList<ItemStack> resources = new ArrayList<>();
    public String name;
    public boolean updatePhaseMarker = true;
    public int addingIron, addingCoal, smeltingIron;
    public int furnaceOre, furnaceCoal, furnaceXP, furnaceLevel, furnaceTimer;
    public static final int maxFurnaceLevel = 2;
    private boolean tickingEnemies = false;
    @Deprecated
    public ArrayList<GameObject> thingsToAdd = new ArrayList<>();
    private final WorldGenerator worldGenerator;
    public final Story story;
    public boolean tutorial = false;
    public AxisAlignedBoundingBox generatedBBox;//the portion of the world that has been generated
    public int speedMult;
    public boolean debugMode;
//</editor-fold>
    {
        resources.add(new ItemStack(Item.stone, 0));
        resources.add(new ItemStack(Item.coal, 0));
        resources.add(new ItemStack(Item.ironOre, 0));
        resources.add(new ItemStack(Item.ironIngot, 0));
    }
    {
        structures = createObjectIndex(Structure.class);
        droppedItems = createObjectIndex(DroppedItem.class);
//        createObjectIndex(Worker.class);
//        createObjectIndex(Enemy.class);
//        createObjectIndex(Drone.class);
        asteroids = createObjectIndex(Asteroid.class);
//        createObjectIndex(ShootingStar.class);
        particles = createObjectIndex(Particle.class);
    }
    public static Game generate(String name, int level, WorldGenerator worldGenerator, BoundingBox cityBBox, Story story, boolean tutorial){
        Game game = new Game(name, level, worldGenerator, story, tutorial);
        game.generateCity(cityBBox);
        return game;
    }
    public Game(String name, int level, WorldGenerator worldGenerator, Story story, boolean tutorial){
        this.name = name;
        this.worldGenerator = worldGenerator;
        this.level = level;
        phase = 1;
        this.story = story;
        this.tutorial = tutorial;
    }
    float totalTime = 0;
    @Override
    public void renderWorldBackground(Vector3i chunk, double deltaTime){
        Structure.flushPendingFaceCloses();
        //675x365
        int chunkWidth = 1350;
        int chunkHeight = 730;
        AxisAlignedBoundingBox bbox = getWorldBoundingBox();
        int left = (int)(bbox.min.x/chunkWidth-1);
        int top = (int)(bbox.min.y/chunkHeight-1);
        int right = (int)(bbox.max.x/chunkWidth+1);
        int bottom = (int)(bbox.max.y/chunkHeight+1);
        Renderer.setColor(1, 1, 1, 1);
        for(int x = left; x<right; x++){
            for(int y = top; y<bottom; y++){
                Renderer.fillXYRect(x*chunkWidth, y*chunkHeight, x*chunkWidth+chunkWidth, y*chunkHeight+chunkHeight, -1, Game.theme.getBackgroundTexture(level));
            }
        }
        totalTime+=deltaTime;
        var screenSize = DizzyEngine.screenSize;
        float borderWallHeight = screenSize.y;
        Renderer.setColor(0, 0, 0, 1);
        Renderer.fillXYRect(bbox.min.x-screenSize.x, bbox.min.y-screenSize.y, bbox.min.x, bbox.max.y+screenSize.y+borderWallHeight, borderWallHeight, 0);//left (but really high up)
        Renderer.fillXYRect(bbox.max.x, bbox.min.y-screenSize.y, bbox.max.x+screenSize.x, bbox.max.y+screenSize.y+borderWallHeight, borderWallHeight, 0);//right
        Renderer.fillXZRect(bbox.min.x-screenSize.x, 0, bbox.max.x+screenSize.x, screenSize.y+borderWallHeight, bbox.min.y, 0); // top (vertical)
        Renderer.fillXYRect(bbox.min.x, bbox.max.y+getShearFactor()*borderWallHeight, bbox.max.x, bbox.max.y+screenSize.y+getShearFactor()*borderWallHeight, borderWallHeight, 0);//bottom
    }
    @Override
    public synchronized void render(double deltaTime){
        super.render(deltaTime);
    }
    @Override
    protected void drawObjects(){
        // render() holds the same lock as addObject() and removeObject().
        if(worldTextureShader==null)worldTextureShader = Shader.loadInternal("vert.shader", "world-texture.frag");
        var objects = new ArrayList<WorldObject>();
        var transparentSkyscrapers = new ArrayList<Skyscraper>();
        for(WorldObject object : getObjects()){
            if(hideSkyscrapers&&object instanceof Skyscraper sky){
                if(!sky.isDead())transparentSkyscrapers.add(sky);
                continue;
            }
            if(object instanceof Structure||object instanceof DroppedItem){
                Material material = object.getMaterial();
                if(material.shader==null)object.setMaterial(new Material(worldTextureShader, material.texture));
            }
            objects.add(object);
        }
        var batches = batcher.batch(objects);
        boolean hasParticles = false;
        for(var batch : batches){
            if(batch.objects.getFirst() instanceof Particle){
                hasParticles = true;
            }else if(!(batch.objects.getFirst() instanceof Asteroid||batch.objects.getFirst() instanceof DroppedItem)){
                batch.render();
            }
        }
        // Use depth bias to separate coplanar surfaces without moving their textures.
        // Cleanup frames sit above the wreck, and loot sits above both the frame and the ground.
        GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
        try{
            GL11.glPolygonOffset(0, -4);
            Renderer.setShader(worldTextureShader);
            Renderer.restoreProjection();
            Renderer.restoreView();
            for(TaskAnimation animation : taskAnimations)animation.draw();

            GL11.glPolygonOffset(0, -8);
            for(var batch : batches){
                if(batch.objects.getFirst() instanceof DroppedItem)batch.render();
            }
        }finally{
            GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
            GL11.glPolygonOffset(0, 0);
        }
        Renderer.setShader(worldTextureShader);
        Renderer.restoreProjection();
        Renderer.restoreView();
        for(Worker worker : workers)worker.draw();
        Renderer.resetShader();
        for(var batch : batches){
            if(batch.objects.getFirst() instanceof Asteroid)batch.render();
        }
        if(!transparentSkyscrapers.isEmpty()){
            // In this projection, city rows with a greater Y are closer to the camera.
            transparentSkyscrapers.sort(Comparator.comparingDouble(sky -> sky.getPosition().y));
            GL11.glDepthMask(false);
            try{
                for(Skyscraper sky : transparentSkyscrapers)sky.render();
            }finally{
                GL11.glDepthMask(true);
            }
        }
        drawStructureHighlights();
        var screen = DizzyEngine.screenSize;
        if(hasParticles&&screen.x>0&&screen.y>0){
            // Smoke samples the depth of buildings and visible meteor pixels.
            particleDepth.render(screen.x, screen.y, () -> {
                for(var batch : batches){
                    if(batch.objects.getFirst() instanceof Particle){
                        batch.objects.sort(Comparator.comparingDouble(p -> ((Particle)p).getBlendDepth()));
                        batch.render();
                    }
                }
            });
        }
        // The renderer caches color across shader switches. Resend white to the
        // default program for the next layer's draws.
        Renderer.setColor(0, 0, 0, 1);
        Renderer.setColor(1, 1, 1, 1);
    }
    private void drawStructureHighlights(){
        if(hoveredStructure==null&&selectedStructure==null)return;
        Renderer.restoreProjection();
        Renderer.restoreView();
        GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
        GL11.glPolygonOffset(0, -4);
        GL11.glDepthMask(false);
        try{
            if(hoveredStructure!=null&&hoveredStructure!=selectedStructure&&!hoveredStructure.isDead()){
                Renderer.setColor(0, 1, 1, .1f);
                hoveredStructure.drawHighlight();
            }
            if(selectedStructure!=null&&!selectedStructure.isDead()){
                Renderer.setColor(0, 1, 1, hoveredStructure==selectedStructure?.3f:.2f);
                selectedStructure.drawHighlight();
            }
        }finally{
            GL11.glDepthMask(true);
            GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
            GL11.glPolygonOffset(0, 0);
            Renderer.setColor(1, 1, 1, 1);
        }
    }
    @Override
    public synchronized <T extends WorldObject> void addObject(T object){
        super.addObject(object);
    }
    @Override
    public synchronized <T extends WorldObject> void removeObject(T object){
        super.removeObject(object);
    }
    @Override
    public void cleanup(){
        for(Structure structure : new ArrayList<>(structures)){
            structure.closeCompositeFaces();
        }
        Structure.flushPendingFaceCloses();
        super.cleanup();
    }
    @Deprecated
    public synchronized void renderBackground(){
//        Collections.sort(structures, (Structure o1, Structure o2) -> (o1.y+o1.height/2)-(o2.y+o2.height/2));//TODO only sort structures when stuff is added to the list!
    }
    @Deprecated
    public void fakeRender(double deltaTime){
//        Renderer.translate(DizzyEngine.screenSize.x*(screenSnap.x+1)/2, DizzyEngine.screenSize.y*(screenSnap.y+1)/2);
        Renderer.translate(1, 1, zoom, zoom);
        Renderer.translate(panX, panY);
        fakeRenderWorld(null, deltaTime);
        Renderer.unTranslate();
        Renderer.unTranslate();
//        Renderer.unTranslate();
    }
    @Deprecated
    public synchronized void fakeRenderWorld(Vector3i chunk, double deltaTime){
        ArrayList<GameObject> mainLayer = new ArrayList<>();
        for(Enemy e : enemies){
            if(e instanceof EnemyAlien)mainLayer.add(e);
        }
        Collections.sort(mainLayer, (GameObject o1, GameObject o2) -> (o1.y+o1.height/2)-(o2.y+o2.height/2));
        var viewBbox = getViewBoundingBox();
        PerformanceTracker.push("FAKE main layer");
        for(GameObject o : mainLayer){
            if(o!=null){
                if(!viewBbox.intersects(o.getBoundingBox(true).toAABB()))continue;
                o.draw();
            }
        }
        PerformanceTracker.pop();
        if(showPowerNetworks){
            for(PowerNetwork n : powerNetworks){
                n.draw();
            }
            for(StarlightNetwork s : starlightNetworks){
                s.draw();
            }
        }
        PerformanceTracker.push("FAKE drones");
        for(Drone drone : drones){
            drone.draw();
        }
        PerformanceTracker.pop();
        PerformanceTracker.push("FAKE shields");
        //<editor-fold defaultstate="collapsed" desc="Shields">
        for(Structure structure : structures){
            if(structure instanceof ShieldGenerator){
                ShieldGenerator gen = (ShieldGenerator)structure;
                gen.shield.render(deltaTime);
            }
        }
        //</editor-fold>
        PerformanceTracker.pop();
        PerformanceTracker.push("FAKE shooting stars");
        for(ShootingStar star : shootingStars){
            star.draw();
        }
        PerformanceTracker.pop();
        PerformanceTracker.push("FAKE enemies");
        for(Enemy e : enemies){
            if(!(e instanceof EnemyAlien))e.draw();
        }
        PerformanceTracker.pop();
        PerformanceTracker.push("FAKE day/night cycle");
        drawDayNightCycle();
        PerformanceTracker.pop();
    }
    public synchronized void click(double x, double y, int button){
        if(button==0){
            Structure structure = getMouseoverStructure(x, y);
            if(structure!=null){
                if(setTarget!=null&&structure.type.isShieldable()){
                    setTarget.setProjectorTarget(structure);
                    setTarget = null;
                }else{
                    selectedStructure = structure;
                    actionUpdateRequired = 2;
                }
            }else{
                if(setTarget!=null)setTarget = null;
                selectedStructure = null;
                actionUpdateRequired = 2;
            }
        }
        if(button==1){
            if(setTarget!=null)setTarget = null;
            selectedStructure = null;
            actionUpdateRequired = 2;
        }
    }
    public synchronized void tick(){
        cachedCityBoundingBox = null;
        AxisAlignedBoundingBox worldBBox = getWorldBoundingBox().expand(worldGenerator.getGenerationBuffer());
        if(worldBBox.min.x<generatedBBox.min.x){
            float leftExpansion = generatedBBox.min.x-worldBBox.min.x;
            generate(new BoundingBox(worldBBox.min.x, generatedBBox.min.y, leftExpansion, generatedBBox.getHeight()));
            generatedBBox.min.x-=leftExpansion;
        }
        if(worldBBox.min.y<generatedBBox.min.y){
            float topExpansion = generatedBBox.min.y-worldBBox.min.y;
            generate(new BoundingBox(generatedBBox.min.x, worldBBox.min.y, generatedBBox.getWidth(), topExpansion));
            generatedBBox.min.y-=topExpansion;
        }
        if(worldBBox.max.x>generatedBBox.max.x){
            float rightExpansion = worldBBox.max.x-generatedBBox.max.x;
            generate(new BoundingBox(generatedBBox.max.x, generatedBBox.min.y, rightExpansion, generatedBBox.getHeight()));
            generatedBBox.max.x+=rightExpansion;
        }
        if(worldBBox.max.y>generatedBBox.max.y){
            float bottomExpansion = worldBBox.max.y-generatedBBox.max.y;
            generate(new BoundingBox(generatedBBox.min.x, generatedBBox.max.y, generatedBBox.getWidth(), bottomExpansion));
            generatedBBox.max.y+=bottomExpansion;
        }
        saveTimer++;
        if(saveTimer>=saveInterval){
            save();
            saveTimer = 0;
        }
        tick++;
        time++;
        if(hideSkyscrapers){
            notifyOnce("Hiding skyscrapers (H)", 1);
        }
        if(showPowerNetworks){
            notifyOnce("Showing power networks (N)", 1);
        }
        if(cheats){
            notifyOnce("Cheats Enabled", 1);
            if(debugMode)notifyOnce("Debug mode enabled");
        }
        if(time>=dayNightCycle){
            time -= dayNightCycle;
        }
        fogTime += fogTimeIncrease;
        if(fogTime>1){
            stopFog();
        }
        if(tick%20==0){
            drawFog();
        }
        if(hasResources(new ItemStack(Item.star))){
            observatory = true;
        }
        if(canFastForward()){
            speedMult = 12;
        }else{
            speedMult = 1;
        }
        if(damageReportTimer>0){
            damageReportTimer--;
        }
        if(furnaceLevel==maxFurnaceLevel){
            if(furnaceCoal>=furnaceOre){
                addIronToFurnace(1);
            }else{
                addCoalToFurnace(1);
            }
        }
        if(furnaceCoal>0&&furnaceOre>0){
            furnaceTimer--;
            if(furnaceTimer<=0){
                furnaceOre--;
                furnaceCoal--;
                addResources(Item.ironIngot);
                researchEvent(new ResearchEvent(ResearchEvent.Type.GAIN_RESOURCE, Item.ironIngot, 1));
                furnaceXP++;
                smeltingIron++;
                furnaceTimer = (int)Math.pow(10, maxFurnaceLevel-furnaceLevel);
            }
        }
        for(Structure structure : new ArrayList<>(structures)){
            structure.tick();
        }
        while(!structuresToReplace.isEmpty()){
            ArrayList<Structure> list = new ArrayList<>(structuresToReplace.keySet());
            Structure start = list.get(0);
            Structure end = structuresToReplace.remove(start);
            if(!structures.contains(start)){
                start.clearFires();
                start.remove();
                continue;
            }
            start.clearFires();
            removeObject(start);
            start.remove();
            if(selectedStructure==start){
                selectedStructure = end;
                actionUpdateRequired = 2;
            }
            if(setTarget==start){
                if(end instanceof ShieldGenerator)
                    setTarget = (ShieldGenerator)end;
                else
                    setTarget = null;
            }
            for(Structure s : new ArrayList<>(structures)){
                if(s instanceof StructureChangeEventListener){
                    ((StructureChangeEventListener)s).onStructureChange(start, end);
                }
            }
            addObject(end);
        }
        refreshNetworks();
        tickingEnemies = true;
        for(Iterator<Enemy> it = enemies.iterator(); it.hasNext();){
            Enemy enemy = it.next();
            enemy.tick();
            if(enemy.dead)it.remove();
        }
        tickingEnemies = false;
        enemies.addAll(nextEnemies);
        nextEnemies.clear();
        for(Iterator<Drone> it = drones.iterator(); it.hasNext();){
            Drone drone = it.next();
            drone.tick();
            if(drone.dead)it.remove();
        }
        for(Iterator<Worker> it = workers.iterator(); it.hasNext();){
            Worker worker = it.next();
            worker.tick();
            if(worker.dead){
                notify("Death: Worker", 35);
                it.remove();
            }
        }
        for(DroppedItem item : new ArrayList<>(droppedItems)){
            item.tick();
            if(item.dead)removeObject(item);
        }
        if(!meteorShower){
            droppedItemStaticTimer++;
            if(droppedItemStaticTimer>=100){
                // every 5 seconds, make all dropped items that can be static, static. (avoid doing every frame to save on rebuilding static batches)
                //TODO make this part of DizzyEngine somehow
                droppedItemStaticTimer = 0;
                for(DroppedItem item : droppedItems){
                    item.setStatic(item.canStatic&&!meteorShower);
                }
            }
        }
        for(Asteroid asteroid : new ArrayList<>(asteroids)){
            asteroid.tick();
            if(asteroid.isDead())removeObject(asteroid);
        }
        for(Iterator<ShootingStar> it = shootingStars.iterator(); it.hasNext();){
            ShootingStar shootingStar = it.next();
            shootingStar.tick();
            if(shootingStar.dead)it.remove();
        }
        for(Particle particle : new ArrayList<>(particles)){
            particle.tick();
            if(particle.isDead())removeObject(particle);
        }
        for(Structure s : structures){
            if(s instanceof Laboratory){
                for(Research research : Research.values()){
                    research.tick(this);
                }
                break;
            }
        }
        for(GameObject o : thingsToAdd){
            if(o instanceof Worker){
                workers.add((Worker)o);
                continue;
            }
            throw new IllegalArgumentException("I don't know how to add that!");
        }
        thingsToAdd.clear();
        if(winTimer>0){
            winTimer--;
            if(winTimer==0){
                fading = true;
                Sounds.stopMusic();
//                Sounds.playSoundOneChannel("music", "VictoryMusic1");
            }
        }
        if(phase<3){
            for(Structure structure : structures){
                if(structure instanceof Skyscraper){
                    ((Skyscraper)structure).pop = 0;//TODO you shouldn't have to do that...
                }
            }
        }
        if(phase>=3){
            civilianIncreasePerSec = calculatePopulation()/1000D;
            double civilianIncreasePerTick = civilianIncreasePerSec/20D;
            if(civilianIncreasePerTick>=1){
                addCivilians((int)civilianIncreasePerTick);
            }else{
                civilianTimer++;
                if(civilianTimer>=(1/civilianIncreasePerTick)){
                    addCivilians(1);
                    civilianTimer = 0;
                }
            }
        }
        workerCooldown--;
        if(workerCooldown<0&&safe()&&!lost){
            notify("Worker spawned", 50);
            addWorker();
            workerCooldown += Math.max(1200, 6000-workers.size()*20);
        }
        //<editor-fold defaultstate="collapsed" desc="Armogeddon">
        if(lost){
            selectedStructure = null;
            actionUpdateRequired = 2;
            notifyOnce("Game Over", 1);
        }
//</editor-fold>
        if(meteorShower){
            notifyOnce("Meteor Shower");
            meteorShowerTimer++;
        }else{
            meteorShowerTimer--;
        }
        if(meteorShowerTimer==20*3.5){
            Sounds.fadeMusic("Music1");
        }
        if(meteorShower&&meteorShowerTimer>0){
            meteorShowerTimer = 0;
        }
        if(!meteorShower&&meteorShowerTimer<0){
            meteorShowerTimer = 0;
        }
        if(meteorShowerTimer==0){
            meteorShower = !meteorShower;
            if(!meteorShower){
                if(Sounds.nowPlaying()!=null&&Sounds.nowPlaying().equals("Music1")){
                    Sounds.fadeMusic();
                }
            }
            meteorShowerTimer = (int)Math.round((meteorShower||(lost&&allowArmogeddon)?-(rand.nextInt(250)+750):rand.nextInt(2500)+7500)*meteorShowerDelayMultiplier);
        }
        if(secretWaiting==-1&&workers.size()>0){
            secretTimer--;
            if(secretTimer<=0){
                secretWaiting = rand.nextInt(secrets);
                secretTimer = rand.nextInt(maxSecretTime-minSecretTime)+minSecretTime;
            }
        }
        if(fogTime==0){
            fogTimer--;
            if(fogTimer<=0){
                startFog();
                fogTimer = rand.nextInt(maxFogTime-minFogTime)+minFogTime;
                if(theme==Theme.SNOWY)fogTimer /= fogWinter;
                if(theme==Theme.SPOOKY)fogTimer /= fogSpooky;
            }
        }
        if(meteorShowerTimer>3000){
            cloudTimer--;
            if(cloudTimer<=0){
                addCloud();
                cloudTimer = rand.nextInt(750)+500;
                if(lost){
                    cloudTimer *= 1.5;
                }
            }
            if(rand.nextDouble()<.002){
                addCloud();
            }
        }
        //<editor-fold defaultstate="collapsed" desc="Meteors">
        AxisAlignedBoundingBox box = getWorldBoundingBox();
        double intensity = METEOR_INTENSITY*(meteorShower?METEOR_SHOWER_MULT:1)*meteorManualIntensityMult*meteorPhaseIntensityMult*(rand.nextDouble()+1)*box.getArea()/100_00;
        meteorTimer -= intensity;
        while(meteorTimer<0){
            addAsteroid(new Asteroid(this, (int)(rand.nextFloat()*box.getWidth()+box.min.x), (int)(rand.nextFloat()*box.getHeight()+box.min.y), AsteroidMaterial.random(rand), 1));
            meteorTimer++;
        }
//</editor-fold>
        taskAnimations.removeIf(TaskAnimation::isDone);
        //<editor-fold defaultstate="collapsed" desc="Expeditions">
        if(pendingExpedition!=null&&workers.size()>1){
            for(Worker worker : workers){
                if(worker.isAvailable()){
                    pendingExpedition.workers++;
                    worker.dead = true;
                    break;
                }
            }
            if(pendingExpedition.workers>=pendingExpedition.requiredWorkers){
                activeExpeditions.add(pendingExpedition);
                pendingExpedition = null;
            }
        }
        for(Iterator<Expedition> it = activeExpeditions.iterator(); it.hasNext();){
            Expedition e = it.next();
            e.tick();
            if(e.done){
                finishedExpeditions.add(e);
                it.remove();
            }
        }
//</editor-fold>
        for(Structure structure : structures){
            if(structure.task!=null&&structure.task.getPendingWorkers()==0){
                assignWorker(structure.task);
            }
        }
        //<editor-fold defaultstate="collapsed" desc="Phase 3">
        if(phase==3){
            enemyTimer--;
            if(enemyTimer<=0){
                addRandomEnemy();
                enemyTimer += rand.nextInt((int)Math.max(20*60*4-Math.round(Enemy.strength*60*4), 1))+20*60;
            }
            for(int i = 0; i<6; i++){
                civilianCooldown--;
                if(civilianCooldown<=0){
                    civilianCooldown = rand.nextInt(20*60*5);
                    double newCivilians = Math.min(50, Math.max(-100, rand.nextGaussian()));
                    if(newCivilians<0){
                        newCivilians *= -2;
                    }
                    while(newCivilians>0){
                        newCivilians--;
                        if(rand.nextInt(1000)>0){
                            addCivilians(1);
                        }else{
                            addWorker();
                        }
                    }
                }
            }
        }
//</editor-fold>
        //Power transfer
        getPowerNetworks();
        for(PowerNetwork network : powerNetworks){
            network.tick();
        }
        getStarlightNetworks();
        for(StarlightNetwork network : starlightNetworks){
            network.tick();
        }
        if(losing==-1){
            boolean base = false;
            for(Structure s : structures){
                if(s instanceof Base){
                    if(((Base)s).deathTick>=0)continue;
                    base = true;
                }
            }
            if(!base)losing = 0;
        }else if(canLose()){
            if(losing==0){
                Sounds.stopMusic();
                Sounds.playMusic("EndMusic1");
            }
            losing++;
            if(losing>=450){
                lose();
            }
        }
        if(isPlayable()){
            //<editor-fold defaultstate="collapsed" desc="Phase 1 advancing">
            if(phase==1){
                int shieldArea = 0;
                for(Structure structure : structures){
                    if(structure instanceof ShieldGenerator){
                        ShieldGenerator shield = (ShieldGenerator)structure;
                        shieldArea += Math.PI*Math.pow(shield.shieldSize/2, 2);
                    }
                }
                AxisAlignedBoundingBox bbox = getCityBoundingBox();
                if(shieldArea>=bbox.getArea()*.7&&meteorShowerTimer>phaseShowerPadding){
                    phaseCounter++;
                    if(phaseCounter>=phaseTime){
                        phase(2);
                    }
                }else
                    phaseCounter = 0;
            }
//</editor-fold>
            //<editor-fold defaultstate="collapsed" desc="Phase 2 Rendering and advancing">
            if(phase==2){
                int pop = calculatePopulationCapacity();
                notify("Population Capacity: ", pop+"/"+targetPopulation+" ("+Math.round(pop/(double)targetPopulation*10000D)/100D+"%)");
                if(pop>=targetPopulation&&meteorShowerTimer>phaseShowerPadding){
                    phaseCounter++;
                    if(phaseCounter>=phaseTime){
                        phase(3);
                    }
                }else
                    phaseCounter = 0;
            }
//</editor-fold>
            //<editor-fold defaultstate="collapsed" desc="Phase 3 rendering and advancing">
            if(phase==3){
                int pop = calculatePopulation();
                int maxPop = calculatePopulationCapacity();
                notify("Population Capacity: ", maxPop+"/"+targetPopulation+" ("+Math.round(maxPop/(double)targetPopulation*10000D)/100D+"%)");
                notify("Population: ", pop+"/"+maxPop+" ("+Math.round(pop/(double)maxPop*10000D)/100D+"%)");
                if(pop>=targetPopulation&&maxPop>=targetPopulation&&meteorShowerTimer>phaseShowerPadding){
                    phaseCounter++;
                    if(phaseCounter>=phaseTime){
                        phase(4);
                        paused = false;
                    }
                }else
                    phaseCounter = 0;
            }
            //</editor-fold>
        }
        for(Notification n : notifications)n.tick();
    }
    public void addIronToFurnace(int amount){
        if(amount<=0)return;
        if(hasResources(new ItemStack(Item.ironOre, amount))){
            removeResources(new ItemStack(Item.ironOre, amount));
            furnaceOre += amount;
            researchEvent(new ResearchEvent(ResearchEvent.Type.USE_RESOURCE, Item.ironOre, amount));
            addingIron += amount;
        }else
            addIronToFurnace(getResources(Item.ironOre));
    }
    public void addCoalToFurnace(int amount){
        if(amount<=0)return;
        if(hasResources(new ItemStack(Item.coal, amount))){
            removeResources(new ItemStack(Item.coal, amount));
            furnaceCoal += amount;
            researchEvent(new ResearchEvent(ResearchEvent.Type.USE_RESOURCE, Item.coal, amount));
            addingCoal += amount;
        }else
            addCoalToFurnace(getResources(Item.coal));
    }
    public void win(){
        if(lost)return;
//        Core.winLevel(1);
        meteorShower = false;
        meteorShowerTimer = Integer.MAX_VALUE;
        for(Enemy e : enemies){
            if(e instanceof EnemyMothership){
                e.dead = true;
            }
        }
        meteorPhaseIntensityMult = 0;
        won = true;
        Sounds.fadeMusic("WinMusic");
        winTimer = 20*30;
    }
    public void lose(){
        if(won)return;
        losing = -1;
        meteorShower = false;
        meteorShowerTimer = Integer.MAX_VALUE;
        Sounds.fadeMusic("SadMusic7");//cryptic sorrow
        for(Enemy e : enemies){
            if(e instanceof EnemyMothership){
                ((EnemyMothership)e).leaving = true;
            }
        }
        lost = true;
    }
    public void addItem(DroppedItem item){
        addObject(item);
    }
    public void addResources(Item item){
        if(actionUpdateRequired<1)actionUpdateRequired = 1;
        for(ItemStack stack : resources){
            if(stack.item==item){
                stack.count++;
                return;
            }
        }
        resources.add(new ItemStack(item, 1));
    }
    public boolean hasResources(ItemStack[] resources){
        for(ItemStack s : resources){
            if(!hasResources(s)){
                return false;
            }
        }
        return true;
    }
    public boolean hasResources(ItemStack stack){
        return resources.stream().anyMatch((s) -> (s.item==stack.item&&s.count>=stack.count));
    }
    public void removeResources(ItemStack[] resources){
        for(ItemStack s : resources){
            removeResources(s);
        }
    }
    public void removeResources(ItemStack stack){
        for(ItemStack s : resources){
            if(s.item==stack.item){
                s.count -= stack.count;
                return;
            }
        }
    }
    public int getResources(Item item){
        int count = 0;
        for(ItemStack s : resources){
            if(s.item==item){
                count += s.count;
            }
        }
        return count;
    }
    public Particle addParticleEffect(Particle particle){
        addObject(particle);
        return particle;
    }
    public void addWorker(){
        for(Structure s : structures){
            if(s instanceof Base){
                addWorker(((Base)s).getWorkerX(), ((Base)s).getWorkerY());
                break;
            }
        }
    }
    public void replaceStructure(Structure start, Structure end){
        structuresToReplace.put(start, end);
    }
    @Deprecated
    private void textWithBackground(float left, float top, float right, float bottom, String str){
        textWithBackground(left, top, right, bottom, str, false);
    }
    @Deprecated
    private void textWithBackground(float left, float top, float right, float bottom, String str, boolean pulsing){
        Renderer.setColor(0, 0, 0, 0.75f);
        Renderer.fillRect(left, top, Renderer.getStringWidth(str, bottom-top)+left, bottom, 0);
        Renderer.setColor(1, 1, 1, 1);
        if(pulsing){
            Renderer.setColor((float)(Math.sin(tick/5d)/4+.75), 0, 0, 1);
        }
        Renderer.drawText(left, top, right, bottom, str);
        Renderer.setColor(1, 1, 1, 1);
    }
    @Deprecated
    public void centeredTextWithBackground(float left, float top, float right, float bottom, String str){
        Renderer.setColor(0, 0, 0, 0.75f);
        Renderer.fillRect(left, top, right, bottom, 0);
        Renderer.setColor(1, 1, 1, 1);
        Renderer.drawCenteredText(left, top, right, bottom, str);
    }
    public void startAnim(TaskAnimated task){
        taskAnimations.add(new TaskAnimation(task));
    }
    public boolean safe(Worker worker){
        if(superSafe(worker))return true;
        if(lost){
            return false;
        }
        return !meteorShower;
    }
    public boolean superSafe(Worker worker){
        if(lost){
            return false;
        }
        boolean safe = false;
        for(Structure structure : structures){
            if(structure instanceof ShieldGenerator){
                ShieldGenerator gen = (ShieldGenerator)structure;
                if(gen.shieldSize/2-50>=Vector2f.distance(gen.getPosition().x, gen.getPosition().y, worker.x, worker.y)){
                    safe = true;
                }
            }
        }
        return safe;
    }
    public boolean safe(){
        if(lost){
            return false;
        }
        boolean safe = !meteorShower;
        for(Structure structure : structures){
            if(structure instanceof Skyscraper){
                Skyscraper sky = (Skyscraper)structure;
                if(sky.falling){
                    safe = false;
                }
            }
        }
        return safe;
    }
    public void expedition(int workers){
        pendingExpedition = new Expedition(this, workers);
    }
    public int calculatePopulationCapacity(){
        int pop = 0;
        for(Structure structure : structures){
            if(structure instanceof Skyscraper){
                Skyscraper sky = (Skyscraper)structure;
                pop += sky.getMaxPop();
            }
        }
        return pop;
    }
    public int calculatePopulation(){
        int pop = 0;
        for(Structure structure : structures){
            if(structure instanceof Skyscraper){
                pop += ((Skyscraper)structure).pop;
            }
        }
        return pop;
    }
    public void save(){
        if(lost||name==null){
            return;
        }
        notify("Game Saved");
        GameState state = new GameState();//TODO integrate into DizzyEngine with entities
        state.saveName = name;
        state.tutorial = tutorial;
        state.level = level;
        state.worldGenerator = worldGenerator.id;
        state.story = story.id;
        state.version = VersionManager.currentVersion;
        state.meteorTimer = meteorTimer;
        for(Enemy e : enemies){
            if(e instanceof EnemyMothership){
                state.mothershipHealth = ((EnemyMothership)e).health;
            }
        }
        state.furnaceLevel = furnaceLevel;
        state.furnaceTimer = furnaceTimer;
        state.furnaceOre = furnaceOre;
        state.furnaceCoal = furnaceCoal;
        state.furnaceXP = furnaceXP;
        state.enemyStrength = Enemy.strength;
        state.enemyTimer = enemyTimer;
        for(var droppedItem : droppedItems){
            var item = new GameState.Item();
            item.item = droppedItem.item.name;
            item.life = droppedItem.life;
            item.x = (int)droppedItem.getPosition().x;
            item.y = (int)droppedItem.getPosition().y;
            state.droppedItems.add(item);
        }
        state.meteorShower = meteorShower;
        state.meteorShowerTimer = meteorShowerTimer;
        state.workers = workers.size();
        for(var s : structures)state.structures.add(s.save());
        state.workerCooldown = workerCooldown;
        state.phase = phase;
        state.phaseCounter = phaseCounter;
        state.targetPopulation = targetPopulation;
        state.popPerFloor = popPerFloor;
        state.meteorShowerDelay = meteorShowerDelayMultiplier;
        state.meteorShowerIntensity = meteorPhaseIntensityMult;
        state.pendingExpedition = pendingExpedition==null?null:pendingExpedition.save();
        for(var e : activeExpeditions)state.activeExpeditions.add(e.save());
        for(var e : finishedExpeditions)state.finishedExpeditions.add(e.save());
        state.fogTimer = fogTimer;
        state.cloudTimer = cloudTimer;
        state.fogTime = fogTime;
        state.fogTimeIncrease = fogTimeIncrease;
        state.fogIntensity = fogIntensity;
        state.fogHeightIntensity = fogHeightIntensity;
        state.secretTimer = secretTimer;
        state.secretWaiting = secretWaiting;
        state.observatoryUnlocked = observatory;
        state.time = time;
        for(var r : Research.values())state.researches.put(r.name(), r.save());
        for(var stack : resources){
            var resource = new GameState.Resource();
            resource.item = stack.item.name;
            resource.count = stack.count;
            state.resources.add(resource);
        }
        state.bboxX = (int)generatedBBox.min.x;
        state.bboxY = (int)generatedBBox.min.y;
        state.bboxWidth = (int)generatedBBox.getWidth();
        state.bboxHeight = (int)generatedBBox.getHeight();
//        try(FileWriter writer = new FileWriter("saves"+File.separator+name.replaceAll("[:<>?\\\"*|\\\\/]", "-")+".json")){//TODO fail-safe dual saving
//            DizzyEngine.gson.toJson(state, writer);
//        }catch(IOException ex){
//            Logger.error(ex);
//        }
    }
    public static Game load(String save){
        GameState state;
        try(FileReader reader = new FileReader("saves"+File.separator+save.replaceAll("[:<>?\\\"*|\\\\/]", "-")+".json")){
            state = DizzyEngine.gson.fromJson(reader, GameState.class);
        }catch(FileNotFoundException ex){
            Logger.info("Could not find save file! Creating new save...");
            return null;
        }catch(IOException ex){
            Logger.error(ex);
            return null;
        }
        int level = state.level;
        Game game = new Game(save, level, WorldGenerator.getWorldGenerator(level, state.worldGenerator), Story.getStory(level, state.story), state.tutorial);
        game.meteorTimer = state.meteorTimer;
        int hp = state.mothershipHealth;
        if(hp!=-1){
            EnemyMothership ship = new EnemyMothership(game);
            ship.health = hp;
            game.enemies.add(ship);
        }
        game.furnaceLevel = state.furnaceLevel;
        game.furnaceTimer = state.furnaceTimer;
        game.furnaceOre = state.furnaceOre;
        game.furnaceCoal = state.furnaceCoal;
        game.furnaceXP = state.furnaceXP;
        Enemy.strength = state.enemyStrength;
        game.enemyTimer = state.enemyTimer;
        for(var i : state.droppedItems){
            DroppedItem item = new DroppedItem(game, i.x, i.y, Item.getItemByName(i.item));
            item.life = i.life;
            game.addItem(item);
        }
        game.meteorShower = state.meteorShower;
        game.meteorShowerTimer = state.meteorShowerTimer;
        HashMap<Structure, GameState.Structure> structures = new HashMap<>();
        for(var structure : state.structures){
            Structure s = Structure.load(structure, game);
            game.addObject(s);
            structures.put(s, structure);
        }
        for(Structure s : game.structures)s.postLoad(game, structures.get(s));
        for(int i = 0; i<state.workers; i++)game.addWorker();
        game.workerCooldown = state.workerCooldown;
        game.phase = state.phase;
        game.phaseCounter = state.phaseCounter;
        game.targetPopulation = state.targetPopulation;
        game.popPerFloor = state.popPerFloor;
        game.meteorShowerDelayMultiplier = state.meteorShowerDelay;
        game.meteorPhaseIntensityMult = state.meteorShowerIntensity;
        game.pendingExpedition = Expedition.load(state.pendingExpedition, game);
        for(var exp : state.activeExpeditions)
            game.activeExpeditions.add(Expedition.load(exp, game));
        for(var exp : state.finishedExpeditions)
            game.finishedExpeditions.add(Expedition.load(exp, game));
        game.fogTimer = state.fogTimer;
        game.cloudTimer = state.cloudTimer;
        game.fogTime = state.fogTime;
        game.fogTimeIncrease = state.fogTimeIncrease;
        game.fogIntensity = state.fogIntensity;
        game.fogHeightIntensity = state.fogHeightIntensity;
        game.secretTimer = state.secretTimer;
        game.secretWaiting = state.secretWaiting;
        game.observatory = state.observatoryUnlocked;
        game.time = state.time;
        for(String key : state.researches.keySet()){
            Research.valueOf(key).load(state.researches.get(key));
        }
        game.resources.clear();
        for(var res : state.resources){
            var item = Item.getItemByName(res.item);
            if(item==null)continue;
            game.resources.add(new ItemStack(item, res.count));
        }
        game.losing = state.losing;
        game.generatedBBox = new BoundingBox(state.bboxX, state.bboxY, state.bboxWidth, state.bboxHeight).toAABB();
        return game;
    }
    public void addCivilians(int civilians){
        for(Structure s : structures){
            if(s instanceof Skyscraper){
                Skyscraper sky = (Skyscraper)s;
                civilians = sky.addPop(civilians);
                if(civilians<=0)break;
            }
        }
    }
    public void addEnemy(Enemy e){
        if(tickingEnemies){
            nextEnemies.add(e);
        }else{
            enemies.add(e);
        }
    }
    public void addRandomEnemy(){
        if(rand.nextDouble()<(Enemy.strength)/100D){
            for(int i = 0; i<Math.min(10, Math.abs(rand.nextGaussian()*3)); i++){
                addEnemy(Enemy.randomEnemy(this));
            }
        }else{
            addEnemy(Enemy.randomEnemy(this));
        }
    }
    @Deprecated
    public static void drawLaser(float x1, float y1, float x2, float y2, float size, float innerR, float innerG, float innerB, float outerR, float outerG, float outerB){
        float xDiff = x2-x1;
        float yDiff = y2-y1;
        float dist = (float)Math.sqrt((xDiff*xDiff)+(yDiff*yDiff));
        Renderer.setColor(outerR, outerG, outerB, 1);
        for(int i = 0; i<dist; i++){
            float percent = i/dist;
            Renderer.fillRegularPolygon(x1+(xDiff*percent), y1+(yDiff*percent), 5, size/2f);
        }
        Renderer.setColor((innerR+outerR)/2, (innerG+outerG)/2, (innerB+outerB)/2, 1);
        for(int i = 0; i<dist; i++){
            float percent = i/dist;
            Renderer.fillRegularPolygon(x1+(xDiff*percent), y1+(yDiff*percent), 5, (size*(2/3f))/2f);
        }
        Renderer.setColor(innerR, innerG, innerB, 1);
        for(int i = 0; i<dist; i++){
            float percent = i/dist;
            Renderer.fillRegularPolygon(x1+(xDiff*percent), y1+(yDiff*percent), 5, (size*(1/3f))/2f);
        }
        Renderer.setColor(1, 1, 1, 1);
    }
    @Deprecated
    public static void drawConnector(float x1, float y1, float x2, float y2, float size, float innerR, float innerG, float innerB, float outerR, float outerG, float outerB){
        drawLaser(x1, y1, x2, y2, size, innerR, innerG, innerB, outerR, outerG, outerB);
        Renderer.setColor(outerR, outerG, outerB, 1);
        Renderer.fillRegularPolygon(x1, y1, 5, size*1.5f);
        Renderer.fillRegularPolygon(x2, y2, 5, size*1.5f);
        Renderer.setColor((innerR+outerR)/2, (innerG+outerG)/2, (innerB+outerB)/2, 1);
        Renderer.fillRegularPolygon(x1, y1, 5, size);
        Renderer.fillRegularPolygon(x2, y2, 5, size);
    }
    public void damageReport(){
        damageReportTimer = damageReportTime;
    }
    public Drone addDrone(Drone drone){
        drones.add(drone);
        return drone;
    }
    public void assignAllWorkers(){
        ArrayList<Task> tasks = new ArrayList<>();
        for(Worker worker : workers){
            if(worker.task!=null){
                if(worker.task instanceof TaskDemolish||worker.task.type==TaskType.REPAIR)
                    continue;
                tasks.add(worker.task);
            }
        }
        if(tasks.isEmpty()){
            return;
        }
        ArrayList<Worker> available = new ArrayList<>();
        for(Worker worker : workers){
            if(!worker.isWorking()){
                available.add(worker);
            }
        }
        while(!available.isEmpty()){
            for(Task task : tasks){
                available.remove(0).targetTask = task;
                if(available.isEmpty())break;
            }
        }
    }
    public boolean isDestroyed(){
        return lost;
//        for(MenuComponentBuilding building : buildings){
//            if(building instanceof MenuComponentBase) continue;
//            if(!(building instanceof MenuComponentWreck))return false;
//        }
//        return true;
    }
    public void phase(int i){
        phase(i, true);
    }
    public void phase(int i, boolean normal){
        i = Math.min(4, i);
        phaseCounter = 0;
        phase = i;
        switch(i){
            case 2:
                meteorShowerDelayMultiplier *= 0.9;
                meteorPhaseIntensityMult *= 2.5;
                break;
            case 3:
                meteorShowerDelayMultiplier *= 0.6;
                meteorPhaseIntensityMult *= 4;
                break;
            case 4:
                meteorShower = false;
                meteorShowerTimer = Integer.MAX_VALUE;
                meteorPhaseIntensityMult = 0;
                boolean mothership = false;
                for(Enemy e : enemies){
                    if(e instanceof EnemyMothership){
                        mothership = true;
                        break;
                    }
                }
                if(!mothership&&!isDestroyed()&&isPlayable()){
                    enemies.add(new EnemyMothership(this));
                    Sounds.fadeMusic();
                }
                break;
            default:
        }
        if(normal)updatePhaseMarker = true;
    }
    public void addCloud(){
        if(!Options.options.clouds)return;
        var worldBBox = getWorldBoundingBox();
        addCloud((int)worldBBox.min.x, (int)(rand.nextFloat() * worldBBox.getHeight() + worldBBox.min.y + Particle.CLOUD_HEIGHT * getShearFactor()));
    }
    public void addCloud(int x, int y){
        if(!Options.options.clouds)return;
        float rateOfChange = (float)((rand.nextDouble()-.4)/80);
        float speed = (float)(rand.nextGaussian()/10+1);
        int min = 0;
        double mod = 1;
        switch(phase){
            case 2:
                min += 2;
                mod += .05;
                break;
            case 3:
                min += 5;
                mod += .1;
                break;
            case 4:
                int mothershipPhase = 0;
                for(Enemy e : enemies){
                    if(e instanceof EnemyMothership){
                        mothershipPhase = Math.max(mothershipPhase, ((EnemyMothership)e).phase);
                    }
                }
                if(mothershipPhase>0){
                    switch(mothershipPhase){
                        case 2:
                            min += 12;
                            mod += .15;
                            break;
                        case 3:
                            min += 17;
                            mod += .175;
                            break;
                        case 4:
                            min += 22;
                            mod += .2;
                            break;
                        case 1:
                        default:
                            min += 10;
                            mod += .125;
                            break;
                    }
                }
                break;
        }
        if(Game.theme==Theme.SPOOKY){
            min += 12;
            mod += .15;
        }
        if(lost){
            min = Particle.rainThreshold;
            rateOfChange = Math.max(0, rateOfChange);
            speed *= .75;
        }
        float strength = rand.nextInt(42-min)+min;
        rateOfChange *= mod;
        if(won){
            strength = rand.nextInt(10);
        }
        int wide = rand.nextInt(25+(Game.theme==Theme.SPOOKY?8:(Game.theme==Theme.SNOWY?-3:0)))+5;
        int high = rand.nextInt(wide/5)+2;
        int height = 1;
        for(double X = 0; X<wide; X += .5){
            double percent = X/wide;
            if(percent>.75){
                if(rand.nextBoolean()&&rand.nextBoolean()&&height>1){
                    height--;
                }
            }else if(percent>.1){
                if(rand.nextBoolean()&&rand.nextBoolean()&&height<high){
                    height++;
                }
            }
            int xx = (int)(-(X*25)-50);
            if(Math.round(X)==Math.round(X*10)/10d){
                int Y = y;
                for(int i = 0; i<height; i++){
                    addParticleEffect(new Particle(this, xx+x, y, strength, rateOfChange, speed));
                    y -= 40;
                }
                y = Y;
            }else{
                int Y = y;
                for(int i = 0; i<height; i++){
                    addParticleEffect(new Particle(this, xx+x, y-20, strength, rateOfChange, speed));
                    y -= 40;
                }
                y = Y;
            }
        }
    }
    public void startFog(){
        if(!Options.options.fog||won)return;
        fogTime = 0;
        fogIntensity = rand.nextDouble()*.875;
        fogHeightIntensity = rand.nextDouble()*.4;
        fogTimeIncrease = (rand.nextInt(125)+25)*.000005;
        if(lost){
            fogIntensity *= 1.25;
            fogHeightIntensity *= 2;
            fogTimeIncrease /= 2.5;
        }
        //.9 intensity MAX
    }
    public void drawFog(){
        if(fogTime==0)return; // Fog isn't running
        double a = Math.sin(Math.PI*fogTime);
        double b = .5*Math.sin(Math.PI*(2*fogTime-.5))+.5;
        double height = b*fogIntensity*fogHeightIntensity;
        double density = a*fogIntensity;
        float o1 = (float)density;
        float o2 = (float)(density*height);
        double size = ParticleFog.SIZE/2*.75;
        AxisAlignedBoundingBox bbox = getWorldBoundingBox();
        int count = (int)(bbox.getHeight()/size+2);
        double xOffset = count/size;
//        for(int i = 0; i<count*10; i++){
//            float x = (int)(bbox.min.x-size-xOffset*i);
//            float y = (int)(bbox.min.y+bbox.getHeight()*rand.nextFloat());
//            float zMult = (float)(0.5+Math.abs(rand.nextGaussian()));
//            float z = ParticleFog.SIZE*zMult;
//            float particleDensity = MathUtil.lerp(o1, o2, zMult);
//            addParticleEffect(new ParticleFog(this, (int)x, (int)y, z, particleDensity));
//        }
        float stagger = (float)(rand.nextFloat()*size);
        for(int i = -1; i<count; i++){
            addParticleEffect(new ParticleFog(this, (int)(bbox.min.x-size-xOffset*i), (int)(bbox.min.y+i*size-50+stagger), ParticleFog.SIZE/2, o1));
            addParticleEffect(new ParticleFog(this, (int)(bbox.min.x-size-xOffset*i), (int)(bbox.min.y+i*size-50+stagger), ParticleFog.SIZE*1.2f, o2));
        }
    }
    private void stopFog(){
        fogTimeIncrease = fogTime = 0;
    }
    public RaycastResult damage(float x, float y){
        return damage(x, y, 1);
    }
    public RaycastResult damage(float x, float y, int damage){
        return damage(x, y, damage, null);
    }
    public RaycastResult damage(float x, float y, AsteroidMaterial material){
        return damage(x, y, 1, material);
    }
    public RaycastResult damage(float x, float y, int damage, AsteroidMaterial material){
        RaycastResult raycast = null;
        for(int i = 0; i<damage; i++){
            raycast = raycast2D(x, y, RaycastFlag.STRUCTURE, RaycastFlag.SHIELD);
            if(raycast.hitShield!=null){
                if(raycast.hitShield.shieldHit())continue;
                else{
                    raycast.hitShield = null; // The shield failed to absorb the hit.
                }
            }
            if(raycast.hitStructure!=null){
                if(raycast.hitStructure.onHit(raycast.hitPosition))continue;
                else{
                    raycast.hitStructure = null; // The structure refused to absorb the hit. (Probably not damageable)
                }
            }
            int dmgRad = 25;//TODO make this depend on asteroid and worker size
            for(Worker worker : workers){
                if(new BoundingBox(worker.x-dmgRad, worker.y-dmgRad, worker.width+dmgRad*2, worker.height+dmgRad*2).contains((int)x, (int)y)){
                    worker.damage();
                }
            }
            for(DroppedItem item : droppedItems){
                if(item.getPosition().distance(raycast.hitPosition)<=dmgRad){
                    item.damage();
                }
            }
            if(material!=null){
                if(material.forceDrop){
                    addItem(new DroppedItem(this, x, y, material.item));
                }else{
                    if(rand.nextBoolean()&&rand.nextBoolean()&&rand.nextBoolean()){
                        addItem(new DroppedItem(this, x+15-25, y+8-25, material.item));
                    }
                    if(rand.nextBoolean()&&rand.nextBoolean()&&rand.nextBoolean()){
                        addItem(new DroppedItem(this, x+8-25, y+28-25, material.item));
                    }
                    if(rand.nextBoolean()&&rand.nextBoolean()&&rand.nextBoolean()){
                        addItem(new DroppedItem(this, x+38-25, y+24-25, material.item));
                    }
                    if(rand.nextBoolean()&&rand.nextBoolean()&&rand.nextBoolean()){
                        addItem(new DroppedItem(this, x+23-25, y+34-25, material.item));
                    }
                }
            }
        }
        if(raycast==null)raycast = raycast2D(x, y, RaycastFlag.STRUCTURE); // damage was 0, don't hit shield.
        return raycast;
    }
    public Structure getStructure(int x, int y){
        Structure hit = null;
        for(Structure structure : structures)
            if(structure.getAxisAlignedBoundingBox().contains(new Vector3f(x, y, 0)))hit = structure;
        return hit;
    }
    public RaycastResult raycast2D(float targetX, float targetY, RaycastFlag... raycastFlags){
        RaycastResult result = new RaycastResult();
        result.hitPosition = new Vector3f(targetX, targetY, 0);
        for(Structure structure : structures){//TODO consider skew factor
            var bbox = structure.getAxisAlignedBoundingBox();
            if(targetX<bbox.min.x)continue;
            if(targetX>=bbox.max.x)continue;
            if(targetY>bbox.max.y)continue;
            if(targetY<bbox.min.y-bbox.max.z)continue;
            Vector3f impactPosition = new Vector3f(targetX, 0, 0);
            boolean hitFront = false;
            if(targetY<bbox.max.y-bbox.max.z){
                // hit the top of the structure
                impactPosition.z = bbox.max.z;
                impactPosition.y = targetY+impactPosition.z;
            }else{
                hitFront = true;
                // hit the front of the structure
                impactPosition.y = bbox.max.y;
                impactPosition.z = impactPosition.y-targetY;
            }
            if(impactPosition.z>result.hitPosition.z){
                result.hitPosition = impactPosition;
                result.hitStructure = structure;
                result.hitFront = hitFront;
            }
        }
        Logger.debug("Hit Ground: "+(result.hitStructure==null));
        for(Structure structure : structures){
            if(structure instanceof ShieldGenerator sg){
                //TODO set hit position to point on shield surface (keep as separate position, in case shield fails to absorb hit)
                if(MathUtil.distance(sg.getPosition(), result.hitPosition)<sg.getShieldSize()/2){
                    result.hitShield = sg;
                }
            }
        }
        return result;
    }
    /**
     * Push particles away from a location.
     *
     * @param x the X value
     * @param y the Y value
     * @param radius The radius of the push field
     * @param distance How far to push the particles
     */
    public void pushParticles(int x, int y, double radius, double distance, Particle.PushCause cause){
        pushParticles(x, y, radius, distance, 1, cause);
    }
    /**
     * Push particles away from a location.
     *
     * @param x the X value
     * @param y the Y value
     * @param radius The radius of the push field
     * @param distance How far to push the particles
     * @param fadeFactor How much the particles should fade
     * @param cause The force that's pushing the particles
     */
    public void pushParticles(int x, int y, double radius, double distance, double fadeFactor, Particle.PushCause cause){
        for(Particle particle : particles){
            if(particle.getPosition().distance(x, y, 0)<=radius){
                double mult = 1-(particle.getPosition().distance(x, y, 0)/radius);
                double distX = particle.getX()-x;
                double distY = particle.getY()-y;
                double totalDist = Math.sqrt(distX*distX+distY*distY);
                distX /= totalDist;
                distY /= totalDist;
                if(Double.isNaN(distX)){
                    continue;
                }
                particle.push(distX*distance*mult, distY*distance*mult, cause);
                particle.fade(fadeFactor*mult);
            }
        }
    }
    public void addWorker(int x, int y){
        thingsToAdd.add(new Worker(this, x, y));
    }
    public void playSecret(ArrayList<String> playableMusic){
        playSecret(secretWaiting, playableMusic);
        secretWaiting = -1;
    }
    private void playSecret(int secret, ArrayList<String> playableMusic){
        switch(secret){
            case 0://observatory
                if(getSunlight()>0){
                    return;
                }
                playableMusic.add("MysteryMusic3");
                addShootingStar();
                break;
        }
    }
    private void addShootingStar(){
        var bbox = getCityBoundingBox();
        addShootingStar(new ShootingStar(this, (int)(rand.nextFloat()*bbox.getWidth()+bbox.min.x), (int)(rand.nextFloat()*bbox.getHeight()+bbox.min.y)));
    }
    public ShootingStar addShootingStar(ShootingStar star){
        shootingStars.add(star);
        return star;
    }
    public Asteroid addAsteroid(Asteroid asteroid){
        addObject(asteroid);
        return asteroid;
    }
    protected void drawDayNightCycle(){
        Color noon = theme.day;
        Color night = theme.night;
        if(time>=dayNightCycle/8&&time<dayNightCycle/2-dayNightCycle/8){
            Renderer.setColor(noon);
        }
        if(time>=dayNightCycle/2-dayNightCycle/8&&time<dayNightCycle/2+dayNightCycle/8){
            float percent = (time-dayNightCycle/2+dayNightCycle/8)/(dayNightCycle/4f);
            float r = MathUtil.lerp(noon.getRed(), night.getRed(), percent)/255f;
            float g = MathUtil.lerp(noon.getGreen(), night.getGreen(), percent)/255f;
            float b = MathUtil.lerp(noon.getBlue(), night.getBlue(), percent)/255f;
            float a = MathUtil.lerp(noon.getAlpha(), night.getAlpha(), percent)/255f;
            Renderer.setColor(r, g, b, a);
        }
        if(time>=dayNightCycle/2+dayNightCycle/9&&time<dayNightCycle-dayNightCycle/8){
            Renderer.setColor(night);
        }
        if(time<dayNightCycle/8||time>=dayNightCycle-dayNightCycle/8){
            float newTime = time+dayNightCycle/8;
            if(newTime>=dayNightCycle){
                newTime -= dayNightCycle;
            }
            float percent = newTime/(dayNightCycle/4f);
            float r = MathUtil.lerp(night.getRed(), noon.getRed(), percent)/255f;
            float g = MathUtil.lerp(night.getGreen(), noon.getGreen(), percent)/255f;
            float b = MathUtil.lerp(night.getBlue(), noon.getBlue(), percent)/255f;
            float a = MathUtil.lerp(night.getAlpha(), noon.getAlpha(), percent)/255f;
            Renderer.setColor(r, g, b, a);
        }
        var bbox = getWorldBoundingBox();
        Renderer.fillRect(bbox.min.x, bbox.min.y, bbox.max.x, bbox.max.y, 0);
        Renderer.setColor(1, 1, 1, 1);
    }
    private Worker getAvailableWorker(int x, int y){
        Worker closest = null;
        double distance = Double.MAX_VALUE;
        for(Worker worker : workers){
            if(!worker.isWorking()){
                if(worker.getCenter().distance(x, y)<distance){
                    closest = worker;
                    distance = worker.getCenter().distance(x, y);
                }
            }
        }
        return closest;
    }
    /**
     * @return the amount of sunlight, 0 - 1
     */
    public double getSunlight(){
        if(time>=dayNightCycle/8&&time<dayNightCycle/2-dayNightCycle/8){
            return 1;
        }
        if(time>=dayNightCycle/2-dayNightCycle/8&&time<dayNightCycle/2+dayNightCycle/8){
            double percent = (time-dayNightCycle/2+dayNightCycle/8)/(dayNightCycle/4d);
            return 1-percent;
        }
        if(time>=dayNightCycle/2+dayNightCycle/9&&time<dayNightCycle-dayNightCycle/8){
            return 0;
        }
        if(time<dayNightCycle/8||time>=dayNightCycle-dayNightCycle/8){
            double newTime = time+dayNightCycle/8;
            if(newTime>=dayNightCycle){
                newTime -= dayNightCycle;
            }
            double percent = newTime/(dayNightCycle/4d);
            return percent;
        }
        return -1;
    }
    private ArrayList<PowerNetwork> getPowerNetworks(){
        if(powerNetworks.isEmpty()){
            ArrayList<Structure> possibilities = new ArrayList<>();
            possibilities.addAll(structures);
            boolean added = true;
            while(added){
                PowerNetwork network = null;
                added = false;
                for(Structure b : possibilities){
                    network = PowerNetwork.detect(structures, b);
                    if(network!=null){
                        powerNetworks.add(network);
                        added = true;
                        break;
                    }
                }
                if(network!=null){
                    possibilities.removeAll(network.supply);
                    possibilities.removeAll(network.demand);
                }
            }
        }
        return powerNetworks;
    }
    private ArrayList<StarlightNetwork> getStarlightNetworks(){
        if(starlightNetworks.isEmpty()){
            ArrayList<Structure> possibilities = new ArrayList<>();
            possibilities.addAll(structures);
            boolean added = true;
            while(added){
                StarlightNetwork network = null;
                added = false;
                for(Structure s : possibilities){
                    network = StarlightNetwork.detect(structures, s);
                    if(network!=null){
                        starlightNetworks.add(network);
                        added = true;
                        break;
                    }
                }
                if(network!=null){
                    possibilities.removeAll(network.supply);
                    possibilities.removeAll(network.demand);
                }
            }
        }
        return starlightNetworks;
    }
    public void notify(String notification, int time){
        for(Notification not : notifications){
            if(not.name.equals(notification)&&!not.isDying()){
                not.add();
                not.time = Math.max(not.time, time);
                return;
            }
        }
        notifications.add(new Notification(notification, time));
    }
    public void notify(String notification, String value, int time){
        for(Notification not : notifications){
            if(not.name.startsWith(notification)&&!not.isDying()){
                not.name = notification+value;
                not.time = Math.max(not.time, time);
                return;
            }
        }
        notifications.add(new Notification(notification+value, time));
    }
    public void notify(String notification, String value){
        notify(notification, value, 15);
    }
    public void notify(String notification){
        notify(notification, 15);
    }
    public void notifyOnce(String notification, int time){
        for(Notification not : notifications){
            if(not.name.equals(notification)&&!not.isDying()){
                not.time = Math.max(not.time, time);
                return;
            }
        }
        notifications.add(new Notification(notification, time));
    }
    public void notifyOnce(String notification){
        notifyOnce(notification, 15);
    }
    public void refreshNetworks(){
        powerNetworks.clear();
        starlightNetworks.clear();
    }
    private void assignWorker(Task task){
        for(Worker worker : workers){
            if(worker.isAvailable()){
                worker.task(task);
                return;
            }
        }
    }
    public void researchEvent(ResearchEvent event){
        for(Research research : Research.values()){
            research.event(event);
        }
    }
    public synchronized void setHideSkyscrapers(boolean hide){
        hideSkyscrapers = hide;
        for(Structure structure : structures){
            if(structure instanceof Skyscraper sky&&!sky.falling){
                sky.setStatic(!hide);
            }
        }
    }
    public synchronized void setHoveredStructure(Structure structure){
        hoveredStructure = structure;
    }
    public synchronized Structure getMouseoverStructure(double x, double y){
        Structure hit = null;
        Structure hiddenFootprint = null;
        double nearestZ = Double.NEGATIVE_INFINITY;
        for(Structure structure : structures){
            var bounds = structure.getAxisAlignedBoundingBox();
            if(x<bounds.min.x||x>bounds.max.x)continue;
            if(hideSkyscrapers&&structure instanceof Skyscraper){
                if(y>=bounds.min.y&&y<=bounds.max.y)hiddenFootprint = structure;
                continue;
            }
            // Invert projectedY = worldY - shear * Z along the cursor ray.
            double minZ = Math.max(0, Math.max(bounds.min.z, (bounds.min.y-y)/getShearFactor()));
            double maxZ = Math.min(bounds.max.z, (bounds.max.y-y)/getShearFactor());
            if(maxZ>=minZ&&maxZ>=nearestZ){
                hit = structure;
                nearestZ = maxZ;
            }
        }
        return hit==null?hiddenFootprint:hit;
    }
    public boolean canLose(){
        return isPlayable();
    }
    public ArrayList<String> getDebugData(){
        ArrayList<String> debug = new ArrayList<>();
        debug.clear();
        debug.add("Level "+level);
        debug.add("Version "+VersionManager.currentVersion);
        debug.add("Furnace XP: "+furnaceXP);
        debug.add("Enemy Strength: "+Enemy.strength);
        debug.add("Enemy Timer: "+enemyTimer);
        debug.add("Dropped items: "+droppedItems.size());
        HashMap<Item, Integer> items = new HashMap<>();
        for(DroppedItem item : droppedItems){
            if(items.containsKey(item.item)){
                items.put(item.item, items.get(item.item)+1);
            }else{
                items.put(item.item, 1);
            }
        }
        for(Item item : items.keySet()){
            int amount = items.get(item);
            debug.add(" - "+amount+" "+item.name+" ("+Math.round(amount/(double)droppedItems.size()*100)+"%)");
        }
        debug.add("Meteor timer: "+meteorTimer);
        debug.add("Meteor Shower: "+meteorShower);
        debug.add("Meteor Shower Timer: "+meteorShowerTimer);
        debug.add("Workers: "+workers.size());
        for(int i = 0; i<workers.size(); i++){
            Worker w = workers.get(i);
            if(w.targetItem!=null)debug.add("Worker "+(i+1)+": Targeted item");
            if(w.grabbedItem!=null)debug.add("Worker "+(i+1)+": Grabbed item");
            if(w.targetTask!=null)debug.add("Worker "+(i+1)+": Targeted task");
            if(w.task!=null)debug.add("Worker "+(i+1)+": Working");
        }
        debug.add("Worker Cooldown: "+workerCooldown);
        debug.add("Total Structures: "+structures.size());
        HashMap<StructureType, Integer> theStructures = new HashMap<>();
        for(Structure structure : structures){
            if(theStructures.containsKey(structure.type)){
                theStructures.put(structure.type, theStructures.get(structure.type)+1);
            }else{
                theStructures.put(structure.type, 1);
            }
        }
        debug.add("Structures: "+structures.size());
        for(StructureType structure : theStructures.keySet()){
            int amount = theStructures.get(structure);
            debug.add(" - "+amount+" "+structure.getDisplayName()+" ("+Math.round(amount/(double)structures.size()*100)+"%)");
        }
        if(selectedStructure!=null){
            debug.add("Selected structure: ");
            ArrayList<String> data = new ArrayList<>();
            selectedStructure.getDebugInfo(data);
            for(String s : data){
                debug.add(" - "+s);
            }
        }
        debug.add("Phase: "+phase);
        debug.add("Target population: "+targetPopulation);
        debug.add("Population per floor: "+popPerFloor);
        debug.add("Meteor Shower Delay Multiplier: "+meteorShowerDelayMultiplier);
        debug.add("Meteor Phase Intensity Multiplier: "+meteorPhaseIntensityMult);
        debug.add("Meteor Manual Intensity Multiplier: "+meteorManualIntensityMult);
        if(pendingExpedition!=null){
            debug.add("Pending Expedition: "+pendingExpedition.toString());
        }
        debug.add("Active Expeditions: "+activeExpeditions.size());
        for(Expedition e : activeExpeditions){
            debug.add(" - "+e.toString());
        }
        debug.add("Finished Expeditions: "+finishedExpeditions.size());
        for(Expedition e : finishedExpeditions){
            debug.add(" - "+e.toString());
        }
        debug.add("Particles: "+particles.size());
        debug.add("Fog Timer: "+fogTimer);
        debug.add("Cloud Timer: "+cloudTimer);
        debug.add("Fog time: "+fogTime);
        debug.add("Fog time increase: "+fogTimeIncrease);
        debug.add("Fog intensity: "+fogIntensity);
        debug.add("Fog Height intensity: "+fogHeightIntensity);
        debug.add("Super secret timer: "+secretTimer);
        debug.add("Save timer: "+(saveInterval-saveTimer));
        if(secretWaiting!=-1)debug.add("Pending Secret: "+secretWaiting);
        debug.add("Time: "+time);
        return debug;
    }
    private boolean canFastForward(){
        if(!workers.isEmpty())return false;
        if(lost)return false;
        if(losing>-1)return false;
        if(won)return false;
        for(Enemy e : enemies){
            if(e instanceof EnemyMothership){
                return false;
            }
        }
        return true;
    }
    private void generateCity(BoundingBox bbox){
        worldGenerator.generateCity(this, bbox);
        //<editor-fold defaultstate="collapsed" desc="Calculating Population per floor">
        if(popPerFloor==-1){
            int floorCount = 0;
            for(Structure structure : structures){
                if(structure instanceof Skyscraper){
                    Skyscraper sky = (Skyscraper)structure;
                    floorCount += sky.floorCount;
                }
            }
            double d = rand.nextDouble()/10+.7;
            targetPopulation = (int)Math.round(100*floorCount*d);
            popPerFloor = (int)Math.round(targetPopulation/(double)floorCount);
        }
        //</editor-fold>
        addWorker();
        generatedBBox = bbox.toAABB();
    }
    private void generate(BoundingBox boundingBox){
        worldGenerator.generate(this, boundingBox);
    }
    public double getXGamePadding(){
        return Math.max(DizzyEngine.screenSize.x/MenuGame.minZoom/4, getCityBoundingBox().getWidth()/2);
    }
    public double getYGamePadding(){
        return Math.max(DizzyEngine.screenSize.y/MenuGame.minZoom/4, getCityBoundingBox().getHeight()/2);
    }
    public static enum Theme{
        NORMAL("normal", new Color(255, 216, 0, 32), new Color(22, 36, 114, 72), new Color(255, 255, 255, 255)),
        SNOWY("snowy", new Color(255, 244, 179, 15), new Color(20, 33, 107, 72), new Color(31, 31, 31, 255)),
        SPOOKY("normal", new Color(255, 200, 0, 32), new Color(16, 27, 86, 72), new Color(255, 252, 250, 255));
        private final String texture;
        private final Color day;
        private final Color night;
        private final Color text;
        private Theme(String texture, Color day, Color night, Color text){
            this.texture = texture;
            this.day = day;
            this.night = night;
            this.text = text;
        }
        public String tex(){
            return texture;
        }
        public int getBackgroundTexture(int level){
            return ResourceManager.getTexture(getBackgroundTextureS(level));
        }
        public String getBackgroundTextureS(int level){
            return "/textures/background/level "+level+"/"+texture+".png";
        }
        public void applyTextColor(){
            Renderer.setColor(text);
        }
    }
    public static void refreshTheme(){
        GregorianCalendar calendar = new GregorianCalendar();
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);
        Game.theme = Game.Theme.NORMAL;
        if(Options.options.theme==2){
            Game.theme = Game.Theme.SNOWY;
        }
        if(Options.options.theme==0&&(month==0||month==11)){
            Game.theme = Game.Theme.SNOWY;
        }
        if(Game.theme==Game.Theme.NORMAL&&month==9&&day>=25){
            Game.theme = Game.Theme.SPOOKY;
        }
    }
    public boolean isPlayable(){
        return !(won||lost);
    }
    public ArrayList<Action> getActions(MenuGame menu){
        ArrayList<Action> actions = new ArrayList<>();
        if(selectedStructure!=null){
            if(selectedStructure.type.isDamagable()){
                actions.add(new Action("Repair", new TaskRepair(selectedStructure)));
                actions.add(new Action("Repair All", new TaskRepairAll(selectedStructure)));
            }
            if(selectedStructure.type.getMaxLevel()>1){
                if(selectedStructure.canUpgrade()){
                    actions.add(new Action("Upgrade", new TaskUpgrade(selectedStructure)));
                }else{
                    actions.add(new Action("Maxed", null, () -> {
                        return false;
                    }));
                }
            }
            ArrayList<Upgrade> upgrades = selectedStructure.getAvailableUpgrades();
            if(!upgrades.isEmpty()){
                actions.add(new Action(5));
                for(Upgrade upgrade : upgrades){
                    actions.add(new Action("Install "+upgrade.toString(), new TaskSpecialUpgrade(selectedStructure, upgrade)));
                }
                actions.add(new Action(5));
            }
            selectedStructure.getActions(menu, actions);
            if(selectedStructure instanceof StructureDemolishable){
                actions.add(new Action("Demolish", new TaskDemolish(selectedStructure)).setImportant());
            }
            if(selectedStructure.task!=null){
                actions.add(new Action("Add Worker", () -> {
                    if(selectedStructure==null)return;
                    Worker worker = getAvailableWorker((int)selectedStructure.getPosition().x, (int)selectedStructure.getPosition().y);
                    if(worker==null)return;
                    worker.targetTask = selectedStructure.task;
                }, () -> {
                    return getAvailableWorker((int)selectedStructure.getPosition().x, (int)selectedStructure.getPosition().y)!=null;
                }));
                actions.add(new Action("Cancel Task", () -> {
                    selectedStructure.task.cancel();
                }, () -> {
                    return true;
                }).setImportant());
            }
        }
        return actions;
    }
    private AxisAlignedBoundingBox cachedCityBoundingBox = null;
    public AxisAlignedBoundingBox getCityBoundingBox(){
        if(cachedCityBoundingBox!=null)return new AxisAlignedBoundingBox(cachedCityBoundingBox);
        if(structures.isEmpty())return new AxisAlignedBoundingBox();
        ArrayList<Structure> buildings = new ArrayList<>();
        for(Structure s : structures){
            if(!s.type.isDecoration())buildings.add(s);
        }
        return new AxisAlignedBoundingBox(cachedCityBoundingBox = AxisAlignedBoundingBox.enclosing(buildings).expand(100));
    }
    public AxisAlignedBoundingBox getWorldBoundingBox(){
        AxisAlignedBoundingBox cityBBox = getCityBoundingBox();
        cityBBox.min.x-=getXGamePadding();
        cityBBox.min.y-=getYGamePadding();
        cityBBox.max.x+=getXGamePadding();
        cityBBox.max.y+=getYGamePadding();
        return cityBBox;
    }
    public AxisAlignedBoundingBox getViewBoundingBox(){
        var box = new AxisAlignedBoundingBox();
        box.min = new Vector3f((int)(-panX/zoom-DizzyEngine.screenSize.x/zoom/2), (int)(-panY/zoom-DizzyEngine.screenSize.y/zoom/2), 0);
        box.max = new Vector3f((int)(DizzyEngine.screenSize.x/zoom), (int)(DizzyEngine.screenSize.y/zoom), 0).add(box.min);
        return box.expand(1);
    }
}
