package dev.prozilla.pine.common.asset.style;

import dev.prozilla.pine.common.math.dimension.DimensionBase;
import dev.prozilla.pine.common.math.dimension.QuadDimension;
import dev.prozilla.pine.common.util.parser.Parser;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * A unique identifier for part of a styled property.
 */
public final class StyledPropertyLonghand<P, T> {

	private final String name;
	private final StyledPropertyKey<T> key;
	private final Parser<P> valueParser;
	private final BiFunction<T, P, T> applier;
	
	private static final Map<String, StyledPropertyLonghand<?, ?>> REGISTRY = new HashMap<>();
	
	public static final StyledPropertyLonghand<DimensionBase, QuadDimension> TOP = new StyledPropertyLonghand<>(
		"top",
		StyledPropertyKey.INSET,
		CSSParser.dimensionParser,
		StyledPropertyLonghand::applyTop
	);
	public static final StyledPropertyLonghand<DimensionBase, QuadDimension> BOTTOM = new StyledPropertyLonghand<>(
		"bottom",
		StyledPropertyKey.INSET,
		CSSParser.dimensionParser,
		StyledPropertyLonghand::applyBottom
	);
	public static final StyledPropertyLonghand<DimensionBase, QuadDimension> LEFT = new StyledPropertyLonghand<>(
		"left",
		StyledPropertyKey.INSET,
		CSSParser.dimensionParser,
		StyledPropertyLonghand::applyLeft
	);
	public static final StyledPropertyLonghand<DimensionBase, QuadDimension> RIGHT = new StyledPropertyLonghand<>(
		"right",
		StyledPropertyKey.INSET,
		CSSParser.dimensionParser,
		StyledPropertyLonghand::applyRight
	);
	public static final StyledPropertyLonghand<DimensionBase, QuadDimension> MARGIN_TOP = new StyledPropertyLonghand<>(
		"margin-top",
		StyledPropertyKey.MARGIN,
		CSSParser.dimensionParser,
		StyledPropertyLonghand::applyTop
	);
	public static final StyledPropertyLonghand<DimensionBase, QuadDimension> MARGIN_BOTTOM = new StyledPropertyLonghand<>(
		"margin-bottom",
		StyledPropertyKey.MARGIN,
		CSSParser.dimensionParser,
		StyledPropertyLonghand::applyBottom
	);
	public static final StyledPropertyLonghand<DimensionBase, QuadDimension> MARGIN_LEFT = new StyledPropertyLonghand<>(
		"margin-left",
		StyledPropertyKey.MARGIN,
		CSSParser.dimensionParser,
		StyledPropertyLonghand::applyLeft
	);
	public static final StyledPropertyLonghand<DimensionBase, QuadDimension> MARGIN_RIGHT = new StyledPropertyLonghand<>(
		"margin-right",
		StyledPropertyKey.MARGIN,
		CSSParser.dimensionParser,
		StyledPropertyLonghand::applyRight
	);
	public static final StyledPropertyLonghand<DimensionBase, QuadDimension> PADDING_TOP = new StyledPropertyLonghand<>(
		"padding-top",
		StyledPropertyKey.PADDING,
		CSSParser.dimensionParser,
		StyledPropertyLonghand::applyTop
	);
	public static final StyledPropertyLonghand<DimensionBase, QuadDimension> PADDING_BOTTOM = new StyledPropertyLonghand<>(
		"padding-bottom",
		StyledPropertyKey.PADDING,
		CSSParser.dimensionParser,
		StyledPropertyLonghand::applyBottom
	);
	public static final StyledPropertyLonghand<DimensionBase, QuadDimension> PADDING_LEFT = new StyledPropertyLonghand<>(
		"padding-left",
		StyledPropertyKey.PADDING,
		CSSParser.dimensionParser,
		StyledPropertyLonghand::applyLeft
	);
	public static final StyledPropertyLonghand<DimensionBase, QuadDimension> PADDING_RIGHT = new StyledPropertyLonghand<>(
		"padding-right",
		StyledPropertyKey.PADDING,
		CSSParser.dimensionParser,
		StyledPropertyLonghand::applyRight
	);
	
	private StyledPropertyLonghand(String name, StyledPropertyKey<T> key, Parser<P> valueParser, BiFunction<T, P, T> applier) {
		this.name = name;
		this.key = key;
		this.valueParser = valueParser;
		this.applier = applier;
		REGISTRY.put(name, this);
	}
	
	@Override
	public String toString() {
		return name;
	}
	
	public StyledPropertyKey<T> getKey() {
		return key;
	}
	
	public T apply(T value, P partialValue) {
		return applier.apply(value, partialValue);
	}
	
	public P parseValue(String input) {
		return valueParser.read(input);
	}
	
	public static StyledPropertyLonghand<?, ?> parse(String input) {
		return REGISTRY.get(input.toLowerCase());
	}
	
	private static QuadDimension applyTop(QuadDimension quadDimension, DimensionBase top) {
		return quadDimension.clone().setY(top);
	}
	
	private static QuadDimension applyBottom(QuadDimension quadDimension, DimensionBase bottom) {
		return quadDimension.clone().setW(bottom);
	}
	
	private static QuadDimension applyLeft(QuadDimension quadDimension, DimensionBase left) {
		return quadDimension.clone().setX(left);
	}
	
	private static QuadDimension applyRight(QuadDimension quadDimension, DimensionBase right) {
		return quadDimension.clone().setZ(right);
	}
	
}
