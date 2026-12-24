package dev.prozilla.pine.core.system.standard.ui.frame;

import dev.prozilla.pine.common.system.Color;
import dev.prozilla.pine.core.component.ui.FrameNode;
import dev.prozilla.pine.core.component.ui.Node;
import dev.prozilla.pine.core.entity.EntityChunk;
import dev.prozilla.pine.core.rendering.FrameBufferObject;
import dev.prozilla.pine.core.rendering.Renderer;
import dev.prozilla.pine.core.system.render.RenderPass;
import dev.prozilla.pine.core.system.render.RenderSystem;

public final class FrameRenderer extends RenderSystem {
	
	public FrameRenderer() {
		super(Node.class, FrameNode.class);
		setRenderPass(RenderPass.OVERLAY);
	}
	
	@Override
	protected void process(EntityChunk chunk, Renderer renderer) {
		Node node = chunk.getComponent(Node.class);
		FrameNode frame = chunk.getComponent(FrameNode.class);
		
		FrameBufferObject fbo = frame.fbo;
		if (fbo == null || fbo.getTexture() == null) {
			return;
		}
		
		float width = Math.max(0, node.currentInnerSize.x - node.getBoxLeft() - node.getBoxRight());
		float height = Math.max(0, node.currentInnerSize.y - node.getBoxTop() - node.getBoxBottom());
		if (width > 0 && height > 0) {
			renderer.drawTexture(fbo.getTexture(), node.getBoxLeft(), node.getBoxBottom(), 0, width, height, Color.white());
		}
	}
	
	@Override
	protected boolean isChunkActive(EntityChunk chunk) {
		return super.isChunkActive(chunk) && chunk.getComponent(Node.class).canBeRendered();
	}
}
