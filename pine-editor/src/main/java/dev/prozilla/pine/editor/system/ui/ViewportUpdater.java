package dev.prozilla.pine.editor.system.ui;

import dev.prozilla.pine.core.component.ui.FrameNode;
import dev.prozilla.pine.core.entity.EntityChunk;
import dev.prozilla.pine.core.rendering.FrameBufferObject;
import dev.prozilla.pine.core.system.update.UpdateSystem;
import dev.prozilla.pine.editor.component.ViewportData;

public class ViewportUpdater extends UpdateSystem {
	
	public ViewportUpdater() {
		super(FrameNode.class, ViewportData.class);
	}
	
	@Override
	protected void process(EntityChunk chunk, float deltaTime) {
		FrameNode frame = chunk.getComponent(FrameNode.class);
		ViewportData viewportData = chunk.getComponent(ViewportData.class);
		
		FrameBufferObject fbo = viewportData.guest.getRenderer().getFrameBufferObject();
		if (frame.fbo != fbo) {
			frame.fbo = fbo;
		}
	}
}
