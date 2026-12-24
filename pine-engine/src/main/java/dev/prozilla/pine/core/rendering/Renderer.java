package dev.prozilla.pine.core.rendering;

import dev.prozilla.pine.common.Holdable;
import dev.prozilla.pine.common.asset.image.TextureAsset;
import dev.prozilla.pine.common.asset.text.Font;
import dev.prozilla.pine.common.lifecycle.Destructible;
import dev.prozilla.pine.common.lifecycle.Initializable;
import dev.prozilla.pine.common.logging.Logger;
import dev.prozilla.pine.common.math.matrix.Matrix4f;
import dev.prozilla.pine.common.math.vector.Vector2f;
import dev.prozilla.pine.common.system.Color;
import dev.prozilla.pine.common.util.checks.Checks;
import dev.prozilla.pine.core.Application;
import dev.prozilla.pine.core.component.camera.CameraData;
import dev.prozilla.pine.core.component.light.SunLight;
import dev.prozilla.pine.core.rendering.light.CascadeShadow;
import dev.prozilla.pine.core.rendering.light.ShadowBuffer;
import dev.prozilla.pine.core.rendering.material.Material;
import dev.prozilla.pine.core.rendering.material.UnlitMaterial;
import dev.prozilla.pine.core.rendering.shader.LitShaderProgram;
import dev.prozilla.pine.core.rendering.shader.ShaderProgram;
import dev.prozilla.pine.core.state.Tracker;
import dev.prozilla.pine.core.state.config.Config;
import dev.prozilla.pine.core.state.config.RenderConfig;
import dev.prozilla.pine.core.system.render.RenderPass;
import org.jetbrains.annotations.Contract;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.Objects;

import static org.lwjgl.glfw.GLFW.glfwGetCurrentContext;
import static org.lwjgl.glfw.GLFW.glfwGetFramebufferSize;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL33.GL_ONE_MINUS_SRC1_COLOR;

// TODO: Split drawing methods into separate helpers
/**
 * Handles the rendering process.
 */
public class Renderer implements Initializable, Destructible {
	
	private VertexArrayObject vertexArrayObject;
	private VertexBufferObject vertexBufferObject;
	private ShaderProgram program;
	private FrameBufferObject frameBufferObject;
	private Material<?> defaultMaterial;
	
	// State
	private FloatBuffer vertices;
	private final Vertex vertex;
	private int storedVertices;
	private boolean isRendering;
	private TextureAsset activeTexture;
	private Matrix4f projectionMatrix;
	private Matrix4f viewMatrix;
	private Matrix4f modelMatrix;
	private int renderPass;
	
	// Render stats
	private int renderedVertices;
	private int totalVertices;
	
	// Camera
	private int viewWidth;
	private int viewHeight;
	
	// Shadows
	private ShadowBuffer shadowBuffer;
	private final CascadeShadow[] cascadeShadows;
	private boolean shadowsActive;
	
	// Fonts
	private Font defaultFont;
	
	// Transformation
	private boolean isRenderRegionEnabled;
	
	// Config options
	private Color fallbackColor;
	private RenderMode renderMode;
	private boolean blendEnabled;
	private boolean depthTestEnabled;
	private boolean snapPixels;
	private boolean shadowsEnabled;
	private int shadowMapSize;
	private int shadowDistance;
	
	private final Application application;
	private final Tracker tracker;
	private final Logger logger;
	
	// Constants
	/** The amount of vertices that fit into a single batch. */
	public final static int BATCH_VERTEX_CAPACITY = 1024;
	/** The maximum amount of floats a single vertex of any material can use. */
	public final static int MAX_VERTEX_FLOATS = 16;
	
	public Renderer(Application application) {
		this.application = application;
		tracker = application.getTracker();
		logger = application.getLogger();
		vertex = new Vertex();
		projectionMatrix = new Matrix4f();
		viewMatrix = new Matrix4f();
		modelMatrix = new Matrix4f();
		renderPass = RenderPass.DEFAULT;
		
		cascadeShadows = new CascadeShadow[CascadeShadow.COUNT];
		for (int i = 0; i < cascadeShadows.length; i++) {
			cascadeShadows[i] = new CascadeShadow();
		}
	}
	
	@Override
	public void init() {
		setupBuffers();
		readRenderConfig();
		createFont();
		reset();
	}
	
	public void initGuest(int width, int height) {
		try {
			frameBufferObject = new FrameBufferObject(width, height);
			frameBufferObject.init();
		} catch (Exception e) {
			logger.error("Failed to create frame buffer", e);
		}
		
		setupBuffers();
		readRenderConfig();
		createFont();
		reset();
	}
	
	public void resizeGuest(int width, int height) {
		if (frameBufferObject != null) {
			frameBufferObject.resize(width, height);
			resize();
		}
	}
	
	private void readRenderConfig() {
		RenderConfig config = getConfig();
		config.enableBlend.read((enableBlend) -> {
			blendEnabled = enableBlend;
			applyBlendState();
		});
		config.enableDepthTest.read((enableDepthTest) -> {
			depthTestEnabled = enableDepthTest;
			applyDepthTestState();
		});
		config.snapPixels.read((snapPixels) -> {
			this.snapPixels = snapPixels;
		});
	}
	
	private void applyBlendState() {
		if (blendEnabled) {
			glEnable(GL_BLEND);
			glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
		} else {
			glDisable(GL_BLEND);
		}
	}
	
	private void applyDepthTestState() {
		if (depthTestEnabled) {
			glEnable(GL_DEPTH_TEST);
			glDepthFunc(GL_LEQUAL);
		} else {
			glDisable(GL_DEPTH_TEST);
		}
	}
	
	private void createFont() {
		defaultFont = Font.createDefault();
		defaultFont.hold();
	}
	
	private void reset() {
		resetTransform();
		
		// Reset statistics
		renderedVertices = 0;
		totalVertices = 0;
		
		// Read config options
		Config config = application.getConfig();
		
		// Listen to config option changes
		config.rendering.fallbackRenderColor.read((fallbackRenderColor) -> {
			fallbackColor = fallbackRenderColor;
		});
		config.rendering.renderMode.read((renderMode) -> {
			this.renderMode = renderMode;
			updateRenderMode();
		});
		
		config.rendering.enableShadows.read((enableShadows) -> {
			shadowsEnabled = enableShadows;
		});
		config.rendering.shadowMapSize.read((shadowMapSize) -> {
			this.shadowMapSize = shadowMapSize;
		});
		config.rendering.shadowDistance.read((shadowDistance) -> {
			this.shadowDistance = shadowDistance;
		});
	}
	
	private void updateRenderMode() {
		switch (renderMode) {
			case DEPTH -> initProgram(ShaderProgram.getDepth());
			case WIREFRAME -> initProgram(ShaderProgram.getWireframe());
			case NORMAL -> initProgram(ShaderProgram.getNormal());
			case UNLIT -> initProgram(ShaderProgram.getUnlit());
			case null, default -> initProgram(program);
		}
	}
	
	/**
	 * Clears the color and depth buffers.
	 */
	public void clear() {
		if (isRendering) {
			flush();
		}
		applyClearColor();
		glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
	}
	
	private void applyClearColor() {
		if (application.getCurrentScene() != null) {
			CameraData camera = application.getCurrentScene().getCameraData();
			if (camera != null && camera.skybox != null && camera.skybox.hasColor()) {
				Color color = camera.skybox.color;
				glClearColor(color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha());
				return;
			}
		}
		glClearColor(0f, 0f, 0f, 1f);
	}
	
	public void clearColorBuffer() {
		if (isRendering) {
			flush();
		}
		glClear(GL_COLOR_BUFFER_BIT);
	}
	
	public void clearDepthBuffer() {
		if (isRendering) {
			flush();
		}
		glClear(GL_DEPTH_BUFFER_BIT);
	}
	
	public void setRenderPass(int renderPass) {
		if (this.renderPass == renderPass) {
			return;
		}
		flush();
		ShaderProgram previousProgram = getProgram();
		this.renderPass = renderPass;
		ShaderProgram currentProgram = getProgram();
		if (!Objects.equals(previousProgram, currentProgram)) {
			initProgram(currentProgram);
		}
	}
	
	/**
	 * Begin rendering.
	 */
	public void begin() throws IllegalStateException {
		if (isRendering) {
			throw new IllegalStateException("Renderer is already drawing!");
		}
		
		if (frameBufferObject != null) {
			frameBufferObject.bind();
		} else {
			glViewport(0, 0, viewWidth, viewHeight);
		}
		
		applyBlendState();
		applyDepthTestState();
		glDisable(GL_SCISSOR_TEST);
		isRenderRegionEnabled = false;
		
		if (activeTexture != null) {
			activeTexture.unbind();
			activeTexture = null;
		}
		
		isRendering = true;
		storedVertices = 0;
		renderedVertices = 0;
		totalVertices = 0;
		renderPass = RenderPass.DEFAULT;
		resetMaterial();
		if (getProgram() != null) {
			initProgram(getProgram());
		}
	}
	
	/**
	 * End rendering.
	 */
	public void end() throws IllegalStateException {
		if (!isRendering) {
			throw new IllegalStateException("Renderer isn't drawing!");
		}
		isRendering = false;
		flush();
		
		if (frameBufferObject != null) {
			frameBufferObject.unbind();
		}
		
		tracker.setVertices(renderedVertices, totalVertices);
	}
	
	/**
	 * Flushes the data to the GPU to let it get rendered.
	 */
	public void flush() {
		flushVertices(storedVertices);
		storedVertices = 0;
	}
	
	public void flushVertices(int vertexCount) {
		if (vertexCount <= 0) {
			return;
		}
		
		vertices.flip();
		
		if (vertexArrayObject != null) {
			vertexArrayObject.bind();
		}
		vertexBufferObject.bind(VertexBufferObject.Target.ARRAY_BUFFER);
		if (vertexArrayObject == null) {
			getProgram().init();
		}
		getProgram().bind();
		
		// Bind the active texture
		if (activeTexture != null) {
			activeTexture.bind();
		}
		
		boolean useDualSourceBlend = blendEnabled && getProgram().usesDualSourceBlend();
		if (useDualSourceBlend) {
			glBlendFunc(GL_ONE, GL_ONE_MINUS_SRC1_COLOR);
		}
		
		// Upload and draw batch
		vertexBufferObject.uploadSubData(VertexBufferObject.Target.ARRAY_BUFFER, 0, vertices);
		glDrawArrays(GL_TRIANGLES, 0, vertexCount);
		
		if (useDualSourceBlend) {
			glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
		}
		
		// Clear vertex data for next batch
		vertices.clear();
		increaseRenderedVertices(vertexCount);
	}
	
	//region --- Transformation state ---
	
	public void resetTransform() {
		resetRegion();
	}
	
	/**
	 * Limits the rendering to the given region.
	 */
	public void setRegion(float x, float y, float width, float height) {
		setRegion(Math.round(x), Math.round(y), Math.round(width), Math.round(height));
	}
	
	/**
	 * Limits the rendering to the given region.
	 */
	public void setRegion(int x, int y, int width, int height) {
		flush();
		if (!isRenderRegionEnabled) {
			glEnable(GL_SCISSOR_TEST);
		}
		glScissor(x, y, width, height);
		isRenderRegionEnabled = true;
	}
	
	public void resetRegion() {
		if (!isRenderRegionEnabled) {
			return;
		}
		
		flush();
		glDisable(GL_SCISSOR_TEST);
		isRenderRegionEnabled = false;
	}
	
	//endregion Transformation state
	
	//region --- Drawing ---
	
	public void drawText(CharSequence text, float x, float y, float z) {
		drawText(defaultFont, text, x, y, z);
	}
	
	public void drawText(CharSequence text, float x, float y, float z, Color c) {
		drawText(defaultFont, text, x, y, z, c);
	}
	
	public void drawText(CharSequence text, float x, float y, float z, Color c, float fontSize) {
		drawText(defaultFont, text, x, y, z, c, fontSize);
	}
	
	/**
	 * Draw text at the specified position.
	 * @param text TextRenderer to draw
	 * @param x    X coordinate of the text position
	 * @param y    Y coordinate of the text position
	 */
	public void drawText(Font font, CharSequence text, float x, float y, float z) {
		drawText(font, text, x, y, z, fallbackColor);
	}
	
	/**
	 * Draw text at the specified position and color.
	 * @param text TextRenderer to draw
	 * @param x    X coordinate of the text position
	 * @param y    Y coordinate of the text position
	 * @param c    Color to use
	 */
	public void drawText(Font font, CharSequence text, float x, float y, float z, Color c) {
		drawText(font, text, x, y, z, c, Font.DEFAULT_SIZE);
	}
	
	public void drawText(Font font, CharSequence text, float x, float y, float z, Color c, float fontSize) {
		font.drawText(this, text, x, y, z, c, fontSize);
	}
	
	/**
	 * Draws a white rectangle at the given position.
	 * @param x X position
	 * @param y Y position
	 * @param width Width of the rectangle
	 * @param height Height of the rectangle
	 */
	public void drawRect(float x, float y, float z, float width, float height) {
		drawRect(x, y, z, width, height, fallbackColor);
	}
	
	/**
	 * Draws a colored rectangle at the given position.
	 * @param x X position
	 * @param y Y position
	 * @param width Width of the rectangle
	 * @param height Height of the rectangle
	 * @param c Color
	 */
	public void drawRect(float x, float y, float z, float width, float height, Color c) {
		float x2 = x + width;
		float y2 = y + height;
		
		drawQuad(null, x, y, z, x2, y2, z, 0, 0, 0, 0, c);
	}
	
	/**
	 * Draws a texture on specified coordinates.
	 * @param texture Used for getting width and height of the texture
	 * @param x       X position of the texture
	 * @param y       Y position of the texture
	 */
	public void drawTexture(TextureAsset texture, float x, float y, float z) {
		drawTexture(texture, x, y, z, fallbackColor);
	}
	
	/**
	 * Draws a texture on specified coordinates and with
	 * specified color.
	 * @param texture Used for getting width and height of the texture
	 * @param x       X position of the texture
	 * @param y       Y position of the texture
	 * @param c       The color to use
	 */
	public void drawTexture(TextureAsset texture, float x, float y, float z, Color c) {
		drawTexture(texture, x, y, z, texture.getWidth(), texture.getHeight(), c);
	}
	
	/**
	 * Draws a texture on specified coordinates, scaled to a given size.
	 */
	public void drawTexture(TextureAsset texture, float x, float y, float z, float width, float height, Color c) {
		float x2 = x + width;
		float y2 = y + height;
		
		drawQuad(texture, x, y, z, x2, y2, z, 0f, 0f, 1f, 1f, c);
	}
	
	/**
	 * Draws a texture region on specified coordinates, scaled to a given size.
	 * @param texture The texture
	 * @param x X position of the quad
	 * @param y Y position of the quad
	 * @param z Z position of the quad
	 * @param regionX X position of the texture region
	 * @param regionY Y position of the texture region
	 * @param regionWidth Width of the texture region
	 * @param regionHeight Height of the texture region
	 * @param width Width to draw the region at
	 * @param height Height to draw the region at
	 * @param c The color to use
	 */
	public void drawQuad(TextureAsset texture, float x, float y, float z,
	                     float regionX, float regionY, float regionWidth, float regionHeight,
	                     float width, float height, Color c) {
		float s1 = regionX / texture.getWidth();
		float t1 = regionY / texture.getHeight();
		float s2 = (regionX + regionWidth) / texture.getWidth();
		float t2 = (regionY + regionHeight) / texture.getHeight();
		
		drawQuad(texture, x, y, z, x + width, y + height, z, s1, t1, s2, t2, c);
	}
	
	/**
	 * Draws a texture region on specified coordinates.
	 * @param texture   Used for getting width and height of the texture
	 * @param x         X position of the texture
	 * @param y         Y position of the texture
	 * @param regX      X position of the texture region
	 * @param regY      Y position of the texture region
	 * @param regWidth  Width of the texture region
	 * @param regHeight Height of the texture region
	 */
	public void drawQuad(TextureAsset texture, float x, float y, float z, float regX, float regY, float regWidth, float regHeight) {
		drawQuad(texture, x, y, z, regX, regY, regWidth, regHeight, fallbackColor);
	}
	
	/**
	 * Draws a texture region on specified coordinates.
	 * @param texture   Used for getting width and height of the texture
	 * @param x         X position of the texture
	 * @param y         Y position of the texture
	 * @param regX      X position of the texture region
	 * @param regY      Y position of the texture region
	 * @param regWidth  Width of the texture region
	 * @param regHeight Height of the texture region
	 * @param c         The color to use
	 */
	public void drawQuad(TextureAsset texture, float x, float y, float z, float regX, float regY, float regWidth, float regHeight, Color c) {
		// Vertex positions
		float x2 = x + regWidth;
		float y2 = y + regHeight;
		
		if (outOfBounds(x, y, x, y2, x2, y2, x2, y)) {
			increaseTotalVertices(6);
			return;
		}
		
		// Texture coordinates
		float s1 = regX / texture.getWidth();
		float t1 = regY / texture.getHeight();
		float s2 = (regX + regWidth) / texture.getWidth();
		float t2 = (regY + regHeight) / texture.getHeight();
		
		drawQuad(texture, x, y, z, x2, y2, z, s1, t1, s2, t2, c);
	}
	
	/**
	 * Draws a texture region on specified coordinates.
	 * @param x1 Bottom left x position
	 * @param y1 Bottom left y position
	 * @param x2 Top right x position
	 * @param y2 Top right y position
	 * @param s1 Bottom left s coordinate
	 * @param t1 Bottom left t coordinate
	 * @param s2 Top right s coordinate
	 * @param t2 Top right t coordinate
	 */
	public void drawQuad(TextureAsset texture, float x1, float y1, float z1, float x2, float y2, float z2, float s1, float t1, float s2, float t2) {
		drawQuad(texture, x1, y1, z1, x2, y2, z2, s1, t1, s2, t2, fallbackColor);
	}
	
	/**
	 * Draws a texture region on specified coordinates.
	 * @param x1 Bottom left x position
	 * @param y1 Bottom left y position
	 * @param x2 Top right x position
	 * @param y2 Top right y position
	 * @param s1 Bottom left s coordinate
	 * @param t1 Bottom left t coordinate
	 * @param s2 Top right s coordinate
	 * @param t2 Top right t coordinate
	 * @param c  The color to use
	 */
	public void drawQuad(TextureAsset texture,
	                     float x1, float y1, float z1,
	                     float x2, float y2, float z2,
	                     float s1, float t1, float s2, float t2,
	                     Color c) {
		float z3 = (z1 + z2) / 2;
		drawQuad(texture, x1, y1, z1, x1, y2, z3, x2, y2, z2, x2, y1, z3, s1, t1, s2, t2, c);
	}
	
	/**
	 * Draws a texture region on specified coordinates.
	 */
	public void drawQuad(TextureAsset texture,
	                     float x1, float y1, float z1,
	                     float x2, float y2, float z2,
	                     float x3, float y3, float z3,
	                     float x4, float y4, float z4,
	                     float s1, float t1, float s2, float t2,
	                     Color c) {
		increaseTotalVertices(6);
		
		// Discard draw call if object is outside the viewport bounds
		if (outOfBounds(x1, y1, x2, y2, x3, y3, x4, y4)) {
			return;
		}
		
		if (renderPass == RenderPass.SHADOW) {
			texture = null;
		}
		
		// Check if previous batch should be finished first
		if (vertices.remaining() < getProgram().getStrideLength() * 6 || (texture != null && activeTexture != null && !texture.hasEqualLocation(activeTexture))) {
			flush();
		}
		
		vertex.setColor(c);
		vertex.setTexture(texture);
		
		if (vertex.color.getAlpha() <= 0) {
			return;
		}
		
		// Push the vertices to the buffer
		drawVertex(x1, y1, z1, s1, t1);
		drawVertex(x2, y2, z2, s1, t2);
		drawVertex(x3, y3, z3, s2, t2);
		
		drawVertex(x1, y1, z1, s1, t1);
		drawVertex(x3, y3, z3, s2, t2);
		drawVertex(x4, y4, z4, s2, t1);
		
		setTexture(texture);
	}
	
	/**
	 * Draws multiple textured triangles using vertex, triangle and UV arrays.
	 * @param vertices Array of vertex positions (x, y, z)
	 * @param uvArray Array of texture coordinates (u, v)
	 * @param triangles Array of triangles (every triangle is made up of 3 vertex indices)
	 * @throws IllegalArgumentException if any array has an invalid length
	 */
	public void drawTriangles(TextureAsset texture, float[] vertices, int[] triangles, float[] normals, float[] uvArray, Color c) {
		if (vertices.length % 3 != 0) {
			throw new IllegalArgumentException("Vertex array length must be a multiple of 3");
		}
		if (vertices.length * 2 != uvArray.length * 3) {
			throw new IllegalArgumentException("UV array length must correspond to vertex array length");
		}
		if (triangles.length % 3 != 0) {
			throw new IllegalArgumentException("Triangle array length must be a multiple of 3");
		}
		if (normals != null && normals.length % 3 != 0) {
			throw new IllegalArgumentException("Normals array length must be a multiple of 3");
		}
		if (normals != null && normals.length > 0 && normals.length != vertices.length && normals.length != triangles.length) {
			throw new IllegalArgumentException("Normals array length must match the vertices or triangles");
		}
		
		int triangleCount = triangles.length / 3;
		if (triangleCount == 0) {
			return;
		}
		
		for (int i = 0; i < triangleCount; i++) {
			int i1 = triangles[i * 3];
			int i2 = triangles[i * 3 + 1];
			int i3 = triangles[i * 3 + 2];
			
			float x1 = vertices[i1 * 3];
			float y1 = vertices[i1 * 3 + 1];
			float z1 = vertices[i1 * 3 + 2];
			float x2 = vertices[i2 * 3];
			float y2 = vertices[i2 * 3 + 1];
			float z2 = vertices[i2 * 3 + 2];
			float x3 = vertices[i3 * 3];
			float y3 = vertices[i3 * 3 + 1];
			float z3 = vertices[i3 * 3 + 2];
			
			float u1 = uvArray[i1 * 2];
			float v1 = uvArray[i1 * 2 + 1];
			float u2 = uvArray[i2 * 2];
			float v2 = uvArray[i2 * 2 + 1];
			float u3 = uvArray[i3 * 2];
			float v3 = uvArray[i3 * 2 + 1];
			
			float a1 = 0, b1 = 0, c1 = 0;
			float a2 = 0, b2 = 0, c2 = 0;
			float a3 = 0, b3 = 0, c3 = 0;
			if (normals != null && normals.length > 0) {
				if (normals.length == vertices.length) {
					a1 = normals[i1 * 3];
					b1 = normals[i1 * 3 + 1];
					c1 = normals[i1 * 3 + 2];
					a2 = normals[i2 * 3];
					b2 = normals[i2 * 3 + 1];
					c2 = normals[i2 * 3 + 2];
					a3 = normals[i3 * 3];
					b3 = normals[i3 * 3 + 1];
					c3 = normals[i3 * 3 + 2];
				} else {
					a1 = normals[i * 3];
					b1 = normals[i * 3 + 1];
					c1 = normals[i * 3 + 2];
					a2 = a1;
					b2 = b1;
					c2 = c1;
					a3 = a1;
					b3 = b1;
					c3 = c1;
				}
			}
			
			drawTriangle(texture, x1, y1, z1, x2, y2, z2, x3, y3, z3, a1, b1, c1, a2, b2, c2, a3, b3, c3, u1, v1, u2, v2, u3, v3, c);
		}
	}
	
	/**
	 * Draws a single textured triangle with the given vertex coordinates, texture coordinates,
	 * depth value, and color.
	 *
	 * <p>
	 * The triangle is defined by three points: (x1, y1), (x2, y2), and (x3, y3), with corresponding
	 * texture coordinates (u1, v1), (u2, v2), and (u3, v3).
	 * </p>
	 * @param x1 The x-coordinate of the first vertex
	 * @param y1 The y-coordinate of the first vertex
	 * @param z1 The z-coordinate of the first vertex
	 * @param x2 The x-coordinate of the second vertex
	 * @param y2 The y-coordinate of the second vertex
	 * @param z2 The z-coordinate of the second vertex
	 * @param x3 The x-coordinate of the third vertex
	 * @param y3 The y-coordinate of the third vertex
	 * @param z3 The z-coordinate of the third vertex
	 * @param u1 The u texture coordinate for the first vertex
	 * @param v1 The v texture coordinate for the first vertex
	 * @param u2 The u texture coordinate for the second vertex
	 * @param v2 The v texture coordinate for the second vertex
	 * @param u3 The u texture coordinate for the third vertex
	 * @param v3 The v texture coordinate for the third vertex
	 */
	public void drawTriangle(TextureAsset texture,
	                         float x1, float y1, float z1,
	                         float x2, float y2, float z2,
	                         float x3, float y3, float z3,
							 float a1, float b1, float c1,
							 float a2, float b2, float c2,
							 float a3, float b3, float c3,
	                         float u1, float v1, float u2, float v2, float u3, float v3,
	                         Color c) {
		increaseTotalVertices(3);
		
		// Discard draw call if object is outside the viewport bounds
		if (outOfBounds(x1, y1, x2, y2, x3, y3)) {
			return;
		}
		
		if (renderPass == RenderPass.SHADOW) {
			texture = null;
		}
		
		// Check if previous batch should be finished first
		if (vertices.remaining() < getProgram().getStrideLength() * 3 || (texture != null && activeTexture != null && !texture.hasEqualLocation(activeTexture))) {
			flush();
		}
		
		// Handle render mode
		vertex.setColor(c);
		vertex.setTexture(texture);
		
		if (vertex.color.getAlpha() <= 0) {
			return;
		}
		
		// Push the vertices to the buffer
		drawVertex(x1, y1, z1, a1, b1, c1, u1, v1);
		drawVertex(x2, y2, z2, a2, b2, c2, u2, v2);
		drawVertex(x3, y3, z3, a3, b3, c3, u3, v3);
		
		setTexture(texture);
	}
	
	public void drawVertex(float x, float y, float z, float u, float v) {
		drawVertex(x, y, z, 0, 0, 0, u, v);
	}
	
	public void drawVertex(float x, float y, float z, float a, float b, float c, float u, float v) {
		if (vertices.remaining() < getProgram().getStrideLength()) {
			throw new IllegalStateException("Maximum batch size exceeded");
		}
		requireRendering();
		vertex.position.set(x, y, z);
		vertex.normal.set(a, b, c);
		vertex.textureCoordinates.x = u;
		vertex.textureCoordinates.y = v;
		getProgram().writeVertex(vertices, vertex);
		storedVertices++;
	}
	
	public void increaseVertices(int amount) {
		increaseTotalVertices(amount);
		increaseRenderedVertices(amount);
	}
	
	public void increaseTotalVertices(int amount) {
		totalVertices += amount;
	}
	
	public void increaseRenderedVertices(int amount) {
		if (renderedVertices > totalVertices) {
			throw new IllegalStateException("Rendered vertex count exceeded total vertex count");
		}
		renderedVertices += amount;
	}
	
	public void setTexture(TextureAsset newTexture) {
		if (newTexture == null || !newTexture.isValid() || (activeTexture != null && activeTexture.hasEqualLocation(newTexture))) {
			return;
		}
		
		if (activeTexture != null) {
			activeTexture.unbind();
		}
		
		activeTexture = newTexture;
	}
	
	/**
	 * Renders the depth maps of the cascade shadows from the point of view of the sunlight.
	 * @param camera The camera that the cascades are fitted to
	 * @param sunLight The sunlight that casts the shadows
	 * @param drawCasters Draws everything that casts shadows
	 */
	public void renderShadows(CameraData camera, SunLight sunLight, Runnable drawCasters) {
		requireRendering();
		
		// Shadows need a depth buffer, a sun and a camera that has been sized
		boolean canRender = shadowsEnabled && camera != null && sunLight != null
			                    && camera.width > 0 && camera.height > 0 && getConfig().enableDepthTest.getValue();
		if (!canRender) {
			if (shadowsActive) {
				ShaderProgram.getLit().shadowsEnabledUniform.set(false);
				shadowsActive = false;
			}
			return;
		}
		
		// (Re)create shadow buffer when the size changed
		if (shadowBuffer != null && shadowBuffer.getSize() != shadowMapSize) {
			shadowBuffer.destroy();
			shadowBuffer = null;
		}
		if (shadowBuffer == null) {
			ShadowBuffer buffer = new ShadowBuffer(shadowMapSize);
			try {
				buffer.init();
				shadowBuffer = buffer;
			} catch (Exception e) {
				logger.error("Failed to create shadow buffer", e);
				buffer.destroy();
				shadowsEnabled = false;
				return;
			}
		}
		
		CascadeShadow.update(cascadeShadows, camera.getViewMatrix(), camera.getProjectionMatrix(),
			camera.nearClipPlane, camera.farClipPlane, shadowDistance, sunLight.getDirection());
		
		// Remember state of the main render
		Matrix4f cameraViewMatrix = viewMatrix;
		Matrix4f cameraProjectionMatrix = projectionMatrix;
		int previousRenderedVertices = renderedVertices;
		int previousTotalVertices = totalVertices;
		
		for (int i = 0; i < cascadeShadows.length; i++) {
			CascadeShadow cascade = cascadeShadows[i];
			
			flush();
			resetRegion();
			shadowBuffer.bind(i);
			setRenderPass(RenderPass.SHADOW);
			setViewMatrix(cascade.viewMatrix);
			setProjectionMatrix(cascade.projectionMatrix);
			// Pixel snapping would use the viewport of the camera
			ShaderProgram.getDepth().snapPixelsUniform.set(false);
			
			drawCasters.run();
			flush();
		}
		
		// Restore state of the main render
		shadowBuffer.unbind();
		if (frameBufferObject != null) {
			frameBufferObject.bind(); // Also restores the viewport
		} else {
			glViewport(0, 0, viewWidth, viewHeight);
		}
		setRenderPass(RenderPass.DEFAULT);
		setViewMatrix(cameraViewMatrix);
		setProjectionMatrix(cameraProjectionMatrix);
		ShaderProgram.getDepth().snapPixelsUniform.set(snapPixels);
		renderedVertices = previousRenderedVertices;
		totalVertices = previousTotalVertices;
		
		// Pass cascades and depth maps to the lit shader
		LitShaderProgram litProgram = ShaderProgram.getLit();
		litProgram.init();
		for (int i = 0; i < cascadeShadows.length; i++) {
			litProgram.setCascade(i, cascadeShadows[i].projViewMatrix, cascadeShadows[i].splitDistance);
		}
		litProgram.shadowsEnabledUniform.set(true);
		shadowBuffer.bindTextures();
		shadowsActive = true;
	}
	
	//endregion Drawing
	
	/**
	 * Checks if a quad is outside the screen bounds.
	 */
	public boolean outOfBounds(float x1, float y1, float x2, float y2, float x3, float y3, float x4, float y4) {
		return false;
//		return MathUtils.max(x1, x2, x3, x4) < 0
//			|| MathUtils.min(x1, x2, x3, x4) >= viewWidth
//			|| MathUtils.max(y1, y2, y3, y4) < 0
//	        || MathUtils.min(y1, y2, y3, y4) >= viewHeight;
	}
	
	public boolean outOfBounds(float x1, float y1, float x2, float y2, float x3, float y3) {
		return false;
//		return MathUtils.max(x1, x2, x3) < 0
//			|| MathUtils.min(x1, x2, x3) >= viewWidth
//			|| MathUtils.max(y1, y2, y3) < 0
//			|| MathUtils.min(y1, y2, y3) >= viewHeight;
	}
	
	/**
	 * Checks if a line is outside the screen bounds.
	 */
	public boolean outOfBounds(float x1, float y1, float x2, float y2) {
		return Math.max(x1, x2) < 0
			|| Math.min(x1, x2) >= viewWidth
			|| Math.max(y1, y2) < 0
			|| Math.min(y1, y2) >= viewHeight;
	}
	
	/**
	 * Checks if coordinates are outside the screen bounds.
	 * @param x X position
	 * @param y Y position
	 * @return True if the coordinate is outside of bounds
	 */
	public boolean outOfBounds(float x, float y) {
		return x < 0
			|| x >= viewWidth
			|| y < 0
			|| y >= viewHeight;
	}
	
	/**
	 * Disposes renderer and cleans up its used data.
	 */
	@Override
	public void destroy() {
		MemoryUtil.memFree(vertices);
		
		// Dispose of shader programs
		if (application.isHost()) {
			ShaderProgram.destroyAll();
		}
		Destructible.destroy(vertexArrayObject, vertexBufferObject, frameBufferObject, shadowBuffer);
		
		// Dispose of fonts
		defaultFont = Holdable.drop(defaultFont);
	}
	
	private void setupBuffers() {
		if (vertexArrayObject != null || vertexBufferObject != null) {
			throw new IllegalStateException("renderer has already been set up");
		}
		
		// Generate Vertex Array Object
		vertexArrayObject = new VertexArrayObject();
		vertexArrayObject.bind();
		
		// Generate Vertex Buffer Object
		vertexBufferObject = new VertexBufferObject();
		vertexBufferObject.bind(VertexBufferObject.Target.ARRAY_BUFFER);
		
		// Create FloatBuffer
		vertices = MemoryUtil.memAllocFloat(BATCH_VERTEX_CAPACITY * MAX_VERTEX_FLOATS);
		
		// Upload null data to allocate storage for the VBO
		long size = (long)vertices.capacity() * Float.BYTES;
		vertexBufferObject.uploadData(VertexBufferObject.Target.ARRAY_BUFFER, size, VertexBufferObject.Usage.DYNAMIC_DRAW);
		
		// Initialize variables */
		storedVertices = 0;
		isRendering = false;
		
		resize();
		
		// Reset matrices
		projectionMatrix.setIdentity();
		viewMatrix.setIdentity();
		modelMatrix.setIdentity();
		
		// Set default material
		defaultMaterial = new UnlitMaterial();
		setMaterial(defaultMaterial);
	}
	
	/**
	 * Updates the projection matrix according to the window's dimensions.
	 */
	public void resize() {
		int width, height;
		
		if (frameBufferObject == null) {
			// Get width and height of frame buffer
			long window = glfwGetCurrentContext();
			try (MemoryStack stack = MemoryStack.stackPush()) {
				IntBuffer widthBuffer = stack.mallocInt(1);
				IntBuffer heightBuffer = stack.mallocInt(1);
				glfwGetFramebufferSize(window, widthBuffer, heightBuffer);
				width = widthBuffer.get();
				height = heightBuffer.get();
			}
		} else {
			width = frameBufferObject.getWidth();
			height = frameBufferObject.getHeight();
		}
		
		if (width == viewWidth && height == viewHeight) {
			return;
		}
		
		glViewport(0, 0, width, height);
		viewWidth = width;
		viewHeight = height;
	}
	
	public void setProjectionMatrix(Matrix4f projectionMatrix) {
		if (getProgram().projectionUniform.hasValue(projectionMatrix)) {
			return;
		}
		flush();
		this.projectionMatrix = projectionMatrix;
		getProgram().projectionUniform.setValue(projectionMatrix);
	}
	
	public void setViewMatrix(Matrix4f viewMatrix) {
		if (getProgram().viewUniform.hasValue(viewMatrix)) {
			return;
		}
		flush();
		this.viewMatrix = viewMatrix;
		getProgram().viewUniform.setValue(viewMatrix);
	}
	
	public void resetModelMatrix() {
		setModelMatrix(new Matrix4f());
	}
	
	public void setModelMatrix(Matrix4f modelMatrix) {
		if (getProgram().modelUniform.hasValue(modelMatrix)) {
			return;
		}
		flush();
		this.modelMatrix = modelMatrix;
		getProgram().modelUniform.setValue(modelMatrix);
	}
	
	public float snapLocalX(float localX) {
		return isModelAligned2D() ? Math.round(modelMatrix.m03 + localX) - modelMatrix.m03 : localX;
	}
	
	public float snapLocalY(float localY) {
		return isModelAligned2D() ? Math.round(modelMatrix.m13 + localY) - modelMatrix.m13 : localY;
	}
	
	private boolean isModelAligned2D() {
		return modelMatrix.m00 == 1f && modelMatrix.m01 == 0f && modelMatrix.m10 == 0f && modelMatrix.m11 == 1f;
	}
	
	public void resetMaterial() {
		setMaterial(defaultMaterial);
	}
	
	public void setMaterial(Material<?> material) {
		ShaderProgram program = material.getShaderProgram();
		setProgram(program);
		if (Objects.equals(getProgram(), program)) {
			program.use();
			material.bind();
		}
	}
	
	public ShaderProgram getProgram() {
		if (renderPass == RenderPass.SHADOW) {
			return ShaderProgram.getDepth();
		} else if (renderPass == RenderPass.OVERLAY) {
			return program;
		}
		
		return switch (renderMode) {
			case DEPTH -> ShaderProgram.getDepth();
			case WIREFRAME -> ShaderProgram.getWireframe();
			case NORMAL -> ShaderProgram.getNormal();
			case UNLIT -> ShaderProgram.getUnlit();
			case null, default -> program;
		};
	}
	
	public void setProgram(ShaderProgram program) {
		Checks.isNotNull(program, "program");
		if (Objects.equals(this.program, program)) {
			return;
		}
		
		if (!Objects.equals(getProgram(), program)) {
			flush();
		}
		
		this.program = program;
		if (Objects.equals(getProgram(), program)) {
			initProgram(program);
		}
	}
	
	private void initProgram(ShaderProgram program) {
		program.init();
		program.setRenderer(this);
		program.projectionUniform.setValue(projectionMatrix);
		program.viewUniform.setValue(viewMatrix);
		program.modelUniform.setValue(modelMatrix);
		if (snapPixels) {
			program.snapPixelsUniform.set(true);
		}
		program.viewportSizeUniform.setValue(new Vector2f(viewWidth, viewHeight));
	}
	
	public int getRenderPass() {
		return renderPass;
	}
	
	public FloatBuffer getVertices() {
		return vertices;
	}
	
	public int getWidth() {
		return this.viewWidth;
	}
	
	public int getHeight() {
		return this.viewHeight;
	}
	
	private void requireRendering() throws IllegalStateException {
		if (!isRendering) {
			throw new IllegalStateException("rendering is not allowed in the current state");
		}
	}
	
	public boolean isRendering() {
		return isRendering;
	}
	
	public FrameBufferObject getFrameBufferObject() {
		return frameBufferObject;
	}
	
	public Application getApplication() {
		return application;
	}
	
	public Logger getLogger() {
		return logger;
	}
	
	public RenderConfig getConfig() {
		return application.getConfig().rendering;
	}
	
	public CameraData getCameraData() {
		return application.getCurrentScene().getCameraData();
	}
	
	public Color getFallbackColor() {
		return fallbackColor;
	}
	
	/**
	 * Creates a new {@link Vector2f} that represents the center of the viewport.
	 */
	@Contract("-> new")
	public Vector2f getViewportCenter() {
		return new Vector2f(viewWidth / 2f, viewHeight / 2f);
	}
	
	public Font getDefaultFont() {
		return defaultFont;
	}
	
}
