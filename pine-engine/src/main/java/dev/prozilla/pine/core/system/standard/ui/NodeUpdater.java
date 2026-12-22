package dev.prozilla.pine.core.system.standard.ui;

import dev.prozilla.pine.common.logging.Logger;
import dev.prozilla.pine.core.component.Transform;
import dev.prozilla.pine.core.component.ui.LayoutNode;
import dev.prozilla.pine.core.component.ui.Node;
import dev.prozilla.pine.core.component.ui.NodeRoot;
import dev.prozilla.pine.core.entity.EntityChunk;
import dev.prozilla.pine.core.system.update.UpdateSystem;

/**
 * Positions nodes based on their position, insets, and layout offset.
 */
public final class NodeUpdater extends UpdateSystem {
	
	public NodeUpdater() {
		super(Node.class);
	}
	
	@Override
	protected void process(EntityChunk chunk, float deltaTime) {
		Node node = chunk.getComponent(Node.class);
		boolean inLayout = updateNode(node);
		
		if (!inLayout) {
			node.readyToRender = true;
		}
	}
	
	public static boolean updateNode(Node node) {
		boolean outOfFlow = node.isOutOfFlow();
		boolean inLayout = !outOfFlow && node.isInLayout();
		
		resizeNode(node);
		positionNode(node, outOfFlow, inLayout);
		
		return inLayout;
	}
	
	public static void resizeNode(Node node) {
		if (!node.entity.hasComponent(LayoutNode.class)) {
			if (node.getWidth() != 0) {
				node.currentInnerSize.x = node.getBoxWidth();
			}
			if (node.getHeight() != 0) {
				node.currentInnerSize.y = node.getBoxHeight();
			}
		}
		
		node.currentOuterSize.x = node.currentInnerSize.x + node.getMarginLeft() + node.getMarginRight();
		node.currentOuterSize.y = node.currentInnerSize.y + node.getMarginTop() + node.getMarginBottom();
	}
	
	private static void positionNode(Node node, boolean outOfFlow, boolean inLayout) {
		if (node.currentInnerSize.x == 0 || node.currentInnerSize.y == 0 || node.position == null) {
			return;
		}
		
		float x;
		float y;
		
		if (inLayout) {
			x = node.getX();
			y = node.getY();
		} else {
			Node contextNode = getContextNode(node, outOfFlow);
			float contextX;
			float contextY;
			float contextWidth;
			float contextHeight;
			
			if (contextNode != null) {
				float edgeLeft = outOfFlow ? contextNode.getBorderWidth() : contextNode.getBoxLeft();
				float edgeRight = outOfFlow ? contextNode.getBorderWidth() : contextNode.getBoxRight();
				float edgeBottom = outOfFlow ? contextNode.getBorderWidth() : contextNode.getBoxBottom();
				float edgeTop = outOfFlow ? contextNode.getBorderWidth() : contextNode.getBoxTop();
				contextX = contextNode.currentPosition.x + edgeLeft;
				contextY = contextNode.currentPosition.y + edgeBottom;
				contextWidth = contextNode.currentInnerSize.x - edgeLeft - edgeRight;
				contextHeight = contextNode.currentInnerSize.y - edgeBottom - edgeTop;
			} else {
				NodeRoot root = getRoot(node);
				if (root == null) {
					return;
				}
				contextX = root.getX();
				contextY = root.getY();
				contextWidth = root.getWidth();
				contextHeight = root.getHeight();
			}
			
			if (outOfFlow) {
				x = resolveOutOfFlowAxis(node, contextX, contextWidth, true);
				y = resolveOutOfFlowAxis(node, contextY, contextHeight, false);
			} else {
				if (node.isAutoMarginLeft() && node.isAutoMarginRight()) {
					x = contextX + (contextWidth - node.currentInnerSize.x) / 2f;
				} else if (node.isAutoMarginLeft()) {
					x = contextX + contextWidth - node.currentInnerSize.x - node.getMarginRight();
				} else {
					x = contextX + node.getX();
				}
				y = contextY + contextHeight - node.currentInnerSize.y - node.getMarginTop() + node.offset.y;
			}
		}
		
		if (node.position == Node.Position.RELATIVE && node.inset != null) {
			if (node.hasLeftInset()) {
				x += node.getLeftInset();
			} else if (node.hasRightInset()) {
				x -= node.getRightInset();
			}
			
			if (node.hasTopInset()) {
				y -= node.getTopInset();
			} else if (node.hasBottomInset()) {
				y += node.getBottomInset();
			}
		}
		
		applyPosition(node, x, y);
	}
	
	private static Node getContextNode(Node node, boolean outOfFlow) {
		if (!outOfFlow) {
			return node.parent;
		}
		if (node.position != Node.Position.ABSOLUTE) {
			return null;
		}
		
		Node containingNode = node.parent;
		while (containingNode != null && containingNode.position == Node.Position.STATIC) {
			containingNode = containingNode.parent;
		}
		return containingNode;
	}
	
	private static float resolveOutOfFlowAxis(Node node, float contextStart, float contextSize, boolean isHorizontal) {
		boolean hasLow = isHorizontal ? node.hasLeftInset() : node.hasBottomInset();
		boolean hasHigh = isHorizontal ? node.hasRightInset() : node.hasTopInset();
		float nodeSize = isHorizontal ? node.currentInnerSize.x : node.currentInnerSize.y;
		
		if (hasLow && hasHigh) {
			boolean autoLow = isHorizontal ? node.isAutoMarginLeft() : node.isAutoMarginBottom();
			boolean autoHigh = isHorizontal ? node.isAutoMarginRight() : node.isAutoMarginTop();
			if (autoLow && autoHigh) {
				float lowInset = isHorizontal ? node.getLeftInset() : node.getBottomInset();
				float highInset = isHorizontal ? node.getRightInset() : node.getTopInset();
				return contextStart + lowInset + (contextSize - lowInset - highInset - nodeSize) / 2f;
			}
		}
		
		boolean alignHigh = isHorizontal ? (!hasLow && hasHigh) : (hasHigh || !hasLow);
		if (alignHigh) {
			float highInset = hasHigh ? (isHorizontal ? node.getRightInset() : node.getTopInset()) : 0;
			float highMargin = isHorizontal ? node.getMarginRight() : node.getMarginTop();
			return contextStart + contextSize - nodeSize - highInset - highMargin;
		}
		float lowInset = hasLow ? (isHorizontal ? node.getLeftInset() : node.getBottomInset()) : 0;
		float lowMargin = isHorizontal ? node.getMarginLeft() : node.getMarginBottom();
		return contextStart + lowInset + lowMargin;
	}
	
	private static void applyPosition(Node node, float x, float y) {
		node.currentPosition.x = x;
		node.currentPosition.y = y;
		
		Transform transform = node.entity.transform;
		Transform parent = transform.parent;
		if (parent != null) {
			transform.position.x = x - parent.getGlobalX();
			transform.position.y = y - parent.getGlobalY();
		} else {
			transform.position.x = x;
			transform.position.y = y;
		}
	}
	
	private static NodeRoot getRoot(Node node) {
		try {
			return node.getRoot();
		} catch (RuntimeException e) {
			Logger.system.error("Failed to position node: " + node, e);
			return null;
		}
	}
}
