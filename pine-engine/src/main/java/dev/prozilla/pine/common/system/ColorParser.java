package dev.prozilla.pine.common.system;

import dev.prozilla.pine.common.util.StringUtils;
import dev.prozilla.pine.common.util.parser.SequentialParser;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

public class ColorParser extends SequentialParser<Color> {
	
	private static final Map<String, Color> colorNames;
	private static final Pattern COMMA_PATTERN = Pattern.compile("\\s*,\\s*");
	private static final Pattern WHITESPACE_PATTERN = Pattern.compile("\\s+");
	
	public static final String CLOSING_BRACKET_ERROR = "Missing closing bracket";
	public static final String INVALID_HEX_ERROR = "Invalid hexadecimal value";
	public static final String INVALID_NUMBER_ERROR = "Invalid numeric value";
	public static final String INVALID_ARGUMENTS_ERROR = "Invalid color arguments";
	
	static {
		colorNames = new HashMap<>(128);
		colorNames.put("white", Color.white());
		colorNames.put("black", Color.black());
		colorNames.put("red", Color.red());
		colorNames.put("green", Color.green());
		colorNames.put("blue", Color.blue());
		colorNames.put("transparent", Color.transparent());
		colorNames.put("aqua", Color.aqua());
		colorNames.put("cyan", Color.cyan());
		colorNames.put("darkblue", Color.darkBlue());
		colorNames.put("darkcyan", Color.darkCyan());
		colorNames.put("darkgray", Color.darkGray());
		colorNames.put("darkgrey", Color.darkGray());
		colorNames.put("darkgreen", Color.darkGreen());
		colorNames.put("darkmagenta", Color.darkMagenta());
		colorNames.put("darkorange", Color.darkOrange());
		colorNames.put("darkred", Color.darkRed());
		colorNames.put("dimgray", Color.dimGray());
		colorNames.put("dimgrey", Color.dimGray());
		colorNames.put("fuchsia", Color.magenta());
		colorNames.put("gold", Color.gold());
		colorNames.put("gray", Color.gray());
		colorNames.put("grey", Color.gray());
		colorNames.put("lightblue", Color.lightBlue());
		colorNames.put("lightcyan", Color.lightCyan());
		colorNames.put("lightgray", Color.lightGray());
		colorNames.put("lightgrey", Color.lightGray());
		colorNames.put("lightgreen", Color.lightGreen());
		colorNames.put("lightyellow", Color.lightYellow());
		colorNames.put("lime", Color.lime());
		colorNames.put("magenta", Color.magenta());
		colorNames.put("maroon", Color.maroon());
		colorNames.put("mediumblue", Color.mediumBlue());
		colorNames.put("mintcream", Color.mintCream());
		colorNames.put("navy", Color.navy());
		colorNames.put("olive", Color.olive());
		colorNames.put("orange", Color.orange());
		colorNames.put("orangered", Color.orangeRed());
		colorNames.put("pink", Color.pink());
		colorNames.put("purple", Color.purple());
		colorNames.put("rebeccapurple", Color.rebeccaPurple());
		colorNames.put("silver", Color.silver());
		colorNames.put("skyblue", Color.skyBlue());
		colorNames.put("springgreen", Color.springGreen());
		colorNames.put("teal", Color.teal());
		colorNames.put("tomato", Color.tomato());
		colorNames.put("turquoise", Color.turquoise());
		colorNames.put("violet", Color.violet());
		colorNames.put("whitesmoke", Color.whiteSmoke());
		colorNames.put("yellow", Color.yellow());
	}
	
	@Override
	public boolean parse(String input) {
		if (StringUtils.isBlank(input)) {
			return fail("Input must not be blank");
		}
		
		setInput(input);
		
		if (startsWith("#")) {
			return parseHex(getInput());
		}
		if (isMethodCall("rgb") || isMethodCall("rgba")) {
			return parseRGB();
		}
		if (isMethodCall("hsl") || isMethodCall("hsla")) {
			return parseHSL();
		}
		
		Color color = colorNames.get(getInput().toLowerCase());
		return color == null ? fail("Invalid color: " + getInput()) : succeed(color.clone());
	}
	
	private boolean parseHex(String input) {
		try {
			return succeed(Color.hex(input));
		} catch (NumberFormatException e) {
			return fail(INVALID_HEX_ERROR);
		}
	}
	
	private boolean parseRGB() {
		String[] args = readArguments();
		if (args == null) {
			return false;
		}
		
		try {
			boolean redPercent = args[0].endsWith("%");
			boolean greenPercent = args[1].endsWith("%");
			boolean bluePercent = args[2].endsWith("%");
			float red = parseNumber(redPercent ? args[0].substring(0, args[0].length() - 1) : args[0]);
			float green = parseNumber(greenPercent ? args[1].substring(0, args[1].length() - 1) : args[1]);
			float blue = parseNumber(bluePercent ? args[2].substring(0, args[2].length() - 1) : args[2]);
			float alpha = args.length == 4 ? parseAlpha(args[3]) : 1f;
			
			if (redPercent || greenPercent || bluePercent) {
				red = redPercent ? red / 100f : red / 255f;
				green = greenPercent ? green / 100f : green / 255f;
				blue = bluePercent ? blue / 100f : blue / 255f;
			} else if (red > 1f || green > 1f || blue > 1f) {
				red /= 255f;
				green /= 255f;
				blue /= 255f;
			}
			
			return succeed(new Color(red, green, blue, alpha));
		} catch (NumberFormatException e) {
			return fail(INVALID_NUMBER_ERROR);
		}
	}
	
	private boolean parseHSL() {
		String[] args = readArguments();
		if (args == null) {
			return false;
		}
		
		try {
			float hue = parseHue(args[0]);
			float saturation = parseNumber(args[1].endsWith("%") ? args[1].substring(0, args[1].length() - 1) : args[1]) / 100f;
			float lightness = parseNumber(args[2].endsWith("%") ? args[2].substring(0, args[2].length() - 1) : args[2]) / 100f;
			float alpha = args.length == 4 ? parseAlpha(args[3]) : 1f;
			return succeed(Color.hsla(hue, saturation, lightness, alpha));
		} catch (NumberFormatException e) {
			return fail(INVALID_NUMBER_ERROR);
		}
	}
	
	private String[] readArguments() {
		String inner = readBetweenParentheses();
		if (!isChar(')')) {
			fail(CLOSING_BRACKET_ERROR);
			return null;
		}
		moveCursor();
		if (!endOfInput()) {
			fail("Unexpected trailing characters");
			return null;
		}
		
		inner = inner.trim();
		if (inner.isEmpty()) {
			fail(INVALID_ARGUMENTS_ERROR);
			return null;
		}
		
		boolean hasComma = inner.indexOf(',') != -1;
		boolean hasSlash = inner.indexOf('/') != -1;
		if (hasComma && hasSlash) {
			fail(INVALID_ARGUMENTS_ERROR);
			return null;
		}
		
		String[] args;
		if (hasComma) {
			args = COMMA_PATTERN.split(inner, -1);
		} else if (hasSlash) {
			int slash = inner.indexOf('/');
			if (inner.indexOf('/', slash + 1) != -1) {
				fail(INVALID_ARGUMENTS_ERROR);
				return null;
			}
			String[] channels = WHITESPACE_PATTERN.split(inner.substring(0, slash).trim());
			String alpha = inner.substring(slash + 1).trim();
			if (channels.length != 3 || alpha.isEmpty()) {
				fail(INVALID_ARGUMENTS_ERROR);
				return null;
			}
			return new String[] { channels[0], channels[1], channels[2], alpha };
		} else {
			args = WHITESPACE_PATTERN.split(inner);
		}
		
		if (args.length != 3 && (!hasComma || args.length != 4)) {
			fail(INVALID_ARGUMENTS_ERROR);
			return null;
		}
		return args;
	}
	
	private static float parseNumber(String token) {
		float value = Float.parseFloat(token);
		if (!Float.isFinite(value)) {
			throw new NumberFormatException();
		}
		return value;
	}
	
	private static float parseAlpha(String token) {
		if (token.endsWith("%")) {
			return parseNumber(token.substring(0, token.length() - 1)) / 100f;
		}
		return parseNumber(token);
	}
	
	private static float parseHue(String token) {
		String lower = token.toLowerCase();
		if (lower.endsWith("turn")) {
			return parseNumber(lower.substring(0, lower.length() - 4));
		} else if (lower.endsWith("grad")) {
			return parseNumber(lower.substring(0, lower.length() - 4)) / 400f;
		} else if (lower.endsWith("rad")) {
			return (float)(parseNumber(lower.substring(0, lower.length() - 3)) / (2.0 * Math.PI));
		} else if (lower.endsWith("deg")) {
			return parseNumber(lower.substring(0, lower.length() - 3)) / 360f;
		}
		return parseNumber(lower) / 360f;
	}
	
}
