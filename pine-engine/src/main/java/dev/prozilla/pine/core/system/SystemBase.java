package dev.prozilla.pine.core.system;

import dev.prozilla.pine.common.logging.Logger;
import dev.prozilla.pine.common.util.checks.Checks;
import dev.prozilla.pine.core.Application;
import dev.prozilla.pine.core.component.Component;
import dev.prozilla.pine.core.entity.Entity;
import dev.prozilla.pine.core.entity.EntityChunk;
import dev.prozilla.pine.core.entity.EntityQuery;
import dev.prozilla.pine.core.scene.Scene;
import dev.prozilla.pine.core.system.init.InitSystemBase;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Base class for system responsible for handling logic and behaviour for entities that match a query based on their components.
 */
public abstract class SystemBase {
	
	private final Class<? extends Component>[] includedComponentTypes;
	private Class<? extends Component>[] excludedComponentTypes;
	/** Query that entities must match in order to be processed by this system. */
	private EntityQuery query;
	/** When set to <code>false</code>, this system will only process each entity once during each active period. */
	private final boolean allowRepeats;
	/** When set to <code>false</code>, this system will not process entities when the application is paused. */
	private boolean runWhenPaused;
	private String entityTag;
	
	/**
	 * Keeps track of entities that have already been processed,
	 * if <code>runOnce</code> is set to <code>true</code>.
	 */
	private final Set<Integer> processedEntityIds;
	
	protected Scene scene;
	protected Application application;
	protected Logger logger;
	
	protected static final Comparator<EntityChunk> Z_COMPARATOR = Comparator.comparingDouble((a) -> a.getTransform().getGlobalZ());
	
	public SystemBase(Class<? extends Component>[] componentTypes) {
		this(componentTypes, true);
	}
	
	public SystemBase(Class<? extends Component>[] componentTypes, boolean allowRepeats) {
		Checks.isNotNull(componentTypes, "componentTypes");
		
		includedComponentTypes = componentTypes;
		this.allowRepeats = allowRepeats;
		runWhenPaused = true;
		
		processedEntityIds = new HashSet<>();
	}
	
	/**
	 * Restricts this system's query to entities with a given tag.
	 * If multiple entities have overlapping component types and you only want this system to process some of them,
	 * you can use tags to select the right entities.
	 * @throws IllegalStateException If the query has already been created.
	 * @see EntityQuery
	 */
	protected void setRequiredTag(String tag) throws IllegalStateException {
		if (query != null) {
			throw new IllegalStateException("Required tag must be set before the query creation.");
		}
		
		this.entityTag = tag;
	}
	
	@SafeVarargs
	protected final void setExcludedComponentTypes(Class<? extends Component>... componentTypes) throws IllegalArgumentException {
		if (query != null) {
			throw new IllegalStateException("Excluded component types must be set before the query creation.");
		}
		
		if (excludedComponentTypes != null && includedComponentTypes != null) {
			Checks.areDisjoint(excludedComponentTypes, includedComponentTypes, "excludedComponentTypes and includedComponentTypes must be disjoint");
		}
		
		excludedComponentTypes = componentTypes;
	}
	
	protected void setRunWhenPaused(boolean runWhenPaused) {
		this.runWhenPaused = runWhenPaused;
	}
	
	/**
	 * Initializes this system and creates the query.
	 * If there are already entities in the scene, this will register each entity in this system.
	 */
	public void initSystem(Scene scene) {
		Checks.isNotNull(scene, "scene");

		this.scene = scene;
		application = scene.getApplication();
		logger = application.getLogger();
		query = createQuery();
		
		// Process existing entities
		if (query != null && scene.getEntityManager().hasEntities()) {
			for (Entity entity : scene.getEntityManager().getEntities()) {
				register(entity);
			}
		}
	}
	
	protected EntityQuery createQuery() {
		return scene.getQueryPool().getQuery(includedComponentTypes, excludedComponentTypes, !allowRepeats, entityTag);
	}
	
	/**
	 * Registers an entity in this system's query.
	 * @see EntityQuery
	 */
	public void register(Entity entity) {
		if (query == null || !query.register(entity) || allowRepeats || processedEntityIds.contains(entity.id)) {
			return;
		}
		
		if (scene.initialized && this instanceof InitSystemBase initSystemBase) {
			initSystemBase.init();
		}
	}
	
	/**
	 * Unregisters an entity from this system's query.
	 * @see EntityQuery
	 */
	public void unregister(Entity entity) {
		if (!allowRepeats) {
			processedEntityIds.remove(entity.id);
		}
		
		if (query != null) {
			query.unregister(entity);
		}
	}
	
	/**
	 * Iterates over each entity that matches the query of this system.
	 * @param action Action to perform on each entity
	 */
	protected void forEach(Consumer<EntityChunk> action) {
		int contextId = application.getContextId();
		try {
			query.entityChunks.startIteration();
			int count = query.entityChunks.size();
			for (int i = 0; i < count; i++) {
				if (!scene.isActive()) {
					// Abort if the scene was unloaded during the iteration
					break;
				}
				
				EntityChunk entityChunk = query.entityChunks.get(i);
				if (isChunkActive(entityChunk)) {
					beforeChunk(entityChunk);
					accept(entityChunk, action);
					afterChunk(entityChunk);
				}
			}
		} catch (Exception e) {
			logger.error("Failed to iterate over entities in system: " + getClass().getSimpleName(), e);
			if (application.getConfig().stopOnException.get()) {
				application.stop();
			}
		} finally {
			if (contextId == application.getContextId()) {
				query.entityChunks.endIteration();
			}
		}
	}
	
	/**
	 * Iterates over each entity that matches the query of this system in reverse.
	 * @param action Action to perform on each entity
	 */
	protected void forEachReverse(Consumer<EntityChunk> action) {
		int contextId = application.getContextId();
		try {
			query.entityChunks.startIteration();
			int count = query.entityChunks.size();
			for (int i = count - 1; i >= 0; i--) {
				if (!scene.isActive()) {
					// Abort if the scene was unloaded during the iteration
					break;
				}
				
				EntityChunk entityChunk = query.entityChunks.get(i);
				if (isChunkActive(entityChunk)) {
					beforeChunk(entityChunk);
					accept(entityChunk, action);
					afterChunk(entityChunk);
				}
			}
		} catch (Exception e) {
			logger.error("Failed to iterate over entities in system: " + getClass().getSimpleName(), e);
		} finally {
			if (contextId == application.getContextId()) {
				query.entityChunks.endIteration();
			}
		}
	}
	
	protected boolean isChunkActive(EntityChunk chunk) {
		return chunk.isActive();
	}
	
	protected void beforeChunk(EntityChunk chunk) {
	
	}
	
	protected void afterChunk(EntityChunk chunk) {
	
	}
	
	/**
	 * Performs an action on a single entity chunk in this system.
	 * @param entityChunk Entity chunk to perform action on
	 * @param action Action to perform on entity chunk
	 */
	private void accept(EntityChunk entityChunk, Consumer<EntityChunk> action) throws NullPointerException {
		Checks.isNotNull(entityChunk, "entityChunk");
		Checks.isNotNull(action, "action");
		
		if (!entityChunk.isActive() || (!allowRepeats && processedEntityIds.contains(entityChunk.getEntity().id))) {
			return;
		}
		
		try {
			action.accept(entityChunk);
		} catch (Exception e) {
			logger.error("Failed to run action on entity in system: " + getClass().getSimpleName(), e);
			if (application.getConfig().stopOnException.get()) {
				application.stop();
			}
		} finally {
			if (!allowRepeats) {
				processedEntityIds.add(entityChunk.getEntity().id);
			}
		}
	}
	
	/**
	 * Sorts the entity chunks in this system based on a comparator.
	 */
	protected void sort(Comparator<EntityChunk> comparator) {
		if (query != null) {
			query.entityChunks.sort(comparator);
		}
	}
	
	protected List<EntityChunk> getChunks() {
		return query.entityChunks;
	}
	
	/**
	 * Returns true if this system has any entity chunks.
	 * @see EntityQuery
	 */
	public boolean hasEntityChunks() {
		return query != null && query.hasEntityChunks();
	}
	
	public boolean shouldRun() {
		return hasEntityChunks() && (runWhenPaused || !application.isPaused());
	}
	
	public void print() {
		String systemName = getClass().getSimpleName();
		int groupCount = query.entityChunks.size();
		
		logger.logf("%s: (%s)", systemName, groupCount);
	}
}
