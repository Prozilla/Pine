package dev.prozilla.pine.examples.flappybird.controller;

import dev.prozilla.pine.common.asset.view.Controller;
import dev.prozilla.pine.core.component.ui.Node;
import dev.prozilla.pine.core.component.ui.NodeEvent;
import dev.prozilla.pine.core.component.ui.TextInputNode;
import dev.prozilla.pine.examples.flappybird.GameManager;

public class SettingsController implements Controller {
	
	@Override
	public void load(Node view) {
		// Configure seed input
		Node seedNode = view.getNodeById("seed");
		TextInputNode seedInput = seedNode.getComponent(TextInputNode.class);
		seedInput.setText(String.valueOf(GameManager.instance.seed));
		seedNode.addListener(NodeEvent.Type.INPUT, (event) -> {
			String text = seedInput.getText();
			if (!text.isEmpty()) {
				view.getLocalStorage().setItem("seed", text);
				GameManager.instance.seed = Integer.parseInt(text);
			}
		});
		
		// Register back button
		view.getNodeById("back").onClick((event) -> view.getEntity().setActive(false));
	}
	
}
