package dev.prozilla.pine.editor;

import dev.prozilla.pine.common.asset.pool.AssetPools;
import dev.prozilla.pine.common.asset.view.View;
import dev.prozilla.pine.core.Application;
import dev.prozilla.pine.core.entity.Entity;
import dev.prozilla.pine.core.scene.Scene;
import dev.prozilla.pine.editor.controller.HeaderController;
import dev.prozilla.pine.editor.entity.ui.EditorNodeRootPrefab;
import dev.prozilla.pine.editor.system.ui.ViewportInputHandler;
import dev.prozilla.pine.editor.system.ui.ViewportUpdater;

public class EditorScene extends Scene {
	
	private final Application guest;
	
	public EditorScene(Application guest) {
		super("Editor");
		this.guest = guest;
	}
	
	@Override
	protected void load() {
		super.load();
		
		addSystem(new ViewportInputHandler());
		addSystem(new ViewportUpdater());
		
		Entity nodeRoot = addEntity(new EditorNodeRootPrefab(guest));
		
		View headerView = AssetPools.views.load(HeaderController.VIEW_PATH);
		headerView.controller = new HeaderController(guest);
		headerView.instantiate(nodeRoot);
	}
	
}
