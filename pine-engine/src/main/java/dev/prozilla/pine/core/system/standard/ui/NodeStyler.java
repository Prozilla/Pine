package dev.prozilla.pine.core.system.standard.ui;

import dev.prozilla.pine.common.math.dimension.DualDimension;
import dev.prozilla.pine.core.component.ui.Node;
import dev.prozilla.pine.core.component.ui.style.NodeStyle;
import dev.prozilla.pine.core.entity.EntityChunk;
import dev.prozilla.pine.core.system.update.UpdateSystem;

public final class NodeStyler extends UpdateSystem {
	
	public NodeStyler() {
		super( Node.class, NodeStyle.class);
	}
	
	@Override
	protected void process(EntityChunk chunk, float deltaTime) {
		Node node = chunk.getComponent(Node.class);
		NodeStyle nodeStyle = chunk.getComponent(NodeStyle.class);
		
		if (nodeStyle.getColorProperty() != null) {
			node.color = nodeStyle.getColorProperty().getValue();
		}
		if (nodeStyle.getBackgroundColorProperty() != null) {
			node.backgroundColor = nodeStyle.getBackgroundColorProperty().getValue();
		}
		if (nodeStyle.getWidthProperty() != null) {
			if (node.size == null) {
				node.size = DualDimension.auto();
			}
			node.size.x = nodeStyle.getWidthProperty().getValue();
		}
		if (nodeStyle.getHeightProperty() != null) {
			if (node.size == null) {
				node.size = DualDimension.auto();
			}
			node.size.y = nodeStyle.getHeightProperty().getValue();
		}
		if (nodeStyle.getPaddingProperty() != null) {
			node.padding = nodeStyle.getPaddingProperty().getValue();
		}
		if (nodeStyle.getMarginProperty() != null) {
			node.margin = nodeStyle.getMarginProperty().getValue();
		}
		if (nodeStyle.getPositionProperty() != null) {
			node.position = nodeStyle.getPositionProperty().getValue();
		}
		if (nodeStyle.getInsetProperty() != null) {
			node.inset = nodeStyle.getInsetProperty().getValue();
		}
		if (nodeStyle.getCursorProperty() != null) {
			node.cursor = nodeStyle.getCursorProperty().getValue();
		}
		if (nodeStyle.getBorderWidthProperty() != null) {
			node.borderWidth = nodeStyle.getBorderWidthProperty().getValue();
		}
		if (nodeStyle.getBorderStyleProperty() != null) {
			node.borderStyle = nodeStyle.getBorderStyleProperty().getValue();
		}
		if (nodeStyle.getBorderColorProperty() != null) {
			node.borderColor = nodeStyle.getBorderColorProperty().getValue();
		}
		if (nodeStyle.getOutlineWidthProperty() != null) {
			node.outlineWidth = nodeStyle.getOutlineWidthProperty().getValue();
		}
		if (nodeStyle.getOutlineStyleProperty() != null) {
			node.outlineStyle = nodeStyle.getOutlineStyleProperty().getValue();
		}
		if (nodeStyle.getOutlineColorProperty() != null) {
			node.outlineColor = nodeStyle.getOutlineColorProperty().getValue();
		}
		if (nodeStyle.getOutlineOffsetProperty() != null) {
			node.outlineOffset = nodeStyle.getOutlineOffsetProperty().getValue();
		}
		if (nodeStyle.getBoxSizingProperty() != null) {
			node.boxSizing = nodeStyle.getBoxSizingProperty().getValue();
		}
	}
}
