package dev.prozilla.pine.common.property.style;

import dev.prozilla.pine.common.asset.style.StyleRule;
import dev.prozilla.pine.common.asset.style.StyledPropertyKey;
import dev.prozilla.pine.common.property.adaptive.AdaptiveObjectProperty;
import dev.prozilla.pine.common.property.animated.AnimationCurve;
import dev.prozilla.pine.common.property.animated.transitioned.TransitionedObjectProperty;
import dev.prozilla.pine.core.component.ui.Node;

import java.util.List;

public final class StyledBoxSizingProperty extends StyledObjectProperty<Node.BoxSizing> {
	
	public StyledBoxSizingProperty(StyledPropertyKey<Node.BoxSizing> name, Node node, List<StyleRule<Node.BoxSizing>> styleRules, AdaptiveObjectProperty<Node.BoxSizing> defaultValue) {
		this(name, node, styleRules, defaultValue, null);
	}
	
	public StyledBoxSizingProperty(StyledPropertyKey<Node.BoxSizing> name, Node node, List<StyleRule<Node.BoxSizing>> styleRules, AdaptiveObjectProperty<Node.BoxSizing> defaultValue, List<StyleRule<AnimationCurve>> transitionRules) {
		super(name, node, styleRules, defaultValue, transitionRules);
	}
	
	@Override
	protected TransitionedObjectProperty<Node.BoxSizing> createTransitionedProperty(Node.BoxSizing initialValue, AnimationCurve curve) {
		return null;
	}
	
	@Override
	public boolean supportsTransitions() {
		return false;
	}
	
}
