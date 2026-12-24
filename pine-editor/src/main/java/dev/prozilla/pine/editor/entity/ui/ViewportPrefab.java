package dev.prozilla.pine.editor.entity.ui;

import dev.prozilla.pine.common.math.dimension.QuadDimension;
import dev.prozilla.pine.common.system.Color;
import dev.prozilla.pine.core.Application;
import dev.prozilla.pine.core.component.ui.Node;
import dev.prozilla.pine.core.entity.Entity;
import dev.prozilla.pine.core.entity.prefab.ui.FramePrefab;
import dev.prozilla.pine.editor.component.ViewportData;
import dev.prozilla.pine.editor.controller.HeaderController;
import dev.prozilla.pine.editor.entity.EntityTag;

public class ViewportPrefab extends FramePrefab {
	
	protected Application guest;
	
	public ViewportPrefab(Application guest) {
		setName("Viewport");
		setTag(EntityTag.VIEWPORT_TAG);
		setPosition(Node.Position.FIXED);
		setInset(new QuadDimension(0, HeaderController.HEIGHT, 0, 0));
		setMargin(QuadDimension.auto());
		setBackgroundColor(new Color(0.1f, 0.1f, 0.1f));
		
		this.guest = guest;
	}
	
	@Override
	protected void apply(Entity entity) {
		super.apply(entity);
		
		entity.addComponent(new ViewportData(guest));
	}
}
