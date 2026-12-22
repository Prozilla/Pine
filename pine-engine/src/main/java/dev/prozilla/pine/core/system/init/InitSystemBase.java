package dev.prozilla.pine.core.system.init;

import dev.prozilla.pine.common.lifecycle.Initializable;
import dev.prozilla.pine.core.component.Component;
import dev.prozilla.pine.core.entity.Entity;
import dev.prozilla.pine.core.entity.EntityChunk;
import dev.prozilla.pine.core.system.SystemBase;

/**
 * Base class for systems responsible for handling entity data initialization.
 */
public abstract class InitSystemBase extends SystemBase implements Initializable {
	
	private boolean includeActivations;
	
	@SafeVarargs
	public InitSystemBase(Class<? extends Component>... componentTypes) {
		super(componentTypes, false);
		includeActivations = true;
	}
	
	public void setIncludeActivations(boolean includeActivations) {
		this.includeActivations = includeActivations;
	}
	
	/**
	 * Initializes each entity's data.
	 */
	@Override
	public abstract void init();
	
	@Override
	protected void afterChunk(EntityChunk chunk) {
		chunk.isInitialized = true;
	}
	
	@Override
	protected boolean isChunkActive(EntityChunk chunk) {
		return super.isChunkActive(chunk) && (includeActivations || !chunk.isInitialized);
	}
	
	public void activateEntity(Entity entity) {
		unregister(entity);
		register(entity);
	}
	
}
