package dev.prozilla.pine.common.property.style;

import dev.prozilla.pine.common.asset.style.StyleRule;
import dev.prozilla.pine.common.asset.style.StyledPropertyKey;
import dev.prozilla.pine.common.property.adaptive.AdaptiveObjectProperty;
import dev.prozilla.pine.common.property.animated.AnimationCurve;
import dev.prozilla.pine.common.property.animated.transitioned.TransitionedObjectProperty;
import dev.prozilla.pine.core.component.ui.Node;

import java.util.List;

public final class StyledPositionProperty extends StyledObjectProperty<Node.Position> {
	
	public StyledPositionProperty(StyledPropertyKey<Node.Position> name, Node node, List<StyleRule<Node.Position>> styleRules, AdaptiveObjectProperty<Node.Position> defaultValue) {
		this(name, node, styleRules, defaultValue, null);
	}
	
	public StyledPositionProperty(StyledPropertyKey<Node.Position> name, Node node, List<StyleRule<Node.Position>> styleRules, AdaptiveObjectProperty<Node.Position> defaultValue, List<StyleRule<AnimationCurve>> transitionRules) {
		super(name, node, styleRules, defaultValue, transitionRules);
	}
	
	@Override
	protected TransitionedObjectProperty<Node.Position> createTransitionedProperty(Node.Position initialValue, AnimationCurve curve) {
		return null;
	}
	
	@Override
	public boolean supportsTransitions() {
		return false;
	}
	
}
