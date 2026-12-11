import com.thizthizzydizzy.dizzyengine.*;
import com.thizthizzydizzy.dizzyengine.debug.performance.PerformanceOverlay;
import com.thizthizzydizzy.dizzyengine.graphics.Renderer;
import com.thizthizzydizzy.dizzyengine.graphics.composite.CompositeManager;
import com.thizthizzydizzy.dizzyengine.graphics.text.Font;
import java.io.*;
import java.nio.*;
import java.util.*;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;
import planetaryprotector.*;
import planetaryprotector.game.*;
import planetaryprotector.particle.Particle;
import planetaryprotector.structure.*;

/** Real new-world/20 Hz simulation regression. Run in a fresh JVM per engine jar.
 * Fixed seed; normal Grid generator; two central skyscrapers collapse at 2/5/8s.
 * No quiet-period bypass or prewarming. CSV excludes optional video readback.
 */
public class NewWorldBakeBenchmark {
    static Throwable failure;
    static final String OUT=System.getProperty("out.dir","artifacts/bake-benchmark/after");
    public static void main(String[] args)throws Exception{
        new File(OUT).mkdirs();
        DizzyEngine.startMaximized=false;DizzyEngine.init("Planetary Protector - new world bake benchmark");
        GLFW.glfwSetWindowSize(DizzyEngine.window,1280,720);GLFW.glfwSwapInterval(0);
        System.out.println("RENDERER="+GL11.glGetString(GL11.GL_RENDERER));
        Particle.init();PerformanceOverlay.initialize();
        Renderer.setDefaultFont(Font.loadFont(ResourceManager.loadData(ResourceManager.getInternalResource("/assets/fonts/high_resolution.ttf"))));
        Options.options.theme=1;Game.refreshTheme();
        var grid=WorldGenerator.getWorldGenerator(1,"grid");
        var seeded=new WorldGenerator("benchmark",1){
            public void generateCity(Game g,BoundingBox b){g.rand.setSeed(78123);grid.generateCity(g,b);}
            public void generate(Game g,BoundingBox b){grid.generate(g,b);}
            public int getGenerationBuffer(){return grid.getGenerationBuffer();}
        };
        Game game=Game.generate("benchmark",1,seeded,new BoundingBox(-600,-400,1200,800),Story.stories.get(1).get(0),false);
        game.zoom=1;game.panY=80;
        Options.options.compositeStructures=!Boolean.getBoolean("direct");
        DizzyEngine.addLayer(game);
        var driver=new Driver(game);driver.zIndex=DizzyLayer.Z_INDEX_OFFSET_DEBUG+1;DizzyEngine.addLayer(driver);
        DizzyEngine.start();
        if(failure!=null)throw new AssertionError("Benchmark failed",failure);
    }
    static class Driver extends DizzyLayer{
        final Game game;final List<Skyscraper> skies=new ArrayList<>();
        final List<Double> finalSecondSavings=new ArrayList<>();
        PrintWriter csv;long start,prev;int frame,ticks,event;double first99=-1;Process encoder;OutputStream video;double nextVideo;
        ByteBuffer pixels=BufferUtils.createByteBuffer(1280*720*4);
        Driver(Game game)throws Exception{
            this.game=game;
            for(var s:game.structures)if(s instanceof Skyscraper sky)skies.add(sky);
            skies.sort(Comparator.comparingDouble(s->s.getPosition().length()));
            csv=new PrintWriter(new File(OUT,"frames.csv"));
            csv.println("seconds,frame,frame_ms,net_saved_percent,bakes,bake_layers,baseline,scene_draws,cpu_bake_ms,gpu_bake_ms,budget_ms,falling,resident");
            if(Boolean.getBoolean("video")){
                encoder=new ProcessBuilder("ffmpeg","-y","-loglevel","error","-f","rawvideo","-pixel_format","rgba","-video_size","1280x720","-framerate","20","-i","-","-vf","vflip","-c:v","libx264","-preset","ultrafast","-crf","20","-pix_fmt","yuv420p",new File(OUT,"new-world.mp4").getPath()).inheritIO().redirectInput(ProcessBuilder.Redirect.PIPE).start();
                video=encoder.getOutputStream();
            }
        }
        public void init(){}
        public void cleanup(){}
        public void render(double delta){
            long now=System.nanoTime();if(start==0){start=prev=now;DizzyEngine.hostedKey(0,GLFW.GLFW_KEY_F11,GLFW.GLFW_PRESS,0);DizzyEngine.hostedKey(0,GLFW.GLFW_KEY_F11,GLFW.GLFW_PRESS,0);DizzyEngine.hostedKey(0,GLFW.GLFW_KEY_F11,GLFW.GLFW_PRESS,0);DizzyEngine.hostedKey(0,GLFW.GLFW_KEY_PAGE_DOWN,GLFW.GLFW_PRESS,0);}
            double t=(now-start)/1e9,ms=(now-prev)/1e6;prev=now;frame++;
            var stats=CompositeManager.getFrameStats();var timing=CompositeManager.getBakeTimings();
            double saved=stats.baselineDraws()==0?0:100.0*stats.netSavedDraws()/stats.baselineDraws();
            if(t>=15)finalSecondSavings.add(saved);
            if(first99<0&&saved>=99){first99=t;System.out.println("FIRST_99_SECONDS="+t);}
            long falling=skies.stream().filter(s->s.falling).count();
            csv.printf(Locale.ROOT,"%.6f,%d,%.6f,%.6f,%d,%d,%d,%d,%.6f,%.6f,%.6f,%d,%d%n",t,frame,ms,saved,stats.bakes(),stats.bakeLayers(),stats.baselineDraws(),stats.sceneDraws(),timing.cpuMillis(),timing.lastGpuMillis(),timing.budgetMillis(),falling,CompositeManager.getResidentTextureCount());
            if(frame%60==0)csv.flush();
            try{
                if(video!=null&&t>=nextVideo){
                    pixels.clear();GL11.glReadPixels(0,0,1280,720,GL11.GL_RGBA,GL11.GL_UNSIGNED_BYTE,pixels);
                    byte[] bytes=new byte[pixels.remaining()];pixels.get(bytes);
                    do{video.write(bytes);nextVideo+=.05;}while(nextVideo<=t);
                }
                if(t>=16){
                    Collections.sort(finalSecondSavings);
                    double finalMedian=finalSecondSavings.get(finalSecondSavings.size()/2);
                    if(Boolean.getBoolean("verify") && (first99<0 || first99>5 || finalMedian<99))failure=new AssertionError("Warmup/steady savings target failed: first99="+first99+" final median="+finalMedian);
                    csv.close();if(video!=null){video.close();encoder.waitFor();}System.out.println("DONE frames="+frame+" first99="+first99+" bakes="+CompositeManager.getBakeCount());DizzyEngine.stop();return;}
                // Advance the real game at 20 Hz, independent of rendering rate.
                while(ticks<Math.floor(t*20)){game.tick();ticks++;}
                if(event<3&&t>=2+event*3){for(int i=0;i<2;i++)skies.get(event*2+i).destroy();event++;}
            }catch(Exception ex){csv.close();failure=ex;DizzyEngine.stop();}
        }
    }
}
