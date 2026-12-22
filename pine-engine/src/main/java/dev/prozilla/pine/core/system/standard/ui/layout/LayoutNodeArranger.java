package dev.prozilla.pine.core.system.standard.ui.layout;

import dev.prozilla.pine.common.math.vector.Alignment;
import dev.prozilla.pine.core.component.ui.LayoutNode;
import dev.prozilla.pine.core.component.ui.Node;
import dev.prozilla.pine.core.entity.EntityChunk;
import dev.prozilla.pine.core.system.standard.ui.NodeUpdater;
import dev.prozilla.pine.core.system.update.UpdateSystem;

/**
 * Arranges children of layout nodes based on their size and the alignment and distribution of the layout.
 */
public final class LayoutNodeArranger extends UpdateSystem {
	
	public LayoutNodeArranger() {
		super(LayoutNode.class, Node.class);
	}
	
	@Override
	protected void process(EntityChunk chunk, float deltaTime) {
		LayoutNode layoutNode = chunk.getComponent(LayoutNode.class);
		Node node = chunk.getComponent(Node.class);
		arrangeLayoutNode(layoutNode, node);
	}
	
	public static void arrangeLayoutNode(LayoutNode layoutNode, Node parentNode) {
		NodeUpdater.updateNode(parentNode);
		
		if (layoutNode.content.isEmpty() || !layoutNode.arrangeChildren) {
			return;
		}
		
		float gap = layoutNode.currentGap;
		
		// Calculate initial offset
		float offsetX = parentNode.currentPosition.x + parentNode.getBoxLeft();
		float offsetY = parentNode.currentPosition.y + parentNode.getBoxBottom();
		
		switch (layoutNode.direction) {
			case LEFT -> offsetX = parentNode.currentPosition.x + layoutNode.innerSize.x + layoutNode.content.getFirst().currentOuterSize.x;
			case DOWN -> offsetY = parentNode.currentPosition.y + layoutNode.innerSize.y + layoutNode.content.getFirst().currentOuterSize.y;
		}
		
		if (layoutNode.distribution == LayoutNode.Distribution.CENTER) {
			switch (layoutNode.direction) {
				case LEFT -> offsetX -= (layoutNode.innerSize.x - (layoutNode.totalContentSize.x + gap * (layoutNode.content.size() - 1))) / 2;
				case RIGHT -> offsetX += (layoutNode.innerSize.x - (layoutNode.totalContentSize.x + gap * (layoutNode.content.size() - 1))) / 2;
				case UP -> offsetY += (layoutNode.innerSize.y - (layoutNode.totalContentSize.y + gap * (layoutNode.content.size() - 1))) / 2;
				case DOWN -> offsetY -= (layoutNode.innerSize.y - (layoutNode.totalContentSize.y + gap * (layoutNode.content.size() - 1))) / 2;
			}
		}
		
		// Calculate individual offset for each child node
		int count = layoutNode.content.size();
		for (int i = 0; i < count; i++) {
			Node childNode = layoutNode.content.get(i);
			
			// Move offset for current child node
			switch (layoutNode.direction) {
				case LEFT -> offsetX -= (i == 0)
					? childNode.currentOuterSize.x * 2 - parentNode.getBoxLeft()
					: childNode.currentOuterSize.x + gap;
				case DOWN -> offsetY -= (i == 0)
					? childNode.currentOuterSize.y * 2 - parentNode.getBoxBottom()
					: childNode.currentOuterSize.y + gap;
			}
			
			// Adjust offset based on alignments
			float childOffsetX = offsetX;
			float childOffsetY = offsetY;
			if (layoutNode.direction.isVertical()) {
				// Vertical alignment
				if (layoutNode.alignment == Alignment.END) {
					childOffsetX = offsetX + (layoutNode.innerSize.x - childNode.currentOuterSize.x);
				} else if (layoutNode.alignment == Alignment.CENTER) {
					childOffsetX = offsetX + (layoutNode.innerSize.x - childNode.currentOuterSize.x) / 2;
				}
			} else {
				// Horizontal alignment
				if (layoutNode.alignment == Alignment.END) {
					childOffsetY = offsetY + (layoutNode.innerSize.y - childNode.currentOuterSize.y);
				} else if (layoutNode.alignment == Alignment.CENTER) {
					childOffsetY = offsetY + (layoutNode.innerSize.y - childNode.currentOuterSize.y) / 2;
				}
			}
			
			// Set offset for current child node
			childNode.offset.x = childOffsetX;
			childNode.offset.y = childOffsetY;
			childNode.iterations++;
			
			if (childNode.iterations > 4) {
				childNode.readyToRender = true;
			}
			
			// Move offset for next child node
			switch (layoutNode.direction) {
				case RIGHT -> offsetX += childNode.currentOuterSize.x + gap;
				case UP -> offsetY += childNode.currentOuterSize.y + gap;
			}
		}
	}
}
