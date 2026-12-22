package dev.prozilla.pine.core.system.standard.ui.layout;

import dev.prozilla.pine.common.math.dimension.Unit;
import dev.prozilla.pine.core.component.ui.LayoutNode;
import dev.prozilla.pine.core.component.ui.Node;
import dev.prozilla.pine.core.entity.EntityChunk;
import dev.prozilla.pine.core.system.update.UpdateSystem;

/**
 * Resizes layout nodes based on the sizes of their children.
 */
public final class LayoutNodeResizer extends UpdateSystem {
	
	public LayoutNodeResizer() {
		super(LayoutNode.class, Node.class);
	}
	
	@Override
	protected void process(EntityChunk chunk, float deltaTime) {
		LayoutNode layoutNode = chunk.getComponent(LayoutNode.class);
		Node node = chunk.getComponent(Node.class);
		resizeLayoutNode(layoutNode, node);
	}
	
	public static void resizeLayoutNode(LayoutNode layoutNode, Node parentNode) {
		// New inner size of the node without padding
		boolean hasWidth = parentNode.getWidth() != 0;
		boolean hasHeight = parentNode.getHeight() != 0;
		float innerWidth = hasWidth ? parentNode.getContentWidth() : 0;
		float innerHeight = hasHeight ? parentNode.getContentHeight() : 0;
		float currentGap = layoutNode.getGap();
		
		// Calculate total outer size of all children in normal flow
		layoutNode.totalContentSize.set(0);
		layoutNode.content.clear();
		int childCount = layoutNode.childNodes.size();
		for (int i = 0; i < childCount; i++) {
			Node childNode = layoutNode.childNodes.get(i);
			if (!childNode.isOutOfFlow()) {
				layoutNode.totalContentSize.add(childNode.currentOuterSize);
				layoutNode.content.add(childNode);
			}
		}
		
		int contentCount = layoutNode.content.size();
		
		// Calculate width
		if (hasWidth) {
			// Logic for space between distribution
			if (layoutNode.distribution == LayoutNode.Distribution.SPACE_BETWEEN && contentCount > 0) {
				float newGap = calculateSpaceBetweenGapWithFixedSize(layoutNode, innerHeight, innerWidth);
				currentGap = Math.max(newGap, currentGap);
			}
		} else if (contentCount > 0) {
			float gap = currentGap;
			
			if (layoutNode.distribution == LayoutNode.Distribution.SPACE_BETWEEN) {
				gap = 0;
			}
			
			for (int i = 0; i < contentCount; i++) {
				Node childNode = layoutNode.content.get(i);
				
				switch (layoutNode.direction) {
					case UP:
					case DOWN:
						if (childNode.size == null || childNode.size.x.getUnit() != Unit.PERCENTAGE) {
							innerWidth = Math.max(innerWidth, childNode.currentOuterSize.x);
						}
						break;
					case LEFT:
					case RIGHT:
						if (childNode.size == null || childNode.size.x.getUnit() != Unit.PERCENTAGE) {
							innerWidth += childNode.currentOuterSize.x + gap;
						}
						break;
				}
			}
			
			// Subtract gap for last element
			if (layoutNode.direction.isHorizontal()) {
				innerWidth -= gap;
			}
			
			// Logic for space between distribution
			currentGap = calculateSpaceBetweenGapWithAutoSize(layoutNode, parentNode, currentGap);
		}
		
		// Calculate height
		if (hasHeight) {
			// Logic for space between distribution
			if (layoutNode.distribution == LayoutNode.Distribution.SPACE_BETWEEN && contentCount > 0) {
				float newGap = calculateSpaceBetweenGapWithFixedSize(layoutNode, innerHeight, innerWidth);
				currentGap = Math.max(newGap, currentGap);
			}
		} else if (contentCount > 0) {
			float gap = currentGap;
			
			if (layoutNode.distribution == LayoutNode.Distribution.SPACE_BETWEEN) {
				gap = 0;
			}
			
			for (int i = 0; i < contentCount; i++) {
				Node childNode = layoutNode.content.get(i);
				
				switch (layoutNode.direction) {
					case UP:
					case DOWN:
						innerHeight += childNode.currentOuterSize.y + gap;
						break;
					case LEFT:
					case RIGHT:
						innerHeight = Math.max(innerHeight, childNode.currentOuterSize.y);
						break;
				}
			}
			
			// Subtract gap for last element
			if (layoutNode.direction.isVertical()) {
				innerHeight -= gap;
			}
			
			// Logic for space between distribution
			currentGap = calculateSpaceBetweenGapWithAutoSize(layoutNode, parentNode, currentGap);
		}
		
		// Content size of the node (without padding)
		layoutNode.innerSize.x = innerWidth;
		layoutNode.innerSize.y = innerHeight;
		
		// Inner size of the node (with padding)
		parentNode.currentInnerSize.x = layoutNode.innerSize.x + parentNode.getBoxLeft() + parentNode.getBoxRight();
		parentNode.currentInnerSize.y = layoutNode.innerSize.y + parentNode.getBoxTop() + parentNode.getBoxBottom();
		
		// Outer size of the node (with margin)
		parentNode.currentOuterSize.x = parentNode.currentInnerSize.x + parentNode.getMarginLeft() + parentNode.getMarginRight();
		parentNode.currentOuterSize.y = parentNode.currentInnerSize.y + parentNode.getMarginTop() + parentNode.getMarginBottom();
		
		layoutNode.currentGap = currentGap;
	}
	
	private static float calculateSpaceBetweenGapWithAutoSize(LayoutNode layoutNode, Node parentNode, float currentGap) {
		if (layoutNode.distribution != LayoutNode.Distribution.SPACE_BETWEEN || parentNode.size == null) {
			return currentGap;
		}
		
		if (layoutNode.content.size() >= 2) {
			float newGap;
			if (layoutNode.direction.isHorizontal()) {
				newGap = parentNode.getContentWidth() - layoutNode.totalContentSize.x;
			} else {
				newGap = parentNode.getContentHeight() - layoutNode.totalContentSize.y;
			}
			newGap = newGap / (layoutNode.content.size() - 1);
			
			if (newGap > currentGap) {
				currentGap = newGap;
			}
		}
		
		return currentGap;
	}
	
	private static float calculateSpaceBetweenGapWithFixedSize(LayoutNode layoutNode, float innerHeight, float innerWidth) {
		float newGap = layoutNode.direction.isHorizontal() ? innerWidth - layoutNode.totalContentSize.x : innerHeight - layoutNode.totalContentSize.y;
		return layoutNode.content.size() >= 2 ? newGap / (layoutNode.content.size() - 1) : 0;
	}
}
