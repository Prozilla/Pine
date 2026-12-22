package dev.prozilla.pine.examples.flappybird.scene;

import dev.prozilla.pine.common.asset.pool.AssetPools;
import dev.prozilla.pine.common.asset.view.View;
import dev.prozilla.pine.core.entity.Entity;
import dev.prozilla.pine.core.entity.prefab.ui.NodeRootPrefab;
import dev.prozilla.pine.examples.flappybird.controller.MenuController;
import dev.prozilla.pine.examples.flappybird.controller.SettingsController;

public class MenuScene extends SceneBase {
	
	private Entity settingsMenu;
	
	@Override
	protected void load() {
		super.load();
		getInput().showCursor();
		
		Entity nodeRoot = addEntity(new NodeRootPrefab());
		
		View menuView = AssetPools.views.load("view/menu.html");
		menuView.controller = new MenuController(() -> settingsMenu.toggleActive());
		menuView.instantiate(nodeRoot);
		
		View settingsView = AssetPools.views.load("view/settings.html");
		settingsView.controller = new SettingsController();
		settingsMenu = settingsView.instantiate(nodeRoot);
		settingsMenu.setActive(false);
	}
	
}
