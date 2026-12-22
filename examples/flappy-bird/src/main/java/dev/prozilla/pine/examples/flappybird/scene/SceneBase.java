package dev.prozilla.pine.examples.flappybird.scene;

import dev.prozilla.pine.common.asset.pool.AssetPools;
import dev.prozilla.pine.common.asset.text.Font;
import dev.prozilla.pine.common.system.Color;
import dev.prozilla.pine.core.scene.Scene;
import dev.prozilla.pine.examples.flappybird.FlappyBird;
import dev.prozilla.pine.examples.flappybird.GameManager;
import dev.prozilla.pine.examples.flappybird.component.BackgroundScript;
import dev.prozilla.pine.examples.flappybird.entity.BackgroundPrefab;

public abstract class SceneBase extends Scene {
	
	// Common resources
	public Font font;
	
	@Override
	protected void load() {
		super.load();
		cameraData.orthographic = true;
		cameraData.setSkybox(Color.hex(GameManager.instance.backgroundVariant == 1 ? "#008894" : "#4DC1CB"));
		cameraData.getTransform().setPosition(0, 0, 10);
		
		font = AssetPools.fonts.load("flappybird/flappy-bird.ttf");
		AssetPools.styleSheets.load("style/global.css").addFontFamily("flappy-bird", font);
		
		// Create prefabs
		BackgroundPrefab backgroundPrefab = new BackgroundPrefab();
		
		// Fill screen with background sprites
		int backgroundCount = Math.round((float)FlappyBird.WIDTH / BackgroundScript.WIDTH + 0.5f) + 1;
		for (int i = 0; i < backgroundCount; i++) {
			addEntity(backgroundPrefab.instantiate(this, i));
		}
	}
}
