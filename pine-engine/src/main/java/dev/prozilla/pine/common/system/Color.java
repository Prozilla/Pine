package dev.prozilla.pine.common.system;

import dev.prozilla.pine.common.Printable;
import dev.prozilla.pine.common.Transferable;
import dev.prozilla.pine.common.math.MathUtils;
import dev.prozilla.pine.common.math.vector.Vector3f;
import dev.prozilla.pine.common.math.vector.Vector4f;
import dev.prozilla.pine.common.util.checks.Checks;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Represents an RGBA color.
 */
public class Color implements Printable, Transferable<Color> {
	
	/** This value specifies the red component. */
	private float red;
	
	/** This value specifies the green component. */
	private float green;
	
	/** This value specifies the blue component. */
	private float blue;
	
	/** This value specifies the transparency. */
	private float alpha;
	
	/** The default color is black. */
	public Color() {
		this(0f, 0f, 0f);
	}
	
	/**
	 * Creates an RGB-Color with an alpha value of 1.
	 * @param red The red component. Range from 0f to 1f.
	 * @param green The green component. Range from 0f to 1f.
	 * @param blue The blue component. Range from 0f to 1f.
	 */
	public Color(float red, float green, float blue) {
		this(red, green, blue, 1f);
	}
	
	/**
	 * Creates an RGBA-Color.
	 * @param red The red component. Range from 0f to 1f.
	 * @param green The green component. Range from 0f to 1f.
	 * @param blue The blue component. Range from 0f to 1f.
	 * @param alpha The transparency. Range from 0f to 1f.
	 */
	public Color(float red, float green, float blue, float alpha) {
		set(red, green, blue);
		setAlpha(alpha);
	}
	
	@Override
	public void transmit(Color target) {
		Checks.isNotNull(target, "target");
		target.set(getRed(), getGreen(), getBlue(), getAlpha());
	}
	
	public Color set(Color color) {
		set(color.getRed(), color.getGreen(), color.getBlue());
		return this;
	}
	
	public Color set(float red, float green, float blue, float alpha) {
		set(red, green, blue);
		setAlpha(alpha);
		return this;
	}
	
	public Color set(float red, float green, float blue) {
		setRed(red);
		setGreen(green);
		setBlue(blue);
		return this;
	}
	
	/**
	 * Returns the red component. Range from 0f to 1f.
	 * @return The red component.
	 */
	public float getRed() {
		return red;
	}
	
	/**
	 * Sets the red component.
	 * @param red The red component. Range from 0f to 1f.
	 */
	public Color setRed(float red) {
		this.red = MathUtils.clamp(red, 0f, 1f);
		return this;
	}
	
	/**
	 * Returns the green component. Range from 0f to 1f.
	 * @return The green component.
	 */
	public float getGreen() {
		return green;
	}
	
	/**
	 * Sets the green component.
	 * @param green The green component. Range from 0f to 1f.
	 */
	public Color setGreen(float green) {
		this.green = MathUtils.clamp(green, 0f, 1f);
		return this;
	}
	
	/**
	 * Returns the blue component. Range from 0f to 1f.
	 * @return The blue component.
	 */
	public float getBlue() {
		return blue;
	}
	
	/**
	 * Sets the blue component.
	 * @param blue The blue component. Range from 0f to 1f.
	 */
	public Color setBlue(float blue) {
		this.blue = MathUtils.clamp(blue, 0f, 1f);
		return this;
	}
	
	/**
	 * Returns the transparency. Range from 0f to 1f.
	 * @return The transparency.
	 */
	public float getAlpha() {
		return alpha;
	}
	
	/**
	 * Sets the transparency.
	 * @param alpha The transparency. Range from 0f to 1f.
	 */
	public Color setAlpha(float alpha) {
		this.alpha = MathUtils.clamp(alpha, 0f, 1f);
		return this;
	}
	
	public Color multiply(float scalar) {
		set(red * scalar, green * scalar, blue * scalar);
		setAlpha(alpha * scalar);
		return this;
	}
	
	/**
	 * Mixes half of this color with half of another color.
	 * @param color Color to mix with this color
	 */
	public Color mix(Color color) {
		return mix(color, 0.5f);
	}
	
	/**
	 * Mixes this color with another color based on a factor.
	 * @param color Color to mix with this color
	 * @param factor Mixing factor, Range from 0f to 1f.
	 */
	public Color mix(Color color, float factor) {
		Checks.isNotNull(color, "color");
		float antiFactor = 1 - factor;
		
		setRed(red * antiFactor + color.getRed() * factor);
		setGreen(green * antiFactor + color.getGreen() * factor);
		setBlue(blue * antiFactor + color.getBlue() * factor);
		setAlpha(alpha * antiFactor + color.getAlpha() * factor);
		
		return this;
	}
	
	/**
	 * Returns the color as a (x,y,z)-Vector.
	 * @return The color as vec3.
	 */
	@Contract("-> new")
	public Vector3f toVector3f() {
		return new Vector3f(red, green, blue);
	}
	
	/**
	 * Returns the color as a (x,y,z,w)-Vector.
	 * @return The color as vec4.
	 */
	@Contract("-> new")
	public Vector4f toVector4f() {
		return new Vector4f(red, green, blue, alpha);
	}
	
	@Contract("-> new")
	public Colour toColour() {
		return new Colour(red, green, blue, alpha);
	}
	
	@Override
	public Color self() {
		return this;
	}
	
	@Override
	public boolean equals(Object object) {
		return this == object || (object instanceof Color color && equals(color));
	}
	
	/**
	 * Checks if two colors are equal.
	 * Two colors are equal if they share the same R, G, B and A values.
	 * @param color Color to compare with
	 */
	@Override
	public boolean equals(Color color) {
		return color != null && color.getRed() == red && color.getGreen() == green && color.getBlue() == blue && color.getAlpha() == alpha;
	}
	
	@Override
	public int hashCode() {
		return Objects.hash(red, green, blue, alpha);
	}
	
	@Override
	public Color clone() {
		return new Color(red, green, blue, alpha);
	}
	
	@Override
	public @NotNull String toString() {
		if (alpha != 1) {
			return String.format("rgba(%s, %s, %s, %s)", red, green, blue, alpha);
		} else {
			return String.format("rgb(%s, %s, %s)", red, green, blue);
		}
	}
	
	public static Color hsla(float hue, float saturation, float lightness, float alpha) {
		return hsl(hue, saturation, lightness).setAlpha(alpha);
	}
	
	/**
	 * Source: <a href="https://stackoverflow.com/a/9493060/17069783">HSL to RGB color conversion</a>
	 */
	public static Color hsl(float hue, float saturation, float lightness) {
		hue %= 1f;
		if (hue < 0f) {
			hue += 1f;
		}
		saturation = MathUtils.clamp(saturation, 0f, 1f);
		lightness = MathUtils.clamp(lightness, 0f, 1f);
		
		float red, green, blue;
		
		if (saturation == 0) {
			red = green = blue = lightness;
		} else {
			float q = lightness < 0.5f ? lightness * (1f + saturation) : lightness + saturation - lightness * saturation;
			float p = 2f * lightness - q;
			red = hueToRGB(p, q, hue + 1f/3);
			green = hueToRGB(p, q, hue);
			blue = hueToRGB(p, q, hue - 1f/3);
		}
		
		return new Color(red, green, blue);
	}
	
	/**
	 * Source: <a href="https://stackoverflow.com/a/9493060/17069783">HSL to RGB color conversion</a>
	 */
	private static float hueToRGB(float p, float q, float t) {
		if (t < 0f) t += 1;
		if (t > 1f) t -= 1;
		if (t < 1f/6) return p + (q - p) * 6f * t;
		if (t < 1f/2) return q;
		if (t < 2f/3) return p + (q - p) * (2f/3 - t) * 6f;
		return p;
	}
	
	public static Color hex(String hex) throws NumberFormatException {
		Checks.isNotNull(hex, "hex");
		int offset = !hex.isEmpty() && hex.charAt(0) == '#' ? 1 : 0;
		int length = hex.length() - offset;
		if (length == 3 || length == 4) {
			int r = hexDigit(hex.charAt(offset));
			int g = hexDigit(hex.charAt(offset + 1));
			int b = hexDigit(hex.charAt(offset + 2));
			int a = length == 4 ? hexDigit(hex.charAt(offset + 3)) : 15;
			if ((r | g | b | a) < 0) {
				throw new NumberFormatException("Invalid hexadecimal character in color: " + hex);
			}
			return new Color(r / 15f, g / 15f, b / 15f, a / 15f);
		}
		if (length == 6 || length == 8) {
			int r1 = hexDigit(hex.charAt(offset));
			int r2 = hexDigit(hex.charAt(offset + 1));
			int g1 = hexDigit(hex.charAt(offset + 2));
			int g2 = hexDigit(hex.charAt(offset + 3));
			int b1 = hexDigit(hex.charAt(offset + 4));
			int b2 = hexDigit(hex.charAt(offset + 5));
			int a1 = length == 8 ? hexDigit(hex.charAt(offset + 6)) : 15;
			int a2 = length == 8 ? hexDigit(hex.charAt(offset + 7)) : 15;
			if ((r1 | r2 | g1 | g2 | b1 | b2 | a1 | a2) < 0) {
				throw new NumberFormatException("Invalid hexadecimal character in color: " + hex);
			}
			return new Color(((r1 << 4) | r2) / 255f, ((g1 << 4) | g2) / 255f, ((b1 << 4) | b2) / 255f, ((a1 << 4) | a2) / 255f);
		}
		throw new NumberFormatException("Invalid hexadecimal color length: " + hex);
	}
	
	private static int hexDigit(char c) {
		if (c >= '0' && c <= '9') {
			return c - '0';
		}
		if (c >= 'a' && c <= 'f') {
			return c - 'a' + 10;
		}
		if (c >= 'A' && c <= 'F') {
			return c - 'A' + 10;
		}
		return -1;
	}
	
	public static Color white() {
		return new Color(1f, 1f, 1f);
	}
	
	public static Color black() {
		return new Color(0f, 0f, 0f);
	}
	
	public static Color red() {
		return new Color(1f, 0f, 0f);
	}
	
	public static Color green() {
		return new Color(0f, 128 / 255f, 0f);
	}
	
	public static Color blue() {
		return new Color(0f, 0f, 1f);
	}
	
	public static Color transparent() {
		return new Color(1f, 1f, 1f, 0f);
	}
	
	public static Color aqua() {
		return new Color(0f, 1f, 1f);
	}
	
	public static Color cyan() {
		return new Color(0f, 1f, 1f);
	}
	
	public static Color darkBlue() {
		return new Color(0f, 0f, 139 / 255f);
	}
	
	public static Color darkCyan() {
		return new Color(0f, 139 / 255f, 139 / 255f);
	}
	
	public static Color darkGray() {
		return new Color(169 / 255f, 169 / 255f, 169 / 255f);
	}
	
	public static Color darkGreen() {
		return new Color(0f, 100 / 255f, 0f);
	}
	
	public static Color darkMagenta() {
		return new Color(139 / 255f, 0f, 139 / 255f);
	}
	
	public static Color darkOrange() {
		return new Color(1f, 140 / 255f, 0f);
	}
	
	public static Color darkRed() {
		return new Color(139 / 255f, 0f, 0f);
	}
	
	public static Color dimGray() {
		return new Color(105 / 255f, 105 / 255f, 105 / 255f);
	}
	
	public static Color gold() {
		return new Color(1f, 215 / 255f, 0f);
	}
	
	public static Color gray() {
		return new Color(128 / 255f, 128 / 255f, 128 / 255f);
	}
	
	public static Color lightBlue() {
		return new Color(173 / 255f, 216 / 255f, 230 / 255f);
	}
	
	public static Color lightCyan() {
		return new Color(224 / 255f, 1f, 1f);
	}
	
	public static Color lightGray() {
		return new Color(211 / 255f, 211 / 255f, 211 / 255f);
	}
	
	public static Color lightGreen() {
		return new Color(144 / 255f, 238 / 255f, 144 / 255f);
	}
	
	public static Color lightYellow() {
		return new Color(1f, 1f, 224 / 255f);
	}
	
	public static Color lime() {
		return new Color(0f, 1f, 0f);
	}
	
	public static Color magenta() {
		return new Color(1f, 0f, 1f);
	}
	
	public static Color maroon() {
		return new Color(128 / 255f, 0f, 0f);
	}
	
	public static Color mediumBlue() {
		return new Color(0f, 0f, 205 / 255f);
	}
	
	public static Color mintCream() {
		return new Color(245 / 255f, 1f, 250 / 255f);
	}
	
	public static Color navy() {
		return new Color(0f, 0f, 128 / 255f);
	}
	
	public static Color olive() {
		return new Color(128 / 255f, 128 / 255f, 0f);
	}
	
	public static Color orange() {
		return new Color(1f, 165 / 255f, 0f);
	}
	
	public static Color orangeRed() {
		return new Color(1f, 69 / 255f, 0f);
	}
	
	public static Color pink() {
		return new Color(1f, 192 / 255f, 203 / 255f);
	}
	
	public static Color purple() {
		return new Color(128 / 255f, 0f, 128 / 255f);
	}
	
	public static Color rebeccaPurple() {
		return new Color(102 / 255f, 51 / 255f, 153 / 255f);
	}
	
	public static Color silver() {
		return new Color(192 / 255f, 192 / 255f, 192 / 255f);
	}
	
	public static Color skyBlue() {
		return new Color(135 / 255f, 206 / 255f, 235 / 255f);
	}
	
	public static Color springGreen() {
		return new Color(0f, 1f, 127 / 255f);
	}
	
	public static Color teal() {
		return new Color(0f, 128 / 255f, 128 / 255f);
	}
	
	public static Color tomato() {
		return new Color(1f, 99 / 255f, 71 / 255f);
	}
	
	public static Color turquoise() {
		return new Color(64 / 255f, 224 / 255f, 208 / 255f);
	}
	
	public static Color violet() {
		return new Color(238 / 255f, 130 / 255f, 238 / 255f);
	}
	
	public static Color whiteSmoke() {
		return new Color(245 / 255f, 245 / 255f, 245 / 255f);
	}
	
	public static Color yellow() {
		return new Color(1f, 1f, 0f);
	}
	
}
