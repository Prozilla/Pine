package dev.prozilla.pine.core.system.standard.script;

import dev.prozilla.pine.core.component.script.Script;
import dev.prozilla.pine.core.system.update.UpdateSystemBase;

public final class ScriptUpdater extends UpdateSystemBase {
	
	public ScriptUpdater() {
		super(Script.class);
	}
	
	@Override
	public void update(float deltaTime) {
		int contextId = application.getContextId();
		float timeScale = application.getTimer().timeScale;
		
		forEach(chunk -> {
			Script script = chunk.getComponent(Script.class);
			script.update(script.applyTimeScale ? deltaTime * timeScale : deltaTime);
		});
		
		if (!scene.isActive() || contextId != application.getContextId()) {
			return;
		}
		
		forEach(chunk -> {
			Script script = chunk.getComponent(Script.class);
			script.lateUpdate(script.applyTimeScale ? deltaTime * timeScale : deltaTime);
		});
	}
	
}
