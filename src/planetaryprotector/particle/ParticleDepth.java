package planetaryprotector.particle;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL13.*;
import static org.lwjgl.opengl.GL30.*;
import com.thizthizzydizzy.dizzyengine.DizzyEngine;
import java.nio.ByteBuffer;

/** Snapshot of the opaque world depth used to fade particles at intersections. */
public final class ParticleDepth implements AutoCloseable{
    private int framebuffer;
    private int texture;
    private int width;
    private int height;

    private void capture(int width, int height){
        int readFramebuffer = glGetInteger(GL_READ_FRAMEBUFFER_BINDING);
        int drawFramebuffer = glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING);
        try{
            if(texture==0||this.width!=width||this.height!=height){
                resize(width, height);
            }
            glBindFramebuffer(GL_READ_FRAMEBUFFER, drawFramebuffer);
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER, framebuffer);
            glBlitFramebuffer(0, 0, width, height, 0, 0, width, height, GL_DEPTH_BUFFER_BIT, GL_NEAREST);
        }finally{
            glBindFramebuffer(GL_READ_FRAMEBUFFER, readFramebuffer);
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER, drawFramebuffer);
        }
    }

    private void resize(int width, int height){
        if(texture==0){
            texture = glGenTextures();
            framebuffer = glGenFramebuffers();
            DizzyEngine.addShutdownHook(this);
        }
        glBindTexture(GL_TEXTURE_2D, texture);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_DEPTH24_STENCIL8, width, height, 0,
                GL_DEPTH_STENCIL, GL_UNSIGNED_INT_24_8, (ByteBuffer)null);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glBindFramebuffer(GL_FRAMEBUFFER, framebuffer);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_DEPTH_STENCIL_ATTACHMENT, GL_TEXTURE_2D, texture, 0);
        glDrawBuffer(GL_NONE);
        glReadBuffer(GL_NONE);
        if(glCheckFramebufferStatus(GL_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE){
            throw new IllegalStateException("Could not create the particle depth framebuffer");
        }
        this.width = width;
        this.height = height;
    }

    public void render(int width, int height, Runnable draw){
        int activeTexture = glGetInteger(GL_ACTIVE_TEXTURE);
        glActiveTexture(GL_TEXTURE1);
        int previousTexture = glGetInteger(GL_TEXTURE_BINDING_2D);
        boolean writeDepth = glGetBoolean(GL_DEPTH_WRITEMASK);
        try{
            capture(width, height);
            glBindTexture(GL_TEXTURE_2D, texture);
            glActiveTexture(GL_TEXTURE0);
            glDepthMask(false);
            draw.run();
        }finally{
            glDepthMask(writeDepth);
            glActiveTexture(GL_TEXTURE1);
            glBindTexture(GL_TEXTURE_2D, previousTexture);
            glActiveTexture(activeTexture);
        }
    }

    @Override
    public void close(){
        if(texture==0)return;
        glDeleteTextures(texture);
        glDeleteFramebuffers(framebuffer);
        texture = framebuffer = 0;
    }
}
