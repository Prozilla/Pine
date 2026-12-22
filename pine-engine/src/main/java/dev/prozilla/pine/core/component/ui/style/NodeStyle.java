package dev.prozilla.pine.core.component.ui.style;

import dev.prozilla.pine.common.asset.style.StyleSheet;
import dev.prozilla.pine.common.property.style.*;
import dev.prozilla.pine.core.component.animation.AnimationData;
import dev.prozilla.pine.core.component.ui.Node;

import java.util.Set;

/**
 * A component that applies styles to nodes.
 */
public class NodeStyle extends NodeStyleBase {
	
	private StyledColorProperty colorProperty;
	private StyledColorProperty backgroundColorProperty;
	private StyledDimensionProperty widthProperty;
	private StyledDimensionProperty heightProperty;
	private StyledQuadDimensionProperty paddingProperty;
	private StyledQuadDimensionProperty marginProperty;
	private StyledPositionProperty positionProperty;
	private StyledQuadDimensionProperty insetProperty;
	private StyledCursorProperty cursorProperty;
	private StyledDimensionProperty borderWidthProperty;
	private StyledLineStyleProperty borderStyleProperty;
	private StyledColorProperty borderColorProperty;
	private StyledDimensionProperty outlineWidthProperty;
	private StyledLineStyleProperty outlineStyleProperty;
	private StyledColorProperty outlineColorProperty;
	private StyledDimensionProperty outlineOffsetProperty;
	private StyledBoxSizingProperty boxSizingProperty;
	
	public NodeStyle(AnimationData animationData, Node node) {
		this(animationData, node, null);
	}
	
	public NodeStyle(AnimationData animationData, Node node, Set<StyleSheet> styleSheets) {
		super(animationData, node, styleSheets);
	}
	
	@Override
	protected void createProperties() {
		StyleSheet styleSheet = StyleSheet.mergeAll(getStyleSheets());
		
		// TODO: Replace with list of properties
		setColorProperty(styleSheet.createColorProperty(node));
		setBackgroundColorProperty(styleSheet.createBackgroundColorProperty(node));
		setWidthProperty(styleSheet.createWidthProperty(node));
		setHeightProperty(styleSheet.createHeightProperty(node));
		setPaddingProperty(styleSheet.createPaddingProperty(node));
		setMarginProperty(styleSheet.createMarginProperty(node));
		setPositionProperty(styleSheet.createPositionProperty(node));
		setInsetProperty(styleSheet.createInsetProperty(node));
		setCursorProperty(styleSheet.createCursorProperty(node));
		setBorderWidthProperty(styleSheet.createBorderWidthProperty(node));
		setBorderStyleProperty(styleSheet.createBorderStyleProperty(node));
		setBorderColorProperty(styleSheet.createBorderColorProperty(node));
		setOutlineWidthProperty(styleSheet.createOutlineWidthProperty(node));
		setOutlineStyleProperty(styleSheet.createOutlineStyleProperty(node));
		setOutlineColorProperty(styleSheet.createOutlineColorProperty(node));
		setOutlineOffsetProperty(styleSheet.createOutlineOffsetProperty(node));
		setBoxSizingProperty(styleSheet.createBoxSizingProperty(node));
	}
	
	public StyledColorProperty getColorProperty() {
		return colorProperty;
	}
	
	public void setColorProperty(StyledColorProperty colorProperty) {
		this.colorProperty = changeProperty(this.colorProperty, colorProperty);
	}
	
	public StyledColorProperty getBackgroundColorProperty() {
		return backgroundColorProperty;
	}
	
	public void setBackgroundColorProperty(StyledColorProperty backgroundColorProperty) {
		this.backgroundColorProperty = changeProperty(this.backgroundColorProperty, backgroundColorProperty);
	}
	
	public StyledDimensionProperty getWidthProperty() {
		return widthProperty;
	}
	
	public void setWidthProperty(StyledDimensionProperty widthProperty) {
		this.widthProperty = changeProperty(this.widthProperty, widthProperty);
	}
	
	public StyledDimensionProperty getHeightProperty() {
		return heightProperty;
	}
	
	public void setHeightProperty(StyledDimensionProperty heightProperty) {
		this.heightProperty = changeProperty(this.heightProperty, heightProperty);
	}
	
	public StyledQuadDimensionProperty getPaddingProperty() {
		return paddingProperty;
	}
	
	public void setPaddingProperty(StyledQuadDimensionProperty paddingProperty) {
		this.paddingProperty = changeProperty(this.paddingProperty, paddingProperty);
	}
	
	public StyledQuadDimensionProperty getMarginProperty() {
		return marginProperty;
	}
	
	public void setMarginProperty(StyledQuadDimensionProperty marginProperty) {
		this.marginProperty = changeProperty(this.marginProperty, marginProperty);
	}
	
	public StyledPositionProperty getPositionProperty() {
		return positionProperty;
	}
	
	public void setPositionProperty(StyledPositionProperty positionProperty) {
		this.positionProperty = changeProperty(this.positionProperty, positionProperty);
	}
	
	public StyledQuadDimensionProperty getInsetProperty() {
		return insetProperty;
	}
	
	public void setInsetProperty(StyledQuadDimensionProperty insetProperty) {
		this.insetProperty = changeProperty(this.insetProperty, insetProperty);
	}
	
	public StyledCursorProperty getCursorProperty() {
		return cursorProperty;
	}
	
	public void setCursorProperty(StyledCursorProperty cursorProperty) {
		this.cursorProperty = changeProperty(this.cursorProperty, cursorProperty);
	}
	
	public StyledDimensionProperty getBorderWidthProperty() {
		return borderWidthProperty;
	}
	
	public void setBorderWidthProperty(StyledDimensionProperty borderWidthProperty) {
		this.borderWidthProperty = changeProperty(this.borderWidthProperty, borderWidthProperty);
	}
	
	public StyledLineStyleProperty getBorderStyleProperty() {
		return borderStyleProperty;
	}
	
	public void setBorderStyleProperty(StyledLineStyleProperty borderStyleProperty) {
		this.borderStyleProperty = changeProperty(this.borderStyleProperty, borderStyleProperty);
	}
	
	public StyledColorProperty getBorderColorProperty() {
		return borderColorProperty;
	}
	
	public void setBorderColorProperty(StyledColorProperty borderColorProperty) {
		this.borderColorProperty = changeProperty(this.borderColorProperty, borderColorProperty);
	}
	
	public StyledDimensionProperty getOutlineWidthProperty() {
		return outlineWidthProperty;
	}
	
	public void setOutlineWidthProperty(StyledDimensionProperty outlineWidthProperty) {
		this.outlineWidthProperty = changeProperty(this.outlineWidthProperty, outlineWidthProperty);
	}
	
	public StyledLineStyleProperty getOutlineStyleProperty() {
		return outlineStyleProperty;
	}
	
	public void setOutlineStyleProperty(StyledLineStyleProperty outlineStyleProperty) {
		this.outlineStyleProperty = changeProperty(this.outlineStyleProperty, outlineStyleProperty);
	}
	
	public StyledColorProperty getOutlineColorProperty() {
		return outlineColorProperty;
	}
	
	public void setOutlineColorProperty(StyledColorProperty outlineColorProperty) {
		this.outlineColorProperty = changeProperty(this.outlineColorProperty, outlineColorProperty);
	}
	
	public StyledDimensionProperty getOutlineOffsetProperty() {
		return outlineOffsetProperty;
	}
	
	public void setOutlineOffsetProperty(StyledDimensionProperty outlineOffsetProperty) {
		this.outlineOffsetProperty = changeProperty(this.outlineOffsetProperty, outlineOffsetProperty);
	}
	
	public StyledBoxSizingProperty getBoxSizingProperty() {
		return boxSizingProperty;
	}
	
	public void setBoxSizingProperty(StyledBoxSizingProperty boxSizingProperty) {
		this.boxSizingProperty = changeProperty(this.boxSizingProperty, boxSizingProperty);
	}
	
}
