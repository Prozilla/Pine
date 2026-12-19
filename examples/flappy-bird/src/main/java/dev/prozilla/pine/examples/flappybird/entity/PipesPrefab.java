package dev.prozilla.pine.examples.flappybird.entity;

import dev.prozilla.pine.core.entity.Entity;
import dev.prozilla.pine.core.entity.prefab.LayerPrefab;
import dev.prozilla.pine.examples.flappybird.FlappyBird;
import dev.prozilla.pine.examples.flappybird.component.PipesScript;

public class PipesPrefab extends LayerPrefab {
	
	public PipesPrefab() {
		setName("Pipes");
	}
	
	@Override
	protected void apply(Entity entity) {
		super.apply(entity);
		
		PipePrefab pipePrefab = new PipePrefab();
		
		// Add pipes
		float pipeX = FlappyBird.WIDTH / 2f;
		Entity bottomPipe = entity.addChild(pipePrefab.instantiate(entity.getScene(), pipeX, 0, false));
		Entity topPipe = entity.addChild(pipePrefab.instantiate(entity.getScene(), pipeX, 0, true));
		
		entity.addComponent(new PipesScript(bottomPipe, topPipe));
	}
}
