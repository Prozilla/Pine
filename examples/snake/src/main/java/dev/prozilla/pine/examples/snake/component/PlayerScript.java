package dev.prozilla.pine.examples.snake.component;

import dev.prozilla.pine.common.asset.image.TextureAsset;
import dev.prozilla.pine.common.math.vector.Direction;
import dev.prozilla.pine.common.math.vector.Vector2f;
import dev.prozilla.pine.common.math.vector.Vector2i;
import dev.prozilla.pine.core.component.mesh.SpriteRenderer;
import dev.prozilla.pine.core.component.script.Script;
import dev.prozilla.pine.core.component.sprite.TileRenderer;
import dev.prozilla.pine.core.entity.Entity;
import dev.prozilla.pine.core.state.input.Input;
import dev.prozilla.pine.core.state.input.Key;
import dev.prozilla.pine.core.state.input.gamepad.GamepadAxis;
import dev.prozilla.pine.core.state.input.gamepad.GamepadInput;
import dev.prozilla.pine.examples.snake.EntityTag;
import dev.prozilla.pine.examples.snake.GameScene;
import dev.prozilla.pine.examples.snake.entity.PlayerTailPrefab;

import java.util.ArrayList;
import java.util.List;

import static dev.prozilla.pine.examples.snake.GameScene.*;

public class PlayerScript extends Script {
	
	// Components
	private SpriteRenderer sprite;
	private TileRenderer headTile;
	
	// Scene
	private final GameScene scene;
	
	// Movement
	public Direction direction;
	private Direction nextDirection;
	public float timeUntilNextMove;
	private final List<PlayerTailScript> tails;
	
	// Constants
	public static final float TIME_BETWEEN_MOVES = 0.15f;
	public static final float JOYSTICK_THRESHOLD = 0.5f;
	public static final int INITIAL_TAIL_LENGTH = 2;
	
	public PlayerScript(GameScene scene) {
		this.scene = scene;
		
		direction = Direction.UP;
		nextDirection = direction;
		timeUntilNextMove = 0;
		tails = new ArrayList<>();
	}
	
	@Override
	public void init() {
		sprite = getComponent(SpriteRenderer.class);
		headTile = getComponent(TileRenderer.class);
	}
	
	@Override
	public void input(Input input, float deltaTime) {
		if (scene.gameOver) {
			return;
		}
		
		GamepadInput gamepad = input.getGamepad();
		
		// Change player direction based on input and previous direction
		Direction newDirection = null;
		if (input.getAnyKey(Key.UP_ARROW, Key.W) || gamepad.getAxis(GamepadAxis.LEFT_Y) < -PlayerScript.JOYSTICK_THRESHOLD) {
			newDirection = Direction.UP;
		} else if (input.getAnyKey(Key.LEFT_ARROW, Key.A) || gamepad.getAxis(GamepadAxis.LEFT_X) < -PlayerScript.JOYSTICK_THRESHOLD) {
			newDirection = Direction.LEFT;
		} else if (input.getAnyKey(Key.DOWN_ARROW, Key.S) || gamepad.getAxis(GamepadAxis.LEFT_Y) > PlayerScript.JOYSTICK_THRESHOLD) {
			newDirection = Direction.DOWN;
		} else if (input.getAnyKey(Key.RIGHT_ARROW, Key.D) || gamepad.getAxis(GamepadAxis.LEFT_X) > PlayerScript.JOYSTICK_THRESHOLD) {
			newDirection = Direction.RIGHT;
		}
		
		if (newDirection != null && newDirection.opposite() != direction) {
			nextDirection = newDirection;
		}
	}
	
	@Override
	public void update(float deltaTime) {
		if (scene.gameOver) {
			return;
		}
		
		// Check if it's time to move
		timeUntilNextMove -= deltaTime;
		if (timeUntilNextMove <= 0) {
			if (move()) {
				// Reset timer
				timeUntilNextMove += PlayerScript.TIME_BETWEEN_MOVES;
			} else {
				return;
			}
		}
		
		// Interpolate movement between tiles
		float delta = (0.5f - timeUntilNextMove / PlayerScript.TIME_BETWEEN_MOVES) * GameScene.CELL_SIZE;
		Vector2f offset = direction.toFloatVector().scale(delta);
		sprite.getMesh().setOffset(offset);
		sprite.preserveTexture();
	}
	
	private boolean move() {
		direction = nextDirection;
		Vector2i currentCoordinate = headTile.getCoordinate();
		Vector2i nextCoordinate = direction.toIntVector().add(currentCoordinate);
		
		// Check if player hit bounds
		if (nextCoordinate.x < MIN_GRID_X || nextCoordinate.x >= MAX_GRID_X
			    || nextCoordinate.y < MIN_GRID_Y || nextCoordinate.y >= MAX_GRID_Y) {
			scene.endGame();
			return false;
		}
		
		boolean shouldGrow = tails.size() < PlayerScript.INITIAL_TAIL_LENGTH;
		
		// Check for collisions
		TileRenderer nextTile = headTile.getGroup().getTile(nextCoordinate);
		if (nextTile != null) {
			Entity entity = nextTile.getEntity();
			if (entity.hasTag(EntityTag.APPLE_TAG)) {
				// Eat apple
				entity.getComponent(AppleData.class).eat();
				shouldGrow = true;
			} else if (entity.hasTag(EntityTag.PLAYER)) {
				// Die
				scene.endGame();
				return false;
			}
		}
		
		// Move player
		headTile.moveTo(nextCoordinate);
		
		// Copy coordinate of last tail tile before it is modified, in case we need it to spawn a new tail tile
		Vector2i newTailCoordinate = currentCoordinate;
		if (shouldGrow && !tails.isEmpty()) {
			TileRenderer lastTailTile = tails.getLast().tile;
			newTailCoordinate = lastTailTile.getCoordinate().clone();
		}
		
		// Move each tail segment
		Vector2i lastCoordinate = currentCoordinate;
		for (PlayerTailScript tailData : tails) {
			TileRenderer tailTile = tailData.tile;
			Vector2i newCoordinate = lastCoordinate.clone();
			lastCoordinate = tailTile.getCoordinate();
			
			// Moves the tile from lastCoordinate to newCoordinate
			tailTile.moveTo(newCoordinate);
			tailData.isDirty = true;
		}
		
		// Grow tail
		if (shouldGrow) {
			PlayerTailPrefab playerTailPrefab = new PlayerTailPrefab(newTailCoordinate.clone(), this);
			playerTailPrefab.setRegion(0, 0, headTile.size, headTile.size);
			
			// Add tail segment and increase score
			TileRenderer newTailTile = headTile.getGroup().addTile(playerTailPrefab);
			if (newTailTile != null) {
				tails.add(newTailTile.getComponent(PlayerTailScript.class));
				
				// Link tail segments
				PlayerTailScript tailData = newTailTile.getComponent(PlayerTailScript.class);
				if (tails.size() == 1) {
					tailData.previousTile = headTile;
				} else {
					TileRenderer previousTile = tails.get(tails.size() - 2).tile;
					tailData.previousTile = previousTile;
					previousTile.getComponent(PlayerTailScript.class).nextTile = newTailTile;
				}
			}
		}
		
		// Change sprite based on current direction
		int spriteRegionIndex = switch (direction) {
			case UP -> 0;
			case DOWN -> 2;
			case LEFT -> 1;
			case RIGHT -> 3;
		};
		int spriteRegionY = GameScene.CELL_SIZE * (3 - spriteRegionIndex);
		TextureAsset texture = sprite.getTexture();
		float textureWidth = texture.getWidth();
		float textureHeight = texture.getHeight();
		
		sprite.getMesh().setRegion(0, spriteRegionY, GameScene.CELL_SIZE, GameScene.CELL_SIZE);
		sprite.getMesh().getUVModifier().setRegion(0.5f / textureWidth, (spriteRegionY + 0.5f) / textureHeight, 1f - 0.5f / textureWidth, (spriteRegionY + GameScene.CELL_SIZE - 0.5f) / textureHeight);
		
		return true;
	}
	
}
