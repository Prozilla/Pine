package dev.prozilla.pine.examples.flappybird.component;

import dev.prozilla.pine.core.component.mesh.SpriteRenderer;
import dev.prozilla.pine.core.component.script.Script;
import dev.prozilla.pine.examples.flappybird.FlappyBird;
import dev.prozilla.pine.examples.flappybird.scene.GameScene;

public class GroundScript extends Script {
	
	public final int index;
	
	// Scene
	private GameScene gameScene;
	
	// Constants
	public static final int WIDTH = 336;
	public static final int HEIGHT = 112;
	public static final float SPEED = 200f;
	public static final float ELEVATION = -25f;
	public static final float TOP_Y = FlappyBird.HEIGHT / -2f + HEIGHT + ELEVATION;
	
	public GroundScript(int index) {
		this.index = index;
	}
	
	@Override
	public void init() {
		// Store reference to scene
		if (getScene() instanceof GameScene gameScene) {
			this.gameScene = gameScene;
		}
		
		// Set sprite properties
		SpriteRenderer spriteRenderer = getComponent(SpriteRenderer.class);
		spriteRenderer.getMesh().setRegion(0, 0, WIDTH, HEIGHT);
		
		// Set initial position
		getTransform().setPosition(FlappyBird.WIDTH / -2f + WIDTH * index, FlappyBird.HEIGHT / -2f + ELEVATION, 0);
	}
	
	@Override
	public void update(float deltaTime) {
		if (gameScene == null || gameScene.gameOver) {
			return;
		}
		
		// Scroll position to the left
		getTransform().position.x -= deltaTime * SPEED;
		
		// Reset position when edge is reached
		if (getTransform().position.x + WIDTH < FlappyBird.WIDTH / -2f) {
			getTransform().position.x += FlappyBird.WIDTH + WIDTH;
		}
	}
	
}
