package dev.prozilla.pine.examples.flappybird.component;

import dev.prozilla.pine.common.asset.pool.AssetPools;
import dev.prozilla.pine.common.property.random.LocalRandomFloatProperty;
import dev.prozilla.pine.common.property.random.LocalRandomIntProperty;
import dev.prozilla.pine.common.property.random.RandomFloatProperty;
import dev.prozilla.pine.common.property.random.RandomIntProperty;
import dev.prozilla.pine.core.component.audio.AudioEffectPlayer;
import dev.prozilla.pine.core.component.script.Script;
import dev.prozilla.pine.core.entity.Entity;
import dev.prozilla.pine.examples.flappybird.FlappyBird;
import dev.prozilla.pine.examples.flappybird.scene.GameScene;

public class PipesScript extends Script {
	
	// Components
	private AudioEffectPlayer audioEffectPlayer;
	
	// Scene
	private GameScene gameScene;
	
	// State
	public boolean passed;
	
	// Children
	public final Entity bottomPipe;
	public final Entity topPipe;
	public final PipeScript bottomPipeScript;
	public final PipeScript topPipeScript;
	
	// Constants
	public static final float SPEED = 200f;
	public static final int MIN_GAP = 75;
	public static final int MAX_GAP = 150;
	
	// Random properties
	public static final RandomFloatProperty heightProperty = new LocalRandomFloatProperty(FlappyBird.HEIGHT / -4f + GroundScript.HEIGHT - GroundScript.ELEVATION + PipeScript.RIM_HEIGHT, FlappyBird.HEIGHT / 4f);
	public static final RandomIntProperty gapProperty = new LocalRandomIntProperty(MIN_GAP, MAX_GAP);
	
	public PipesScript(Entity bottomPipe, Entity topPipe) {
		this.bottomPipe = bottomPipe;
		bottomPipeScript = bottomPipe.getComponent(PipeScript.class);
		this.topPipe = topPipe;
		topPipeScript = topPipe.getComponent(PipeScript.class);
	}
	
	@Override
	public void init() {
		// Add sound effect
		audioEffectPlayer = new AudioEffectPlayer(AssetPools.audioSources.loadAll("audio/pipe-impact.ogg"));
		audioEffectPlayer.setVolume(new RandomFloatProperty(0.5f, 0.75f));
		audioEffectPlayer.setPitch(new RandomFloatProperty(0.75f, 1.25f));
		entity.addComponent(audioEffectPlayer);
		
		// Store reference to scene
		gameScene = (GameScene)getScene();
		
		// Randomize height and gap
		int height = Math.round(heightProperty.get());
		int gap = gapProperty.get();
		
		// Position pipes
		topPipe.transform.position.y = height + gap / 2f;
		bottomPipe.transform.position.y = height - gap / 2f - PipeScript.SPRITE_HEIGHT * 1.5f;
		
		passed = false;
	}
	
	@Override
	public void update(float deltaTime) {
		if (gameScene.gameOver) {
			return;
		}
		
		// Scroll position of pipes to the left
		float scrollX = deltaTime * SPEED;
		float newX = bottomPipe.transform.position.x - scrollX;
		bottomPipe.transform.position.x = newX;
		topPipe.transform.position.x = newX;
		
		// Check if player hit one of the pipes
		if (gameScene.playerScript.collider.collidesWith(topPipeScript.collider)
			|| gameScene.playerScript.collider.collidesWith(bottomPipeScript.collider)) {
			audioEffectPlayer.playRandom();
			gameScene.endGame();
		} else {
			// Check if player has passed through pipes
			if (newX < gameScene.player.transform.position.x && !passed) {
				gameScene.playerScore++;
				passed = true;
			}
		}
	}
	
}
