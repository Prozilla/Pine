package dev.prozilla.pine.core.system.standard.layer;

import dev.prozilla.pine.core.Application;
import dev.prozilla.pine.core.component.RenderLayer;
import dev.prozilla.pine.core.entity.Entity;
import dev.prozilla.pine.core.scene.Scene;
import dev.prozilla.pine.test.MockApplication;
import dev.prozilla.pine.test.TestLoggingExtension;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(TestLoggingExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class RenderLayerUpdaterTest {
	
	private static final float EPSILON = 1e-5f;
	
	@Test
	void testNestedRenderLayerGlobalDepths() {
		Application application = new MockApplication();
		application.init();
		
		Scene scene = application.getCurrentScene();
		
		// Background root layers
		for (int i = 0; i < 4; i++) {
			Entity background = scene.addEntity(new Entity(scene, "Background" + i));
			background.addComponent(new RenderLayer());
		}
		
		// Foreground layers
		Entity foreground = scene.addEntity(new Entity(scene, "Foreground"));
		foreground.addComponent(new RenderLayer());
		
		Entity childA = foreground.addChild(new Entity(scene, "A"));
		childA.addComponent(new RenderLayer());
		Entity childAA = childA.addChild(new Entity(scene, "AA"));
		childAA.addComponent(new RenderLayer());
		Entity childAAA = childAA.addChild(new Entity(scene, "AAA"));
		childAAA.addComponent(new RenderLayer());
		
		Entity childB = foreground.addChild(new Entity(scene, "B"));
		childB.addComponent(new RenderLayer());
		Entity childBA = childB.addChild(new Entity(scene, "BA"));
		childBA.addComponent(new RenderLayer());
		
		scene.updateZIndices();
		
		// Shallow later sibling must have strictly higher global z coordinate than deep earlier sibling
		assertTrue(childAAA.transform.getGlobalZ() < childB.transform.getGlobalZ());
		assertTrue(childB.transform.getGlobalZ() < childBA.transform.getGlobalZ());
		
		// Model matrix Z translation must match global z coordinate
		assertEquals(childAAA.transform.getGlobalZ(), childAAA.transform.getModelMatrix().m23, EPSILON);
		assertEquals(childB.transform.getGlobalZ(), childB.transform.getModelMatrix().m23, EPSILON);
		assertEquals(childBA.transform.getGlobalZ(), childBA.transform.getModelMatrix().m23, EPSILON);
		
		application.destroy();
	}
	
	@Test
	void testRenderChildrenBelowAndIntermediateNonLayerEntity() {
		Application application = new MockApplication();
		application.init();
		
		Scene scene = application.getCurrentScene();
		
		Entity parent = scene.addEntity(new Entity(scene, "Parent"));
		parent.addComponent(new RenderLayer(true));
		
		Entity wrapper = parent.addChild(new Entity(scene, "Wrapper"));
		wrapper.transform.position.z = 5f;
		
		Entity child = wrapper.addChild(new Entity(scene, "Child"));
		child.addComponent(new RenderLayer());
		
		scene.updateZIndices();
		
		assertTrue(child.transform.getGlobalZ() < parent.transform.getGlobalZ(), "child should be rendered below parent");
		assertEquals(child.transform.getGlobalZ(), child.transform.getModelMatrix().m23, EPSILON);
		assertEquals(parent.transform.getGlobalZ(), parent.transform.getModelMatrix().m23, EPSILON);
		
		application.destroy();
	}
	
}
