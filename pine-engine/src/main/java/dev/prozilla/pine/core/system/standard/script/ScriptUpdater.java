package dev.prozilla.pine.core.system.standard.script;

import dev.prozilla.pine.core.component.script.Script;
import dev.prozilla.pine.core.entity.EntityChunk;
import dev.prozilla.pine.core.system.update.UpdateSystem;

public final class ScriptUpdater extends UpdateSystem {
	
	public ScriptUpdater() {
		super(Script.class);
	}
	
	@Override
	protected void process(EntityChunk chunk, float deltaTime) {
		Script script = chunk.getComponent(Script.class);
		script.update(script.applyTimeScale ? deltaTime * timeScale : deltaTime);
	}
	
}
