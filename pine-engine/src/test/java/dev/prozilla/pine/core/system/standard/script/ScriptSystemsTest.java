package dev.prozilla.pine.core.system.standard.script;

import dev.prozilla.pine.core.Application;
import dev.prozilla.pine.core.component.RenderLayer;
import dev.prozilla.pine.core.component.script.Script;
import dev.prozilla.pine.core.entity.Entity;
import dev.prozilla.pine.core.scene.Scene;
import dev.prozilla.pine.core.state.input.Input;
import dev.prozilla.pine.test.MockApplication;
import dev.prozilla.pine.test.TestLoggingExtension;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(TestLoggingExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class ScriptSystemsTest {
	
	@Test
	void testSharedQuerySortingAndLateUpdate() {
		Application application = new MockApplication();
		application.init();
		
		Scene scene = application.getCurrentScene();
		List<String> inputOrder = new ArrayList<>();
		List<String> updateOrder = new ArrayList<>();
		
		Entity first = scene.addEntity(new Entity(scene, "First"));
		first.addComponent(new RenderLayer());
		Entity second = scene.addEntity(new Entity(scene, "Second"));
		second.addComponent(new RenderLayer());
		
		first.addComponent(new Script() {
			@Override
			public void input(Input input, float deltaTime) {
				inputOrder.add("first#input");
			}
			
			@Override
			public void update(float deltaTime) {
				updateOrder.add("first#update");
				
				// Spawn a dependent script and trigger sortEntities() during iteration
				Entity third = scene.addEntity(new Entity(scene, "Third"));
				third.addComponent(new RenderLayer());
				third.transform.position.z = 0.5f;
				third.addComponent(new Script() {
					@Override
					public void lateUpdate(float deltaTime) {
						updateOrder.add("third#lateUpdate");
					}
				});
				
				first.transform.position.z = 0.75f;
				second.transform.position.z = 0.25f;
				scene.getSystemManager().sortEntities();
			}
			
			@Override
			public void lateUpdate(float deltaTime) {
				updateOrder.add("first#lateUpdate");
			}
		});
		
		second.addComponent(new Script() {
			@Override
			public void input(Input input, float deltaTime) {
				inputOrder.add("second#input");
			}
			
			@Override
			public void update(float deltaTime) {
				updateOrder.add("second#update");
			}
			
			@Override
			public void lateUpdate(float deltaTime) {
				updateOrder.add("second#lateUpdate");
			}
		});
		
		first.transform.position.z = 0.25f;
		second.transform.position.z = 0.75f;
		scene.getSystemManager().sortEntities();
		
		application.input(1f / 60f);
		application.update(1f / 60f);
		
		assertEquals(List.of("second#input", "first#input"), inputOrder, "input events should happen in the reverse order of z-indices");
		assertEquals(List.of("first#update", "second#update", "second#lateUpdate", "third#lateUpdate", "first#lateUpdate"), updateOrder, "update order should not be interrupted");
		
		application.destroy();
	}
	
}
