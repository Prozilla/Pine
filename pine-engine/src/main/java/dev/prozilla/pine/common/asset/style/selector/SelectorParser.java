package dev.prozilla.pine.common.asset.style.selector;

import dev.prozilla.pine.common.util.StringUtils;
import dev.prozilla.pine.common.util.parser.SequentialParser;

import java.util.ArrayList;
import java.util.List;

public class SelectorParser extends SequentialParser<Selector> {
	
	@Override
	public boolean parse(String input) {
		setInput(input.trim());
		Selector current = null;
		char combinator = 0;
		List<Selector> parts = new ArrayList<>();
		
		while (!endOfInput()) {
			char c = getChar();
			
			if (c == '*') {
				parts.add(Selector.UNIVERSAL);
				moveCursor();
			} else if (c == '.') {
				moveCursor();
				String className = readWhile(SelectorParser::isValidNameChar);
				if (className.isEmpty()) {
					return fail("Invalid class selector");
				}
				parts.add(new ClassSelector(className));
			} else if (c == '#') {
				moveCursor(); // skip '#'
				String id = readWhile(SelectorParser::isValidNameChar);
				if (id.isEmpty()) {
					return fail("Invalid id selector");
				}
				parts.add(new IdSelector(id));
			} else if (c == '>') {
				current = createCompoundSelector(current, combinator, parts);
				if (current == null) {
					return fail(UNEXPECTED_END_OF_INPUT_ERROR);
				}
				combinator = '>';
				moveCursor();
				skipWhitespace();
			} else if (c == ':') {
				if (startsWith(":not(")) {
					moveCursor(5);
					int end = StringUtils.findClosingParenthesis(getInput(), getCursor() - 1);
					if (end == -1) {
						return fail("Unmatched :not()");
					}
					String inner = getInput().substring(getCursor(), end);
					if (parseRecursively(inner)) {
						parts.add(new NotSelector(getResult()));
						setCursor(end + 1);
					} else {
						return fail(getError());
					}
				} else {
					moveCursor(); // skip ':'
					if (!endOfInput() && getChar() == ':') {
						moveCursor();
						String pseudoElement = readWhile(SelectorParser::isValidNameChar);
						if (pseudoElement.isEmpty()) {
							return fail("Invalid pseudo element selector");
						}
						parts.add(new PseudoElementSelector(pseudoElement));
					} else {
						String modifier = readWhile(SelectorParser::isValidNameChar);
						if (modifier.isEmpty()) {
							return fail("Invalid modifier selector");
						}
						if (modifier.equals("root")) {
							parts.add(Selector.ROOT);
						} else {
							parts.add(new ModifierSelector(modifier));
						}
					}
				}
			} else if (c == ',') {
				if (combinator != 0 && parts.isEmpty()) {
					return fail(UNEXPECTED_END_OF_INPUT_ERROR);
				}
				Selector previousSelector = createCompoundSelector(current, combinator, parts);
				if (previousSelector == null) {
					return fail(UNEXPECTED_END_OF_INPUT_ERROR);
				}
				moveCursor();
				if (parseRecursively(getRemainingInput())) {
					Selector nextSelector = getResult();
					return succeed(nextSelector.or(previousSelector));
				} else {
					return fail(getError());
				}
			} else if (Character.isWhitespace(c)) {
				skipWhitespace();
				if (!endOfInput() && getChar() != '>' && getChar() != ',' && !parts.isEmpty()) {
					current = createCompoundSelector(current, combinator, parts);
					combinator = ' ';
				}
			} else if (isValidNameChar(c)) {
				// Type selector
				String typeName = readWhile(SelectorParser::isValidNameChar);
				parts.add(new TypeSelector(typeName));
			} else {
				// Skip meaningless characters
				moveCursor();
			}
		}
		
		if (combinator != 0 && parts.isEmpty()) {
			return fail(UNEXPECTED_END_OF_INPUT_ERROR);
		}
		
		Selector result = createCompoundSelector(current, combinator, parts);
		if (result == null) {
			return fail(UNEXPECTED_END_OF_INPUT_ERROR);
		} else {
			return succeed(result);
		}
	}
	
	private static Selector createCompoundSelector(Selector current, char combinator, List<Selector> parts) {
		if (parts.isEmpty()) {
			return current;
		}
		
		Selector compound = createSelector(parts);
		parts.clear();
		
		if (current == null) {
			return compound;
		} else if (combinator == '>') {
			return new ChildSelector(current, compound);
		} else {
			return new DescendantSelector(current, compound);
		}
	}
	
	private static Selector createSelector(List<Selector> parts) {
		if (parts.isEmpty()) {
			return null;
		} else if (parts.size() == 1) {
			return parts.getFirst();
		} else {
			return new CompoundSelector(parts.toArray(new Selector[0]));
		}
	}
	
	private static boolean isValidNameChar(char character) {
		return Character.isLetterOrDigit(character) || character == '-' || character == '_';
	}
	
}
