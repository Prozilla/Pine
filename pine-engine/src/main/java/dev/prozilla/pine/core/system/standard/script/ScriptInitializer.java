package dev.prozilla.pine.core.system.standard.script;

import dev.prozilla.pine.core.component.script.Script;
import dev.prozilla.pine.core.entity.EntityChunk;
import dev.prozilla.pine.core.system.init.InitSystem;

public final class ScriptInitializer extends InitSystem {
	
	public ScriptInitializer() {
		super(Script.class);
	}
	
	@Override
	protected void process(EntityChunk chunk) {
		chunk.getComponent(Script.class).init();
	}
	
}
