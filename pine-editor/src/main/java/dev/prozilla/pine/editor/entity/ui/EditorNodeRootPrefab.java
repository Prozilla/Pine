package dev.prozilla.pine.editor.entity.ui;

import dev.prozilla.pine.core.Application;
import dev.prozilla.pine.core.entity.Entity;
import dev.prozilla.pine.core.entity.prefab.ui.NodeRootPrefab;

public class EditorNodeRootPrefab extends NodeRootPrefab {
	
	protected Application guest;
	
	public EditorNodeRootPrefab(Application guest) {
		this.guest = guest;
	}
	
	@Override
	protected void apply(Entity entity) {
		super.apply(entity);
		
		entity.addChild(new ViewportPrefab(guest));
	}
}
