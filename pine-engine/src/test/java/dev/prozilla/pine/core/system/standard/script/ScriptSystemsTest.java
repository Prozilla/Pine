package dev.prozilla.pine.core.system.standard.script;

import dev.prozilla.pine.core.Application;
import dev.prozilla.pine.core.ApplicationMode;
import dev.prozilla.pine.core.component.RenderLayer;
import dev.prozilla.pine.core.component.script.Script;
import dev.prozilla.pine.core.entity.Entity;
import dev.prozilla.pine.core.scene.Scene;
import dev.prozilla.pine.core.state.input.Input;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ScriptSystemsTest {
	
	@Test
	void testSharedQuerySortingAndLateUpdate() {
		Application application = new Application("ScriptTest", 800, 600, new Scene(), 60, ApplicationMode.HEADLESS);
		application.getConfig().logging.errorHandler.setValue(Assertions::fail);
		application.init();
		
		Scene scene = application.getCurrentScene();
		List<String> inputOrder = new ArrayList<>();
		List<String> updateEvents = new ArrayList<>();
		
		Entity first = scene.addEntity(new Entity(scene, "First"));
		first.addComponent(new RenderLayer());
		Entity second = scene.addEntity(new Entity(scene, "Second"));
		second.addComponent(new RenderLayer());
		
		first.addComponent(new Script() {
			@Override
			public void input(Input input, float deltaTime) {
				inputOrder.add("First");
			}
			
			@Override
			public void update(float deltaTime) {
				updateEvents.add("update:First");
				
				// Spawn a dependent script during update and trigger sortEntities() mid-iteration
				Entity spawned = scene.addEntity(new Entity(scene, "Spawned"));
				spawned.addComponent(new RenderLayer());
				spawned.transform.position.z = 0.5f;
				spawned.addComponent(new Script() {
					@Override
					public void lateUpdate(float deltaTime) {
						updateEvents.add("lateUpdate:Spawned");
					}
				});
				
				first.transform.position.z = 0.8f;
				second.transform.position.z = 0.2f;
				scene.getSystemManager().sortEntities();
			}
			
			@Override
			public void lateUpdate(float deltaTime) {
				updateEvents.add("lateUpdate:First");
			}
		});
		
		second.addComponent(new Script() {
			@Override
			public void input(Input input, float deltaTime) {
				inputOrder.add("Second");
			}
			
			@Override
			public void update(float deltaTime) {
				updateEvents.add("update:Second");
			}
			
			@Override
			public void lateUpdate(float deltaTime) {
				updateEvents.add("lateUpdate:Second");
			}
		});
		
		// Sort ascending by z: First (0.2) then Second (0.8)
		first.transform.position.z = 0.2f;
		second.transform.position.z = 0.8f;
		scene.getSystemManager().sortEntities();
		
		application.input(1f / 60f);
		application.update(1f / 60f);
		
		// ScriptInputHandler iterates the shared +z query in reverse (-z: front-to-back)
		assertEquals(List.of("Second", "First"), inputOrder);
		
		// Both update() calls run without mid-iteration shuffling, then all lateUpdate() calls
		// run in the new +z order (Second 0.2, Spawned 0.5, First 0.8), including the newly spawned script
		assertEquals(
			List.of("update:First", "update:Second", "lateUpdate:Second", "lateUpdate:Spawned", "lateUpdate:First"),
			updateEvents
		);
		
		application.destroy();
	}
	
}
