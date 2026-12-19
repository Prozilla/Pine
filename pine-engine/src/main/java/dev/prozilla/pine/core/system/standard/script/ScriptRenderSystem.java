package dev.prozilla.pine.core.system.standard.script;

import dev.prozilla.pine.core.component.script.Script;
import dev.prozilla.pine.core.entity.EntityChunk;
import dev.prozilla.pine.core.rendering.Renderer;
import dev.prozilla.pine.core.system.render.RenderSystem;

public final class ScriptRenderSystem extends RenderSystem {
	
	public ScriptRenderSystem() {
		super(Script.class);
	}
	
	@Override
	protected void process(EntityChunk chunk, Renderer renderer) {
		chunk.getComponent(Script.class).render(renderer);
	}
	
}
