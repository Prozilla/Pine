package dev.prozilla.pine.common.math.dimension;

import java.util.List;

public class QuadDimensionParser extends DimensionsParser<QuadDimension> {
	
	@Override
	protected QuadDimension combine(List<DimensionBase> dimensions) {
		return switch (dimensions.size()) {
			case 1 -> new QuadDimension(dimensions.getFirst());
			case 2 -> new QuadDimension(dimensions.get(1), dimensions.getFirst());
			case 3 -> new QuadDimension(dimensions.get(1), dimensions.getFirst(), dimensions.get(1), dimensions.get(2));
			case 4 -> new QuadDimension(dimensions.get(3), dimensions.getFirst(), dimensions.get(1), dimensions.get(2));
			default -> null;
		};
	}
	
}
