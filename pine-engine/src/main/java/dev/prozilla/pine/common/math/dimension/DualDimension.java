package dev.prozilla.pine.common.math.dimension;

import dev.prozilla.pine.common.Cloneable;
import dev.prozilla.pine.common.Printable;
import dev.prozilla.pine.common.math.vector.Vector2f;
import dev.prozilla.pine.common.util.checks.Checks;
import dev.prozilla.pine.core.component.ui.Node;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Represents a pair of dimensions (X and Y) for a UI element. Each dimension is defined using a {@link DimensionBase}.
 * @see Dimension
 */
public class DualDimension implements Printable, Cloneable<DualDimension> {
	
	public DimensionBase x;
	public DimensionBase y;
	
	public static final int DEFAULT_VALUE = 0;
	
	/**
	 * Creates a default pair of dimensions with all values set to 0 pixels.
	 */
	public DualDimension() {
		this(DEFAULT_VALUE);
	}
	
	/**
	 * Creates a pair of dimensions with two equal values based on a string.
	 */
	public DualDimension(String xy) {
		this(new DimensionParser().read(xy));
	}
	
	/**
	 * Creates a pair of dimensions with two equal values, in pixels.
	 */
	public DualDimension(int xy) {
		this(new Dimension(xy));
	}
	
	/**
	 * Creates a pair of dimensions with two equal values.
	 */
	public DualDimension(DimensionBase xy) {
		this(xy, xy);
	}
	
	/**
	 * Creates a pair of dimensions based on two strings.
	 */
	public DualDimension(String x, String y) {
		this(new DimensionParser().read(x), new DimensionParser().read(y));
	}
	
	/**
	 * Creates a pair of dimensions.
	 * @param x Value of x dimension, in pixels
	 * @param y Value of y dimension, in pixels
	 */
	public DualDimension(int x, int y) {
		this(new Dimension(x), new Dimension(y));
	}
	
	/**
	 * Creates a pair of dimensions
	 */
	public DualDimension(DimensionBase x, DimensionBase y) {
		this.x = x;
		this.y = y;
	}
	
	public DimensionBase getX() {
		return x;
	}
	
	public DimensionBase getY() {
		return y;
	}
	
	public DualDimension reset() {
		return set(DEFAULT_VALUE);
	}
	
	public DualDimension set(String xy) {
		DimensionParser parser = new DimensionParser();
		return set(parser.read(xy));
	}
	
	public DualDimension set(int xy) {
		return set(new Dimension(xy));
	}
	
	public DualDimension set(DimensionBase xy) {
		return set(xy, xy);
	}
	
	public DualDimension set(String x, String y) {
		DimensionParser parser = new DimensionParser();
		return set(parser.read(x), parser.read(y));
	}
	
	public DualDimension set(int x, int y) {
		return set(new Dimension(x), new Dimension(y));
	}
	
	public DualDimension set(DimensionBase x, DimensionBase y) {
		setX(x);
		setY(y);
		return this;
	}
	
	public DualDimension setX(DimensionBase x) {
		Checks.isNotNull(x, "x");
		if (!x.equals(this.x)) {
			this.x = x;
		}
		return this;
	}
	
	public DualDimension setY(DimensionBase y) {
		Checks.isNotNull(y, "y");
		if (!y.equals(this.y)) {
			this.y = y;
		}
		return this;
	}
	
	public Vector2f compute(Node element) {
		return new Vector2f(computeX(element), computeY(element));
	}
	
	/**
	 * Computes the X-dimension for a given element.
	 */
	public float computeX(Node element) {
		return x.compute(element, true);
	}
	
	/**
	 * Computes the Y-dimension for a given element.
	 */
	public float computeY(Node element) {
		return y.compute(element, false);
	}
	
	/**
	 * Checks whether this pair of dimensions computes to <code>0</code> for a given element.
	 */
	public boolean isZero(Node element) {
		return computeX(element) == 0 || computeY(element) == 0;
	}
	
	@Override
	public DualDimension clone() {
		return new DualDimension(x.clone(), y.clone());
	}
	
	@Override
	public boolean equals(Object object) {
		return object == this || (object instanceof DualDimension dualDimension && equals(dualDimension));
	}
	
	@Override
	public boolean equals(DualDimension dualDimension) {
		return dualDimension != null && Objects.equals(dualDimension.x, this.x) && Objects.equals(dualDimension.y, this.y);
	}
	
	@Override
	public int hashCode() {
		return Objects.hash(x, y);
	}
	
	/**
	 * Creates a pair of dimensions with all values set to <code>0</code>.
	 */
	public static DualDimension zero() {
		return new DualDimension(0);
	}
	
	public static DualDimension auto() {
		return new DualDimension(Dimension.auto());
	}
	
	/**
	 * Creates a pair of dimensions based on the viewport width and height.
	 */
	public static DualDimension fullscreen() {
		return new DualDimension(Dimension.viewportWidth(), Dimension.viewportHeight());
	}
	
	public static DualDimension parentSize() {
		return new DualDimension(Dimension.parentSize(), Dimension.parentSize());
	}
	
	public static DualDimension parentWidth() {
		return new DualDimension(Dimension.parentSize(), Dimension.auto());
	}
	
	public static DualDimension parentHeight() {
		return new DualDimension(Dimension.auto(), Dimension.parentSize());
	}
	
	@Override
	public @NotNull String toString() {
		return String.format("%s %s", x, y);
	}
}
