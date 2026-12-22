package dev.prozilla.pine.examples.flappybird;

import dev.prozilla.pine.common.asset.pool.AssetPools;
import dev.prozilla.pine.core.Application;
import dev.prozilla.pine.core.ApplicationManager;

public class GameManager extends ApplicationManager {
	
	public static GameManager instance;
	
	// Global settings
	public int seed;
	public int playerVariant;
	public int pipeVariant;
	public int backgroundVariant;
	
	public GameManager(Application application) {
		super(application);
		instance = this;
	}
	
	@Override
	public void onInit(long window) {
		super.onInit(window);
		
		AssetPools.textures.createTextureArray(96, 96);
		
		// Initialize settings
		seed = application.getLocalStorage().getInt("seed", 1);
		playerVariant = 0;
		pipeVariant = 0;
		backgroundVariant = 0;
	}
	
}
