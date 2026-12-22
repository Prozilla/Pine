package dev.prozilla.pine.common.math.dimension;

import dev.prozilla.pine.common.util.StringUtils;
import dev.prozilla.pine.common.util.parser.Parser;

import java.util.ArrayList;
import java.util.List;

public abstract class DimensionsParser<T> extends Parser<T> {
	
	private static final DimensionParser dimensionParser = new DimensionParser();
	
	@Override
	public boolean parse(String input) {
		List<String> sections = StringUtils.tokenize(input);
		if (sections.isEmpty()) {
			return fail();
		}
		
		List<DimensionBase> dimensions = new ArrayList<>(sections.size());
		for (String section : sections) {
			if (!dimensionParser.parse(section)) {
				return fail(dimensionParser.getError());
			}
			dimensions.add(dimensionParser.getResult());
		}
		
		T result = combine(dimensions);
		return result != null ? succeed(result) : fail();
	}
	
	protected abstract T combine(List<DimensionBase> dimensions);
	
}
