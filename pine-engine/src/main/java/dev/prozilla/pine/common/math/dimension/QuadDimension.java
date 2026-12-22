package dev.prozilla.pine.common.math.dimension;

import dev.prozilla.pine.common.util.checks.Checks;
import dev.prozilla.pine.core.component.ui.Node;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Represents four dimensions (X, Y, Z and W) for a UI element. Each dimension is defined using a {@link DimensionBase}.
 * @see Dimension
 */
public class QuadDimension extends DualDimension {
	
	public DimensionBase z;
	public DimensionBase w;
	
	/**
	 * Creates four default dimensions with all values set to 0 pixels.
	 */
	public QuadDimension() {
		this(DEFAULT_VALUE);
	}
	
	public QuadDimension(int xyzw) {
		this(new Dimension(xyzw));
	}
	
	/**
	 * Creates four dimensions with equal values.
	 */
	public QuadDimension(DimensionBase xyzw) {
		this(xyzw, xyzw);
	}
	
	public QuadDimension(int xz, int yw) {
		this(new Dimension(xz), new Dimension(yw));
	}
	
	/**
	 * Creates four dimensions with two pairs of equal values.
	 * The X- and Z-dimensions and the Y- and W-dimensions will respectively be assigned equal values.
	 */
	public QuadDimension(DimensionBase xz, DimensionBase yw) {
		this(xz, yw, xz, yw);
	}
	
	public QuadDimension(int x, int y, int z, int w) {
		this(new Dimension(x), new Dimension(y), new Dimension(z), new Dimension(w));
	}
	
	public QuadDimension(DimensionBase x, DimensionBase y, DimensionBase z, DimensionBase w) {
		super(x, y);
		this.z = z;
		this.w = w;
	}
	
	public DimensionBase getZ() {
		return z;
	}
	
	public DimensionBase getW() {
		return w;
	}
	
	@Override
	public QuadDimension set(int xyzw) {
		return set(new Dimension(xyzw));
	}
	
	@Override
	public QuadDimension set(DimensionBase xyzw) {
		return set(xyzw, xyzw);
	}
	
	@Override
	public QuadDimension set(int xz, int yw) {
		return set(new Dimension(xz), new Dimension(yw));
	}
	
	@Override
	public QuadDimension set(DimensionBase xz, DimensionBase yw) {
		return set(xz, yw, xz, yw);
	}
	
	public QuadDimension set(int x, int y, int z, int w) {
		return set(new Dimension(x), new Dimension(y), new Dimension(z), new Dimension(w));
	}
	
	public QuadDimension set(DimensionBase x, DimensionBase y, DimensionBase z, DimensionBase w) {
		setX(x);
		setY(y);
		setZ(z);
		setW(w);
		return this;
	}
	
	@Override
	public QuadDimension setX(DimensionBase x) {
		super.setX(x);
		return this;
	}
	
	@Override
	public QuadDimension setY(DimensionBase y) {
		super.setY(y);
		return this;
	}
	
	public QuadDimension setZ(DimensionBase z) {
		Checks.isNotNull(z, "z");
		if (!z.equals(this.z)) {
			this.z = z;
		}
		return this;
	}
	
	public QuadDimension setW(DimensionBase w) {
		Checks.isNotNull(w, "w");
		if (!w.equals(this.w)) {
			this.w = w;
		}
		return this;
	}
	
	/**
	 * Computes the Z-dimension for a given element.
	 */
	public float computeZ(Node element) {
		return z.compute(element, true);
	}
	
	/**
	 * Computes the W-dimension for a given element.
	 */
	public float computeW(Node element) {
		return w.compute(element, false);
	}
	
	/**
	 * Computes the sum of the X- and Z-dimensions for a given element.
	 */
	public float computeXZ(Node element) {
		return computeX(element) + computeZ(element);
	}
	
	/**
	 * Computes the sum of the Y- and W-dimensions for a given element.
	 */
	public float computeYW(Node element) {
		return computeY(element) + computeW(element);
	}
	
	@Override
	public boolean isZero(Node element) {
		return super.isZero(element) || computeZ(element) == 0 || computeW(element) == 0;
	}
	
	@Override
	public QuadDimension clone() {
		return new QuadDimension(x.clone(), y.clone(), z.clone(), w.clone());
	}
	
	@Override
	public boolean equals(Object object) {
		return object == this || (object instanceof QuadDimension quadDimension && equals(quadDimension));
	}
	
	@Override
	public boolean equals(DualDimension dualDimension) {
		return dualDimension == this || (dualDimension instanceof QuadDimension quadDimension && equals(quadDimension));
	}
	
	public boolean equals(QuadDimension quadDimension) {
		return quadDimension != null && Objects.equals(quadDimension.x, this.x) && Objects.equals(quadDimension.y, this.y)
			&& Objects.equals(quadDimension.z, this.z) && Objects.equals(quadDimension.w, this.w);
	}
	
	@Override
	public int hashCode() {
		return Objects.hash(x, y, z, w);
	}
	
	@Override
	public @NotNull String toString() {
		return String.format("%s %s %s %s", y, z, w, x);
	}
	
	public static QuadDimension zero() {
		return new QuadDimension(0);
	}
	
	public static QuadDimension auto() {
		return new QuadDimension(Dimension.auto());
	}
	
	public static QuadDimension top() {
		return top(Dimension.zero());
	}
	
	public static QuadDimension top(DimensionBase inset) {
		return new QuadDimension(Dimension.auto(), inset, Dimension.auto(), Dimension.auto());
	}
	
	public static QuadDimension bottom() {
		return bottom(Dimension.zero());
	}
	
	public static QuadDimension bottom(DimensionBase inset) {
		return new QuadDimension(Dimension.auto(), Dimension.auto(), Dimension.auto(), inset);
	}
	
	public static QuadDimension left() {
		return left(Dimension.zero());
	}
	
	public static QuadDimension left(DimensionBase inset) {
		return new QuadDimension(inset, Dimension.auto(), Dimension.auto(), Dimension.auto());
	}
	
	public static QuadDimension right() {
		return right(Dimension.zero());
	}
	
	public static QuadDimension right(DimensionBase inset) {
		return new QuadDimension(Dimension.auto(), Dimension.auto(), inset, Dimension.auto());
	}
	
	public static QuadDimension topLeft() {
		return topLeft(Dimension.zero());
	}
	
	public static QuadDimension topLeft(DimensionBase inset) {
		return topLeft(inset, inset);
	}
	
	public static QuadDimension topLeft(DimensionBase top, DimensionBase left) {
		return new QuadDimension(left, top, Dimension.auto(), Dimension.auto());
	}
	
	public static QuadDimension topRight() {
		return topRight(Dimension.zero());
	}
	
	public static QuadDimension topRight(DimensionBase inset) {
		return topRight(inset, inset);
	}
	
	public static QuadDimension topRight(DimensionBase top, DimensionBase right) {
		return new QuadDimension(Dimension.auto(), top, right, Dimension.auto());
	}
	
	public static QuadDimension bottomLeft() {
		return bottomLeft(Dimension.zero());
	}
	
	public static QuadDimension bottomLeft(DimensionBase inset) {
		return bottomLeft(inset, inset);
	}
	
	public static QuadDimension bottomLeft(DimensionBase bottom, DimensionBase left) {
		return new QuadDimension(left, Dimension.auto(), Dimension.auto(), bottom);
	}
	
	public static QuadDimension bottomRight() {
		return bottomRight(Dimension.zero());
	}
	
	public static QuadDimension bottomRight(DimensionBase inset) {
		return bottomRight(inset, inset);
	}
	
	public static QuadDimension bottomRight(DimensionBase bottom, DimensionBase right) {
		return new QuadDimension(Dimension.auto(), Dimension.auto(), right, bottom);
	}
	
}
