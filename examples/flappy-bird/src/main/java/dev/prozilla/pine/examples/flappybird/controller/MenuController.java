package dev.prozilla.pine.examples.flappybird.controller;

import dev.prozilla.pine.common.asset.view.Controller;
import dev.prozilla.pine.common.property.adaptive.AdaptiveStringProperty;
import dev.prozilla.pine.common.util.function.Callback;
import dev.prozilla.pine.core.component.ui.DynamicText;
import dev.prozilla.pine.core.component.ui.Node;
import dev.prozilla.pine.core.storage.LocalStorage;
import dev.prozilla.pine.examples.flappybird.FlappyBird;

public class MenuController implements Controller {
	
	private final Callback onOptionsClick;
	
	public MenuController(Callback onOptionsClick) {
		this.onOptionsClick = onOptionsClick;
	}
	
	@Override
	public void load(Node view) {
		// Register button events
		view.getNodeById("play")
			.onClick((event) -> view.getApplication().loadScene(FlappyBird.gameScene));
		view.getNodeById("options")
			.onClick((event) -> onOptionsClick.run());
		view.getNodeById("exit")
			.onClick((event) -> view.getApplication().stop());
		
		// Display high score
		Node highScore = view.getNodeById("highscore");
		LocalStorage localStorage = view.getLocalStorage();
		highScore.getEntity().addComponent(new DynamicText(AdaptiveStringProperty.adapt(
			localStorage.stringProperty("highscore").replaceNull("0").prepend("Highscore: ")
		)));
	}
	
}
