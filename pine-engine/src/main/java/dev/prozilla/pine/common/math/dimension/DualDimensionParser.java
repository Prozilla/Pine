package dev.prozilla.pine.common.math.dimension;

import java.util.List;

public class DualDimensionParser extends DimensionsParser<DualDimension> {
	
	@Override
	protected DualDimension combine(List<DimensionBase> dimensions) {
		return switch (dimensions.size()) {
			case 1 -> new DualDimension(dimensions.getFirst());
			case 2 -> new DualDimension(dimensions.getFirst(), dimensions.get(1));
			default -> null;
		};
	}
	
}
