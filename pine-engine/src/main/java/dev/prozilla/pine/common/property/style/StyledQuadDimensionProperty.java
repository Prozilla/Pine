package dev.prozilla.pine.common.property.style;

import dev.prozilla.pine.common.asset.style.StyleRule;
import dev.prozilla.pine.common.asset.style.StyledPropertyKey;
import dev.prozilla.pine.common.math.dimension.QuadDimension;
import dev.prozilla.pine.common.property.adaptive.AdaptiveObjectProperty;
import dev.prozilla.pine.common.property.animated.AnimationCurve;
import dev.prozilla.pine.common.property.animated.transitioned.TransitionedQuadDimensionProperty;
import dev.prozilla.pine.core.component.ui.Node;

import java.util.List;

public final class StyledQuadDimensionProperty extends StyledObjectProperty<QuadDimension> {
	
	public StyledQuadDimensionProperty(StyledPropertyKey<QuadDimension> name, Node node, List<StyleRule<QuadDimension>> styleRules, AdaptiveObjectProperty<QuadDimension> defaultValue) {
		this(name, node, styleRules, defaultValue, null);
	}
	
	public StyledQuadDimensionProperty(StyledPropertyKey<QuadDimension> name, Node node, List<StyleRule<QuadDimension>> styleRules, AdaptiveObjectProperty<QuadDimension> defaultValue, List<StyleRule<AnimationCurve>> transitionRules) {
		super(name, node, styleRules, defaultValue, transitionRules);
	}
	
	@Override
	protected TransitionedQuadDimensionProperty createTransitionedProperty(QuadDimension initialValue, AnimationCurve curve) {
		return new TransitionedQuadDimensionProperty(initialValue, curve);
	}
	
}
