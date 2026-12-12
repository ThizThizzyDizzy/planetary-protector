package planetaryprotector.structure.task;
import com.thizthizzydizzy.dizzyengine.graphics.Renderer;
import org.joml.Matrix4f;
import planetaryprotector.anim.Animation;
public class TaskAnimation{
    private final Animation animation;
    private final TaskAnimated task;
    public TaskAnimation(TaskAnimated task){
        animation = task.getAnimation();
        this.task = task;
        task.anim = this;
    }
    public boolean isDone(){
        return task.finished||task.cancelled||task.structure.isDead()||animation.isEmpty();
    }
    public void draw(){
        if(isDone())return;
        int lastFrame = animation.length()-1;
        int frame = Math.clamp(Math.round(task.progress()*lastFrame), 0, lastFrame);
        int texture = animation.getTexture(frame);
        var position = task.structure.getPosition();
        var size = task.structure.getSize();
        float left = position.x-size.x/2;
        float right = position.x+size.x/2;
        float back = position.y-size.y/2;
        float front = position.y+size.y/2;
        float base = position.z;
        if(task instanceof TaskSkyscraperAddFloor)base += size.z;
        float roof = base+Math.max(0, task.getHeight()-size.y);
        float roofV = 1-Math.min(1, size.y/task.getHeight());
        float u1 = task.getVariant()/(float)task.getVariants();
        float u2 = (task.getVariant()+1)/(float)task.getVariants();

        if(roofV==0&&u1==0&&u2==1){
            Renderer.fillXYRect(left, back, right, front, roof, texture);
        }else{
            // The UV-aware 2D rectangle helper adds one unit of Z.
            Renderer.pushModel(new Matrix4f().translation(0, 0, roof-1));
            Renderer.fillRect(left, back, right, front, texture, u1, roofV, u2, 1);
            Renderer.popModel();
        }
        if(roof>base){
            Renderer.fillRectXZ(left, base, right, roof, front, texture, u1, roofV, u2, 0);
        }
    }
}
