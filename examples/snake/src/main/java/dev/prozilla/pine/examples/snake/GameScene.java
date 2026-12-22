package dev.prozilla.pine.examples.snake;

import dev.prozilla.pine.common.asset.pool.AssetPools;
import dev.prozilla.pine.common.asset.text.Font;
import dev.prozilla.pine.common.asset.view.View;
import dev.prozilla.pine.common.math.vector.Vector2i;
import dev.prozilla.pine.core.component.particle.ParticleBurstEmitter;
import dev.prozilla.pine.core.component.sprite.GridGroup;
import dev.prozilla.pine.core.entity.Entity;
import dev.prozilla.pine.core.entity.prefab.sprite.GridPrefab;
import dev.prozilla.pine.core.entity.prefab.ui.NodeRootPrefab;
import dev.prozilla.pine.core.scene.Scene;
import dev.prozilla.pine.core.state.input.Key;
import dev.prozilla.pine.examples.snake.entity.AppleParticleEmitterPrefab;
import dev.prozilla.pine.examples.snake.entity.ApplePrefab;
import dev.prozilla.pine.examples.snake.entity.BackgroundPrefab;
import dev.prozilla.pine.examples.snake.entity.PlayerHeadPrefab;

import java.util.Random;

public class GameScene extends Scene {
	
	// Game state
	public boolean gameOver;
	
	// Entities & components
	private GridGroup foregroundGrid;
	private Entity gameOverText;
	
	// Prefabs
	private ApplePrefab applePrefab;
	
	// Resources
	public Font font;
	
	private static final Random random = new Random();
	
	// Constants
	public static final int CELL_SIZE = 40;
	public static final int SCALE = 2;
	
	public static final int GRID_WIDTH = 10;
	public static final int GRID_HEIGHT = 10;
	
	public static final int WORLD_WIDTH = CELL_SIZE * GRID_WIDTH * SCALE;
	public static final int WORLD_HEIGHT = CELL_SIZE * GRID_HEIGHT * SCALE;
	public static final int MIN_GRID_X = GRID_WIDTH / -2;
	public static final int MIN_GRID_Y = GRID_HEIGHT / -2;
	public static final int MAX_GRID_X = GRID_WIDTH / 2;
	public static final int MAX_GRID_Y = GRID_HEIGHT / 2;
	
	public static final int APPLE_COUNT = 5;
	
	@Override
	protected void load() {
		super.load();
		
		cameraData.orthographic = true;
		
		font = AssetPools.fonts.load("snake/monomaniac.ttf");
		AssetPools.styleSheets.load("style/game-over.css").addFontFamily("monomaniac", font);
		
		// Create prefabs
		PlayerHeadPrefab playerHeadPrefab = new PlayerHeadPrefab(this);
		BackgroundPrefab backgroundPrefab = new BackgroundPrefab();
		applePrefab = new ApplePrefab(this);
		
		// Create grid prefabs
		GridPrefab backgroundGridPrefab = new GridPrefab(CELL_SIZE);
		backgroundGridPrefab.setName("BackgroundGrid");
		GridPrefab foregroundGridPrefab = new GridPrefab(CELL_SIZE);
		foregroundGridPrefab.setName("ForegroundGrid");
		
		// Add background grid filled with tiles
		GridGroup backgroundGrid = addEntity(backgroundGridPrefab).getComponent(GridGroup.class);
		for (int x = MIN_GRID_X; x < MAX_GRID_X; x++) {
			for (int y = MIN_GRID_Y; y < MAX_GRID_Y; y++) {
				backgroundGrid.addTile(backgroundPrefab, x, y);
			}
		}
		
		// Add foreground grid with player
		foregroundGrid = addEntity(foregroundGridPrefab).getComponent(GridGroup.class);
		foregroundGrid.addTile(playerHeadPrefab, new Vector2i(0, MIN_GRID_Y));

		// Add particle emitter
		ParticleBurstEmitter appleParticleEmitter = addEntity(new AppleParticleEmitterPrefab()).getComponent(ParticleBurstEmitter.class);
		applePrefab.setParticleEmitter(appleParticleEmitter);
		
		// Add user interface
		Entity nodeRoot = addEntity(new NodeRootPrefab());
		View gameOverView = AssetPools.views.load("view/game-over.html");
		gameOverText = gameOverView.instantiate(nodeRoot);
		gameOverText.setActive(false);
		
		// Reset state
		for (int i = 0; i < APPLE_COUNT; i++) {
			spawnApple();
		}
		gameOver = false;
	}
	
	@Override
	public void input(float deltaTime) throws IllegalStateException {
		super.input(deltaTime);
		
		if (gameOver) {
			if (application.getInput().getKeyDown(Key.R)) {
				application.reloadScene();
			}
		}
	}
	
	@Override
	public void update(float deltaTime) throws IllegalStateException {
		gameOverText.setActive(gameOver);
		super.update(deltaTime);
	}
	
	public void spawnApple() {
		Vector2i appleCoordinate = new Vector2i();
		
		// Search for valid spawn coordinate
		do {
			appleCoordinate.x = random.nextInt(MIN_GRID_X, MAX_GRID_X);
			appleCoordinate.y = random.nextInt(MIN_GRID_Y, MAX_GRID_Y);
		} while (foregroundGrid.coordinateToTile.containsKey(appleCoordinate));
		
		// Spawn apple
		foregroundGrid.addTile(applePrefab.instantiate(this, appleCoordinate));
	}
	
	public void endGame() {
		gameOver = true;
		logger.log("Player died");
	}
	
}
