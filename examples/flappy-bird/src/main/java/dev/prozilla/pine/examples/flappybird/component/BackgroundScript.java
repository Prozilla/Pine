package dev.prozilla.pine.examples.flappybird.component;

import dev.prozilla.pine.core.component.mesh.SpriteRenderer;
import dev.prozilla.pine.core.component.script.Script;
import dev.prozilla.pine.examples.flappybird.FlappyBird;
import dev.prozilla.pine.examples.flappybird.GameManager;
import dev.prozilla.pine.examples.flappybird.scene.GameScene;

public class BackgroundScript extends Script {
	
	public final int index;
	
	// Scene
	private GameScene gameScene;
	
	// Constants
	public static final int WIDTH = 288;
	public static final int HEIGHT = 512;
	public static final float SPEED = 100f;
	
	public BackgroundScript(int index) {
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
		spriteRenderer.getMesh().setRegion(WIDTH * GameManager.instance.backgroundVariant, 0, WIDTH, HEIGHT);
		
		// Set initial position
		getTransform().setPosition(FlappyBird.WIDTH / -2f + WIDTH * index, FlappyBird.HEIGHT / -2f, 0);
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
