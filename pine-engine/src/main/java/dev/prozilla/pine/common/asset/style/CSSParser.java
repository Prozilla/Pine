package dev.prozilla.pine.common.asset.style;

import dev.prozilla.pine.common.asset.style.selector.Selector;
import dev.prozilla.pine.common.asset.style.selector.SelectorParser;
import dev.prozilla.pine.common.math.dimension.DimensionParser;
import dev.prozilla.pine.common.math.dimension.QuadDimensionParser;
import dev.prozilla.pine.common.property.animated.AnimationCurve;
import dev.prozilla.pine.common.property.animated.AnimationCurveParser;
import dev.prozilla.pine.common.property.selection.WrapMode;
import dev.prozilla.pine.common.system.ColorParser;
import dev.prozilla.pine.common.util.StringUtils;
import dev.prozilla.pine.common.util.parser.EnumParser;
import dev.prozilla.pine.common.util.parser.SuppliedSequentialParser;
import dev.prozilla.pine.core.component.ui.style.LineStyle;

import java.util.ArrayList;
import java.util.List;

public class CSSParser extends SuppliedSequentialParser<StyleSheet> {
	
	static final SelectorParser selectorParser = new SelectorParser();
	static final AnimationCurveParser animationCurveParser = new AnimationCurveParser();
	static final ColorParser colorParser = new ColorParser();
	static final DimensionParser dimensionParser = new DimensionParser();
	static final QuadDimensionParser quadDimensionParser = new QuadDimensionParser();
	static final EnumParser<LineStyle> lineStyleParser = new EnumParser<>(LineStyle.values());
	
	public CSSParser() {
		super(StyleSheet::new);
	}
	
	@Override
	protected boolean parse() {
		while (!endOfInput()) {
			skipWhitespace();
			if (endOfInput())
				break;
			
			// Read selector
			Selector selector = parseSelector();
			if (selector == null)
				break;
			
			// Read properties
			while (!endOfInput() && getChar() != '}') {
				skipWhitespace();
				if (endOfInput() || getChar() == '}') {
					break;
				}
				
				// Read property name
				String propertyName = parsePropertyName();
				if (propertyName == null)
					break;
				StyledPropertyKey<?> propertyKey = StyledPropertyKey.parse(propertyName);
				moveCursor();
				
				// Read property value
				parsePropertyValue(selector, propertyName, propertyKey);
				
				skipIfChar(';');
			}
			
			// Skip "}"
			skipIfChar('}');
		}
		
		return succeed();
	}
	
	private Selector parseSelector() {
		int start = getCursor();
		skipUntilChar('{');
		if (endOfInput()) {
			return null;
		}
		
		if (selectorParser.parse(getInput().substring(start, getCursor()).trim())) {
			moveCursor();
			return selectorParser.getResult();
		} else {
			return null;
		}
	}
	
	private String parsePropertyName() {
		int start = getCursor();
		skipUntilChar(':');
		if (endOfInput() || getChar() == '}') {
			return null;
		}
		return getInput().substring(start, getCursor()).trim();
	}
	
	private <T> void parsePropertyValue(Selector selector, String propertyName, StyledPropertyKey<T> propertyKey) {
		int start = getCursor();
		skipUntilAnyChar(';', '}');
		String input = getInput().substring(start, getCursor()).trim();
		
		if (selector == null) {
			return;
		}
		
		// Transition
		if (propertyName.equalsIgnoreCase("transition")) {
			parseTransitionProperty(input, selector);
			return;
		}
		
		// Property key
		if (propertyKey != null) {
			try {
				T value = propertyKey.parseValue(input);
				intermediate.addRule(selector, propertyKey, value);
			} catch (Exception ignored) {}
			return;
		}
		
		// Property shorthand
		StyledPropertyShorthand shorthand = StyledPropertyShorthand.parse(propertyName);
		if (shorthand != null) {
			parseShorthand(shorthand, input, selector);
			return;
		}
		
		// Property longhand
		StyledPropertyLonghand<?, ?> longhand = StyledPropertyLonghand.parse(propertyName);
		if (longhand != null) {
			parseLonghand(longhand, input, selector);
		}
	}
	
	private void parseTransitionProperty(String input, Selector selector) {
		for (String transitionValue : splitTopLevel(input, ',')) {
			String[] parts = transitionValue.trim().split("\\s+", 2);
			
			if (parts.length == 2 && animationCurveParser.parse(parts[1])) {
				AnimationCurve curve = animationCurveParser.getResult();
				
				if (curve != null) {
					StyledPropertyKey<?> key = StyledPropertyKey.parse(parts[0]);
					if (key != null) {
						intermediate.addTransition(selector, key, curve);
					} else {
						StyledPropertyShorthand shorthand = StyledPropertyShorthand.parse(parts[0]);
						if (shorthand != null) {
							for (StyledPropertyKey<?> shorthandKey : shorthand.getKeys()) {
								intermediate.addTransition(selector, shorthandKey, curve);
							}
						} else {
							StyledPropertyLonghand<?, ?> longhand = StyledPropertyLonghand.parse(parts[0]);
							if (longhand != null) {
								intermediate.addTransition(selector, longhand.getKey(), curve);
							}
						}
					}
				}
			}
		}
	}
	
	public void parseShorthand(StyledPropertyShorthand shorthand, String input, Selector selector) {
		List<String> tokens = StringUtils.tokenize(input);
		StyledPropertyKey<?>[] keys = shorthand.getKeys();
		
		if (tokens.isEmpty() || (tokens.size() > keys.length && shorthand.isHeterogeneous())) {
			return;
		}
		
		ShorthandAssignment<?>[] assignments = new ShorthandAssignment<?>[keys.length];
		
		if (shorthand.isHeterogeneous()) {
			for (String token : tokens) {
				boolean matched = false;
				
				for (int i = 0; i < keys.length; i++) {
					if (assignments[i] == null) {
						ShorthandAssignment<?> assignment = ShorthandAssignment.parse(keys[i], token);
						if (assignment != null) {
							assignments[i] = assignment;
							matched = true;
							break;
						}
					}
				}
				
				if (!matched) {
					return;
				}
			}
		} else {
			for (int i = 0; i < keys.length; i++) {
				assignments[i] = ShorthandAssignment.parse(keys[i], WrapMode.REPEAT.getElement(i, tokens));
				if (assignments[i] == null) {
					return;
				}
			}
		}
		
		for (ShorthandAssignment<?> assignment : assignments) {
			if (assignment != null) {
				assignment.apply(intermediate, selector);
			}
		}
	}
	
	public <P, T> void parseLonghand(StyledPropertyLonghand<P, T> longhand, String input, Selector selector) {
		try {
			P value = longhand.parseValue(input);
			if (value != null) {
				intermediate.addPartialRule(selector, longhand, value);
			}
		} catch (Exception ignored) {}
	}
	
	private static List<String> splitTopLevel(String input, char delimiter) {
		List<String> parts = new ArrayList<>(2);
		int depth = 0, start = 0;
		
		for (int i = 0; i < input.length(); i++) {
			char character = input.charAt(i);
			if (character == '(') {
				depth++;
			} else if (character == ')') {
				depth--;
			} else if (character == delimiter && depth == 0) {
				parts.add(input.substring(start, i));
				start = i + 1;
			}
		}
		
		parts.add(input.substring(start));
		
		return parts;
	}
	
	@Override
	protected String preprocessInput(String input) {
		return super.preprocessInput(input.replaceAll("(?s)/\\*.*?\\*/", ""));
	}
	
	private record ShorthandAssignment<T>(StyledPropertyKey<T> key, T value) {
		
		private void apply(StyleSheet sheet, Selector selector) {
			sheet.addRule(selector, key, value);
		}
		
		private static <T> ShorthandAssignment<T> parse(StyledPropertyKey<T> key, String token) {
			try {
				T value = key.parseValue(token);
				return value != null ? new ShorthandAssignment<>(key, value) : null;
			} catch (Exception e) {
				return null;
			}
		}
		
	}
	
}
