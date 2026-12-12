package planetaryprotector.structure;
import com.thizthizzydizzy.dizzyengine.graphics.composite.CompositeLayer;
import java.util.ArrayList;
import java.util.List;
import planetaryprotector.game.Action;
import planetaryprotector.game.Game;
import planetaryprotector.menu.MenuGame;
import planetaryprotector.menu.ingame.MenuExpedition;
public class Base extends Structure{
    private static final int LAST_DOOR_FRAME = 16;
    public int door = 0;
    public int deathTick = -1;
    public Base(Game game, int x, int y){
        super(StructureType.BASE, game, x, y, 100, 100);
    }
    @Override
    public void tick(){
        super.tick();
        if(game==null)return;
        if(!game.paused){
            int doorX = getWorkerX();
            int doorY = getWorkerY();
            boolean open = game.workerCooldown<=LAST_DOOR_FRAME;
            for(var worker : game.workers){
                if(!worker.dead&&worker.getCenter().distance(doorX, doorY)<=25){
                    open = true;
                    break;
                }
            }
            door = Math.clamp(door+(open?1:-1), 0, LAST_DOOR_FRAME);
        }
//        if(deathTick>-1){
//            if(deathTick%10==0&&deathTick<100){
//                game.addParticleEffect(new Particle(game, x+game.rand.nextInt(100), y+game.rand.nextInt(100), ParticleEffectType.EXPLOSION, 1));
//            }
//            if(deathTick==100){
//                game.addParticleEffect(new Particle(game, x+50, y+51, ParticleEffectType.EXPLOSION, 10));
//                game.replaceStructure(this, new Wreck(game, x, y, 0));
//            }
//        }
    }
    @Override
    public void destroy(){
        if(deathTick<451){
            deathTick++;
        }
    }
//    @Override
//    public void renderBackground(){
//        Renderer.fillRect(x, y, x+width, y+height, StructureType.EMPTY_PLOT.getTexture());
//        super.renderBackground();
//    }
    @Override
    public boolean usesComposite(){
        return true;
    }
    @Override
    protected void collectTopFaceLayers(List<CompositeLayer> layers){
        super.collectTopFaceLayers(layers);
        addDoorLayer(layers, true);
    }
    @Override
    protected void collectFrontFaceLayers(List<CompositeLayer> layers){
        super.collectFrontFaceLayers(layers);
        addDoorLayer(layers, false);
    }
    private void addDoorLayer(List<CompositeLayer> layers, boolean top){
        var size = getSize();
        float split = size.y/(size.y+size.z);
        layers.add(1, new CompositeLayer("base:door", type.getTexture("door/"+door),
            0, 0, 1, 1, 1, 1, 1, 1, true, 0, top?0:split, 1, top?split:1));
    }
//    @Override
//    public void renderForeground(){
//        super.renderForeground();
//        Game.theme.applyTextColor();
//        if(game.finishedExpeditions.size()>0){
//            Renderer.drawText(x, y+height-height/8, x+width, y+height, game.finishedExpeditions.size()+"");
//        }
//        Renderer.setColor(1, 1, 1, 1);
//    }
    public static Base loadSpecific(Object cfg, Game game, int x, int y) {
        Base base = new Base(game, x, y);
        return base;
    }
    @Override
    public void getDebugInfo(ArrayList<String> data) {
        super.getDebugInfo(data);
        data.add("Door: "+door);
        data.add("Death Tick: "+deathTick);
    }
    public int getWorkerX(){
        return Math.round(getPosition().x);
    }
    public int getWorkerY(){
        return Math.round(getPosition().y+getSize().y/2);
    }
    @Override
    public void getActions(MenuGame menu, ArrayList<Action> actions){
        actions.add(new Action("Assign All Workers", game::assignAllWorkers, () -> {
            return true;
        }));
        if(game.phase>=2){
            actions.add(new Action("Damage Report", game::damageReport, () -> {
                return true;
            }));
        }
        if(game.phase>=3){
            actions.add(new Action("Expeditions", () -> {
                menu.openOverlay(new MenuExpedition(menu));
            }, () -> {
                return game.workers.size()>1;
            }));
        }
    }
}
