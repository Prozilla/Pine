package dev.prozilla.pine.core.system.standard.script;

import dev.prozilla.pine.core.component.script.Script;
import dev.prozilla.pine.core.entity.EntityChunk;
import dev.prozilla.pine.core.state.input.Input;
import dev.prozilla.pine.core.system.input.InputSystem;

public final class ScriptInputHandler extends InputSystem {
	
	public ScriptInputHandler() {
		super(Script.class);
	}
	
	@Override
	protected void process(EntityChunk chunk, Input input, float deltaTime) {
		chunk.getComponent(Script.class).input(input, deltaTime);
	}
	
}
