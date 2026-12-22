package dev.prozilla.pine.examples.flappybird.controller;

import dev.prozilla.pine.common.asset.view.Controller;
import dev.prozilla.pine.common.property.adaptive.AdaptiveStringProperty;
import dev.prozilla.pine.core.component.ui.DynamicText;
import dev.prozilla.pine.core.component.ui.Node;
import dev.prozilla.pine.examples.flappybird.scene.GameScene;

public class ScoreController implements Controller {
	
	// Scene
	private final GameScene gameScene;
	
	public ScoreController(GameScene gameScene) {
		this.gameScene = gameScene;
	}
	
	@Override
	public void load(Node view) {
		view.getEntity().addComponent(new DynamicText(AdaptiveStringProperty.adapt(() -> String.valueOf(gameScene.playerScore))));
	}
	
}
