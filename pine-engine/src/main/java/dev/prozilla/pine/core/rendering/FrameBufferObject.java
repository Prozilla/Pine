package dev.prozilla.pine.core.rendering;

import dev.prozilla.pine.common.asset.image.Texture;
import dev.prozilla.pine.common.lifecycle.Destructible;
import dev.prozilla.pine.common.lifecycle.Initializable;

import static org.lwjgl.opengl.GL11.GL_TEXTURE_2D;
import static org.lwjgl.opengl.GL11.glViewport;
import static org.lwjgl.opengl.GL30.*;

/**
 * Represents an OpenGL frame buffer.
 */
public class FrameBufferObject implements Initializable, Destructible {
	
	private final int id;
	private int depthRenderbufferId;
	private Texture texture;
	private int width;
	private int height;
	
	public FrameBufferObject(int width, int height) {
		this.width = width;
		this.height = height;
		
		// Generate frame buffer
		id = glGenFramebuffers();
	}
	
	/**
	 * Initializes this frame buffer object.
	 */
	@Override
	public void init() {
		bind();
		attachBuffers();
		checkStatus();
		unbind();
	}
	
	public void resize(int width, int height) {
		if (width <= 0 || height <= 0 || (this.width == width && this.height == height)) {
			return;
		}
		
		this.width = width;
		this.height = height;
		
		destroyAttachments();
		bind();
		attachBuffers();
		checkStatus();
		unbind();
	}
	
	private void attachBuffers() {
		// Create texture to use as color attachment
		texture = new Texture(width, height);
		texture.setFilter(Texture.Filter.LINEAR);
		glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, texture.getId(), 0);
		
		// Create renderbuffer for depth and stencil attachment
		depthRenderbufferId = glGenRenderbuffers();
		glBindRenderbuffer(GL_RENDERBUFFER, depthRenderbufferId);
		glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH24_STENCIL8, width, height);
		glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_STENCIL_ATTACHMENT, GL_RENDERBUFFER, depthRenderbufferId);
		glBindRenderbuffer(GL_RENDERBUFFER, 0);
	}
	
	private void destroyAttachments() {
		if (texture != null) {
			texture.destroy();
			texture = null;
		}
		if (depthRenderbufferId != 0) {
			glDeleteRenderbuffers(depthRenderbufferId);
			depthRenderbufferId = 0;
		}
	}
	
	public void bind() {
		glBindFramebuffer(GL_FRAMEBUFFER, id);
		glViewport(0, 0, width, height);
	}
	
	public void unbind() {
		glBindFramebuffer(GL_FRAMEBUFFER, 0);
	}
	
	private void checkStatus() throws RuntimeException {
		if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE) {
			throw new RuntimeException("Frame buffer is not complete");
		}
	}
	
	/**
	 * Deletes this frame buffer and its texture.
	 */
	@Override
	public void destroy() {
		destroyAttachments();
		glDeleteFramebuffers(id);
	}
	
	public Texture getTexture() {
		return texture;
	}
	
	public int getId() {
		return id;
	}
	
	public int getWidth() {
		return width;
	}
	
	public int getHeight() {
		return height;
	}
	
}
