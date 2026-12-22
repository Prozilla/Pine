package dev.prozilla.pine.core.system.standard.ui;

import dev.prozilla.pine.common.math.dimension.Dimension;
import dev.prozilla.pine.common.math.dimension.DualDimension;
import dev.prozilla.pine.common.math.dimension.QuadDimension;
import dev.prozilla.pine.common.math.vector.Vector2f;
import dev.prozilla.pine.core.Application;
import dev.prozilla.pine.core.component.ui.Node;
import dev.prozilla.pine.core.component.ui.NodeRoot;
import dev.prozilla.pine.core.component.ui.style.LineStyle;
import dev.prozilla.pine.core.entity.Entity;
import dev.prozilla.pine.core.scene.Scene;
import dev.prozilla.pine.test.MockApplication;
import dev.prozilla.pine.test.TestLoggingExtension;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(TestLoggingExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class NodeUpdaterTest {
	
	private static final float EPSILON = 1e-4f;
	
	@Test
	void testZeroSizeDetachedNodeWithoutRoot() {
		Scene scene = mockScene();
		Entity entity = new Entity(scene, "Detached");
		Node node = entity.addComponent(new Node());
		
		NodeUpdater.updateNode(node);
		
		assertEquals(new Vector2f(0, 0), node.currentPosition, "node position should be set after updating");
		
		scene.getApplication().destroy();
	}
	
	@Test
	void testFixedPosition() {
		Scene scene = mockScene();
		Entity root = mockRoot(scene, 1000, 600);
		
		Node node = mockNode(root, "FixedNode", 80, 40);
		node.position = Node.Position.FIXED;
		node.inset = QuadDimension.topRight();
		node.margin = new QuadDimension(16, 16);
		NodeUpdater.updateNode(node);
		
		assertEquals(1000 - 80 - 16, node.currentPosition.x, EPSILON, "node should be pinned to the right while respecting margin");
		assertEquals(600 - 40 - 16, node.currentPosition.y, EPSILON, "node should be pinned to the top while respecting margin");
		assertEquals(node.currentPosition.x, node.entity.transform.position.x, EPSILON, "node position should be applied to transform");
		assertEquals(node.currentPosition.y, node.entity.transform.position.y, EPSILON, "node position should be applied to transform");
		
		scene.getApplication().destroy();
	}
	
	@Test
	void testAutoMarginCentering() {
		Scene scene = mockScene();
		Entity root = mockRoot(scene, 1000, 600);
		
		Node node = mockNode(root, "CenteredNode", 200, 100);
		node.position = Node.Position.FIXED;
		node.inset = QuadDimension.zero();
		node.margin = QuadDimension.auto();
		NodeUpdater.updateNode(node);
		
		assertEquals(400, node.currentPosition.x, EPSILON, "node should be horizontally centered");
		assertEquals(250, node.currentPosition.y, EPSILON, "node should be vertically centered");
		
		scene.getApplication().destroy();
	}
	
	@Test
	void testAbsolutePosition() {
		Scene scene = mockScene();
		Entity root = mockRoot(scene, 1000, 600);
		
		Node fixedNode = mockNode(root, "FixedNode", 400, 300);
		fixedNode.position = Node.Position.FIXED;
		fixedNode.inset = QuadDimension.bottomLeft(new Dimension(50), new Dimension(100));
		fixedNode.borderStyle = LineStyle.SOLID;
		fixedNode.borderWidth = new Dimension(4);
		NodeUpdater.updateNode(fixedNode);
		
		Node staticNode = mockNode(fixedNode.entity, "StaticNode", 200, 100);
		staticNode.position = Node.Position.STATIC;
		NodeUpdater.updateNode(staticNode);
		
		// Absolute child must skip static parent and position relative to ancestor's padding box
		Node absoluteNode = mockNode(staticNode.entity, "AbsoluteNode", 20, 20);
		absoluteNode.position = Node.Position.ABSOLUTE;
		absoluteNode.inset = QuadDimension.topRight(new Dimension(10));
		NodeUpdater.updateNode(absoluteNode);
		
		// Ancestor is at (100, 50) with size (408, 308), including a 4px border on each side
		float expectedX = 100 + 4 + 400 - 20 - 10;
		float expectedY = 50 + 4 + 300 - 20 - 10;
		assertEquals(expectedX, absoluteNode.currentPosition.x, EPSILON);
		assertEquals(expectedY, absoluteNode.currentPosition.y, EPSILON);
		
		scene.getApplication().destroy();
	}
	
	@Test
	void testStaticAndRelativePositionWithInset() {
		Scene scene = mockScene();
		Entity root = mockRoot(scene, 800, 600);
		
		Node staticNode = mockNode(root, "StaticNode", 100, 50);
		staticNode.position = Node.Position.STATIC;
		staticNode.inset = QuadDimension.topLeft(new Dimension(25), new Dimension(30));
		NodeUpdater.updateNode(staticNode);
		
		assertEquals(0, staticNode.currentPosition.x, EPSILON);
		assertEquals(550, staticNode.currentPosition.y, EPSILON);
		
		Node relativeNode = mockNode(root, "RelativeNode", 100, 50);
		relativeNode.position = Node.Position.RELATIVE;
		relativeNode.inset = QuadDimension.topLeft(new Dimension(25), new Dimension(30));
		NodeUpdater.updateNode(relativeNode);
		
		assertEquals(30, relativeNode.currentPosition.x, EPSILON);
		assertEquals(525, relativeNode.currentPosition.y, EPSILON);
		
		scene.getApplication().destroy();
	}
	
	@Test
	void testAsymmetricMarginsAndPadding() {
		Scene scene = mockScene();
		Entity root = mockRoot(scene, 1000, 600);
		
		// Bottom-right pinned node must respect right and bottom margins independently
		Node bottomRight = mockNode(root, "BottomRight", 100, 50);
		bottomRight.position = Node.Position.FIXED;
		bottomRight.inset = QuadDimension.bottomRight();
		bottomRight.margin = new QuadDimension(5, 10, 20, 30);
		NodeUpdater.updateNode(bottomRight);
		
		assertEquals(1000 - 100 - 20, bottomRight.currentPosition.x, EPSILON);
		assertEquals(30, bottomRight.currentPosition.y, EPSILON);
		assertEquals(50 + 10 + 30, bottomRight.getTotalHeight(), EPSILON);
		
		// Node in normal flow must use top margin and asymmetric parent padding
		Node container = mockNode(root, "Container", 400, 300);
		container.padding = new QuadDimension(10, 20, 30, 40);
		NodeUpdater.updateNode(container);
		
		Node child = mockNode(container.entity, "Child", 100, 50);
		child.margin = new QuadDimension(Dimension.auto(), new Dimension(15), new Dimension(5), new Dimension(99));
		NodeUpdater.updateNode(child);
		
		assertEquals(10 + 400 - 100 - 5, child.currentPosition.x, EPSILON);
		assertEquals(container.currentPosition.y + 40 + 300 - 50 - 15, child.currentPosition.y, EPSILON);
		
		scene.getApplication().destroy();
	}
	
	@Test
	void testSingleAxisSizingPreservesAutoAxis() {
		Scene scene = mockScene();
		Entity root = mockRoot(scene, 800, 600);
		
		Node node = mockNode(root, "SingleAxis", 200, 0);
		node.padding = new QuadDimension(10);
		node.currentInnerSize.y = 64;
		NodeUpdater.updateNode(node);
		
		assertEquals(220, node.currentInnerSize.x, EPSILON);
		assertEquals(64, node.currentInnerSize.y, EPSILON);
		
		scene.getApplication().destroy();
	}
	
	private static Scene mockScene() {
		Application application = new MockApplication();
		application.init();
		return application.getCurrentScene();
	}
	
	private static Entity mockRoot(Scene scene, int width, int height) {
		Entity rootEntity = scene.addEntity(new Entity(scene, "Root"));
		NodeRoot root = rootEntity.addComponent(new NodeRoot());
		root.size.set(width, height);
		return rootEntity;
	}
	
	private static Node mockNode(Entity parent, String name, int width, int height) {
		Entity entity = parent.addChild(new Entity(parent.getScene(), name));
		Node node = entity.addComponent(new Node());
		node.size = new DualDimension(width, height);
		node.updateHierarchy();
		return node;
	}
	
}
