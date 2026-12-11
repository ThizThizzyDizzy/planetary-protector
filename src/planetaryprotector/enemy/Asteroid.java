package planetaryprotector.enemy;
import com.thizthizzydizzy.dizzyengine.ResourceManager;
import com.thizthizzydizzy.dizzyengine.collision.AxisAlignedBoundingBox;
import com.thizthizzydizzy.dizzyengine.graphics.Renderer;
import com.thizthizzydizzy.dizzyengine.graphics.Shader;
import com.thizthizzydizzy.dizzyengine.world.object.SizedWorldObject;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL13.*;
import planetaryprotector.Options;
import planetaryprotector.game.Game;
import planetaryprotector.particle.Particle;
import planetaryprotector.particle.ParticleEffectType;
public class Asteroid extends SizedWorldObject{
    private static Shader shader;
    public AsteroidMaterial material;
    private boolean hit;
    public boolean drop = true;
    private final int particulate;
    public static final int PARTICULATE_NEVER = 0;
    /**
     * enables particulate meteors only if the settings allow
     */
    public static final int PARTICULATE_SETTINGS = 1;
    public static final int PARTICULATE_ALWAYS = 2;
    private final int particleResolution = Options.options.particles*6;
    /**
     * when the asteroid hits the ground
     */
    private static final int frames = 19;
    private static final int hitFrame = 12;
    private int frame = 0;//the amount this has fallen
    public final float targetX, targetY;
    private final Game game;
    private static final int SPAWN_HEIGHT = 8000;
    private final int approachHeight;
    private boolean isFront;
    /**
     * @param x
     * @param y
     * @param material the material of the asteroid
     * @param particulate 0=never, 1=only if settings allow, 2=always
     */
    public Asteroid(Game game, int x, int y, AsteroidMaterial material, int particulate){
        this.game = game;
        this.targetX = x;
        this.targetY = y;
        approachHeight = (int)game.getCityBoundingBox().max.z+100;
        setSize(new Vector3f(50, 50, 0));
        this.material = material;
        this.particulate = particulate;
        setPosition(flightPosition(SPAWN_HEIGHT));
    }
    @Override
    public void render(){
        if(isDead())return;
        float w = getSize().x;
        float h = getSize().y;
        float v1 = 1-(frame/(float)frames);
        float v2 = 1-((frame+1f)/frames);
        int stoneTex = ResourceManager.getTexture("/textures/asteroids/stone.png");
        var color = material.color;
        int oreTex = color==null?0:ResourceManager.getTexture("/textures/asteroids/ore.png");
        if(shader==null)shader = Shader.loadInternal("asteroid.vert", "asteroid.frag");
        Renderer.setShader(shader);
        Renderer.restoreView();
        Renderer.restoreProjection();
        shader.setUniform1i("ore", 1);
        if(color==null)shader.setUniform4f("oreTint", 0, 0, 0, 0);
        else shader.setUniform4f("oreTint", color.getRed()/255f, color.getGreen()/255f, color.getBlue()/255f, 1);

        glActiveTexture(GL_TEXTURE1);
        int previousTexture = glGetInteger(GL_TEXTURE_BINDING_2D);
        glBindTexture(GL_TEXTURE_2D, oreTex);
        glActiveTexture(GL_TEXTURE0);
        // Lift impact sprites clear of the struck face along the view ray.
        float lift = hit?.25f:0;
        Renderer.pushModel(new Matrix4f().translation(0, lift*game.getShearFactor(), lift));
        try{
            if(isFront){
                Renderer.fillRectXZ(-w/2, -h/2, w/2, h/2, 0, stoneTex, 0, v2, 1, v1);
            }else{
                Renderer.fillRect(-w/2, -h/2, w/2, h/2, stoneTex, 0, v1, 1, v2);
            }
        }finally{
            Renderer.popModel();
            Renderer.resetShader();
            glActiveTexture(GL_TEXTURE1);
            glBindTexture(GL_TEXTURE_2D, previousTexture);
            glActiveTexture(GL_TEXTURE0);
        }
    }
    public org.joml.Vector2f getCenter(){
        return new org.joml.Vector2f(targetX, targetY);
    }
    public void tick(){
        if(isDead())return;
        frame++;
        if(hit){
            if(frame>=frames){
                remove();
            }
            return;
        }
        Vector3f previous = getPosition();
        Vector3f pos;
        if(frame==hitFrame){
            hit = true;
            var raycast = game.damage((int)targetX, (int)targetY, drop?material:null);
            isFront = raycast.hitFront;
            pos = raycast.hitPosition;
        }else{
            float height = SPAWN_HEIGHT-(SPAWN_HEIGHT-approachHeight)*(frame/(float)hitFrame);
            pos = flightPosition(height);
        }
        if(isParticulate()){
            for(int i = 0; i<particleResolution; i++){
                Vector3f trail = previous.lerp(pos, i/(float)particleResolution, new Vector3f());
                Particle particle = new Particle(game, (int)trail.x, (int)trail.y, ParticleEffectType.SMOKE);
                particle.setPosition(trail);
                particle.setSize(new Vector3f(25, 25, 25));
                game.addParticleEffect(particle);
            }
        }
        setPosition(pos);
        if(hit){
            game.pushParticles((int)targetX, (int)targetY, getSize().x*2, getSize().x/8, Particle.PushCause.ASTEROID);
        }
    }
    private Vector3f flightPosition(float height){
        float offset = isParticulate()?(height-approachHeight)/100:0;
        return new Vector3f(targetX-offset, targetY+height*game.getShearFactor()-offset, height);
    }
    @Override
    public AxisAlignedBoundingBox getAxisAlignedBoundingBox(){
        AxisAlignedBoundingBox bbox = new AxisAlignedBoundingBox();
        bbox.min.set(getSize()).mul(-.5f).add(getPosition()).add(0, 0, getSize().z/2);
        bbox.max.set(getSize()).mul(.5f).add(getPosition()).add(0, 0, getSize().z/2);
        return bbox;
    }
    private boolean isParticulate(){
        switch(particulate){
            case 0:
                return false;
            case 1:
                return Options.options.particulateMeteors;
            case 2:
                return true;
        }
        return true;
    }
}
