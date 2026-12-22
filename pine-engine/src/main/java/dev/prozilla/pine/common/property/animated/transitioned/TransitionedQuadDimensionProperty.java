package dev.prozilla.pine.common.property.animated.transitioned;

import dev.prozilla.pine.common.math.dimension.Dimension;
import dev.prozilla.pine.common.math.dimension.QuadDimension;
import dev.prozilla.pine.common.property.animated.AnimationCurve;

public class TransitionedQuadDimensionProperty extends TransitionedObjectProperty<QuadDimension> {
	
	protected Dimension.Mix mixedDimensionX;
	protected Dimension.Mix mixedDimensionY;
	protected Dimension.Mix mixedDimensionZ;
	protected Dimension.Mix mixedDimensionW;
	protected QuadDimension result;
	
	public TransitionedQuadDimensionProperty(QuadDimension initialValue, AnimationCurve curve) {
		super(initialValue, curve);
	}
	
	@Override
	protected void handleTransitionStart() {
		mixedDimensionX = new Dimension.Mix(start.x, end.x);
		mixedDimensionY = new Dimension.Mix(start.y, end.y);
		mixedDimensionZ = new Dimension.Mix(start.z, end.z);
		mixedDimensionW = new Dimension.Mix(start.w, end.w);
		result = new QuadDimension(mixedDimensionX, mixedDimensionY, mixedDimensionZ, mixedDimensionW);
	}
	
	@Override
	public QuadDimension getValue() {
		float factor = getProgress();
		
		if (factor == 0) {
			return start;
		} else if (factor == 1) {
			return end;
		}
		
		mixedDimensionX.setFactor(factor);
		mixedDimensionY.setFactor(factor);
		mixedDimensionZ.setFactor(factor);
		mixedDimensionW.setFactor(factor);
		return result;
	}
	
}
