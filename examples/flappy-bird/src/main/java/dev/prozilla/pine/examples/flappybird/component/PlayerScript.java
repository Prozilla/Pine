package dev.prozilla.pine.examples.flappybird.component;

import dev.prozilla.pine.common.asset.pool.AssetPools;
import dev.prozilla.pine.common.math.MathUtils;
import dev.prozilla.pine.common.math.vector.Vector3f;
import dev.prozilla.pine.common.property.deserialized.FileDeserializer;
import dev.prozilla.pine.common.property.input.*;
import dev.prozilla.pine.common.property.observable.ObservableFloatProperty;
import dev.prozilla.pine.common.property.random.RandomFloatProperty;
import dev.prozilla.pine.core.component.audio.AudioEffectPlayer;
import dev.prozilla.pine.core.component.mesh.SpriteRenderer;
import dev.prozilla.pine.core.component.physics.collision.CircleCollider;
import dev.prozilla.pine.core.component.script.Script;
import dev.prozilla.pine.core.state.input.Input;
import dev.prozilla.pine.core.state.input.Key;
import dev.prozilla.pine.core.state.input.MouseButton;
import dev.prozilla.pine.core.state.input.gamepad.GamepadButton;
import dev.prozilla.pine.examples.flappybird.FlappyBird;
import dev.prozilla.pine.examples.flappybird.GameManager;
import dev.prozilla.pine.examples.flappybird.scene.GameScene;

public class PlayerScript extends Script {
	
	private AudioEffectPlayer audioEffectPlayer;
	private SpriteRenderer spriteRenderer;
	public CircleCollider collider;
	
	private GameScene gameScene;
	
	public int animationFrame;
	public float age;
	public float velocity;
	
	public ObservableFloatProperty jumpVelocity;
	public ObservableFloatProperty speed;
	public ObservableFloatProperty animationSpeed;
	public ObservableFloatProperty rotationFactor;
	public ObservableFloatProperty rotationSpeed;
	
	public final InputBindings jumpButton = new InputBindings(
		new KeyboardKeyProperty(Key.SPACE),
		new MouseButtonProperty(MouseButton.LEFT),
		new GamepadButtonProperty(GamepadButton.A)
	);
	public final InputBinding pauseButton = new InputBinding(Key.ESCAPE);
	
	// Constants
	public static final int SPRITE_WIDTH = 32;
	public static final int SPRITE_HEIGHT = 32;
	public static final float SCALE = 1.5f;
	public static final float WIDTH = SPRITE_WIDTH * SCALE;
	public static final float HEIGHT = SPRITE_HEIGHT * SCALE;
	/** Local center of the sprite, used as the pivot for rotation and scale. */
	public static final Vector3f ORIGIN = new Vector3f(SPRITE_WIDTH / 2f, SPRITE_HEIGHT / 2f, 0);
	/** Distance from the entity position to the top of the rendered sprite. */
	public static final float TOP_EXTENT = SPRITE_HEIGHT * (1 + SCALE) / 2f;
	public static final float POSITION_X = FlappyBird.WIDTH / -4f;
	public static final float COLLIDER_RADIUS = 14 * SCALE;
	/** Offset of the collider center relative to the entity position, above the sprite center. */
	public static final Vector3f COLLIDER_OFFSET = ORIGIN.clone().add(new Vector3f(0, 4, 0).scale(SCALE));
	
	@Override
	public void init() {
		// Store components
		collider = entity.addComponent(new CircleCollider(PlayerScript.COLLIDER_RADIUS, PlayerScript.COLLIDER_OFFSET));
		spriteRenderer = entity.getComponent(SpriteRenderer.class);
		
		audioEffectPlayer = new AudioEffectPlayer(AssetPools.audioSources.loadAll("audio/swosh-05.ogg"));
		audioEffectPlayer.setVolume(new RandomFloatProperty(0.15f, 0.35f));
		audioEffectPlayer.setPitch(new RandomFloatProperty(0.75f, 1.25f));
		entity.addComponent(audioEffectPlayer);
		
		// Store reference to scene
		gameScene = (GameScene)getScene();
		
		// Create deserializer and properties
		addData(gameScene.dataDirectory, "player.json", Data.class, this::readData);
		
		// Set player properties
		animationFrame = 0;
		age = 0;
		velocity = jumpVelocity.get();
		
		getTransform().setPosition(PlayerScript.POSITION_X, 0, 0);
		
		// Set sprite properties
		getTransform().scale.set(PlayerScript.SCALE);
		getTransform().rotation.z = 0;
	}
	
	private void readData(FileDeserializer<Data> deserializer) {
		deserializer.setAlwaysCreateData(true);
		
		jumpVelocity = deserializer.createFloatProperty((data) -> data.jumpVelocity);
		speed = deserializer.createFloatProperty((data) -> data.speed);
		animationSpeed = deserializer.createFloatProperty((data) -> data.animationSpeed);
		rotationFactor = deserializer.createFloatProperty((data) -> data.rotationFactor);
		rotationSpeed = deserializer.createFloatProperty((data) -> data.rotationSpeed);
	}
	
	@Override
	public void input(Input input, float deltaTime) {
		if (gameScene.gameOver) {
			return;
		}
		
		// Pause
		if (pauseButton.isDown(input)) {
			getApplication().togglePause();
		}
		if (getApplication().isPaused()) {
			return;
		}
		
		// Jump
		if (jumpButton.isDown(input)) {
			velocity = jumpVelocity.get();
			audioEffectPlayer.playRandom();
		}
	}
	
	@Override
	public void update(float deltaTime) {
		// Check if player hit floor or ceiling
		float groundOffsetY = collider.getOriginY() - getTransform().position.y;
		float groundY = GroundScript.TOP_Y - groundOffsetY + collider.radius;
		if (getTransform().position.y <= groundY || getTransform().position.y + PlayerScript.TOP_EXTENT >= FlappyBird.HEIGHT / 2f) {
			gameScene.endGame();
		}
		
		// Crop sprite to current frame
		spriteRenderer.getMesh().setRegion(animationFrame * PlayerScript.SPRITE_WIDTH, GameManager.instance.playerVariant * PlayerScript.SPRITE_WIDTH, PlayerScript.SPRITE_WIDTH, PlayerScript.SPRITE_HEIGHT);
		
		if (!gameScene.gameOver) {
			// Update age and calculate frame
			age += deltaTime;
			animationFrame = Math.round((age * animationSpeed.get())) % 3;
		}
		
		// Update velocity and move based on current velocity
		velocity -= deltaTime / 2f;
		getTransform().position.y += velocity * speed.get() * deltaTime;
		velocity -= deltaTime / 2f;

//		if (Application.isDevMode()) {
//			transform.position.y = scene.getCameraData().screenToWorldPosition(application.getInput().getCursor()).y;
//		}
		
		// Clamp position inside screen bounds
		getTransform().position.y = MathUtils.clamp(getTransform().position.y, groundY, FlappyBird.HEIGHT / 2f);
		
		if (getTransform().position.y > groundY) {
			// Apply rotation based on velocity, unless player is dead
			float targetRotation = gameScene.gameOver ? 180 : velocity * rotationFactor.get();
			getTransform().rotation.z = MathUtils.lerp(getTransform().rotation.z, targetRotation, deltaTime * rotationSpeed.get());
		}
	}
	
	public void resetVelocity() {
		if (velocity > 0) {
			velocity = 0;
		}
	}
	
	public static class Data {
		
		public float jumpVelocity = 0.65f;
		public float speed = 650f;
		public float animationSpeed = 10f;
		public float rotationFactor = 50f;
		public float rotationSpeed = 10f;
		
	}
	
}
