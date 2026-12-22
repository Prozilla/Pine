package dev.prozilla.pine.common.math.vector;

import dev.prozilla.pine.common.util.ArrayUtils;
import dev.prozilla.pine.common.util.checks.Checks;

/**
 * Represents a 2-dimensional direction.
 */
public enum Direction {
	/** Direction towards the positive y-axis. */
	UP(0, 1, 90, "up") {
		@Override
		public Direction opposite() {
			return Direction.DOWN;
		}
		
		@Override
		public Direction rotateClockwise() {
			return Direction.RIGHT;
		}
		
		@Override
		public Direction rotateCounterclockwise() {
			return Direction.LEFT;
		}
	},
	/** Direction towards the negative y-axis. */
	DOWN(0, -1, 270, "down") {
		@Override
		public Direction opposite() {
			return Direction.UP;
		}
		
		@Override
		public Direction rotateClockwise() {
			return Direction.LEFT;
		}
		
		@Override
		public Direction rotateCounterclockwise() {
			return Direction.RIGHT;
		}
	},
	/** Direction towards the negative x-axis. */
	LEFT(-1, 0, 180, "left") {
		@Override
		public Direction opposite() {
			return Direction.RIGHT;
		}
		
		@Override
		public Direction rotateClockwise() {
			return Direction.UP;
		}
		
		@Override
		public Direction rotateCounterclockwise() {
			return Direction.DOWN;
		}
	},
	/** Direction towards the positive x-axis. */
	RIGHT(1, 0, 0, "right") {
		@Override
		public Direction opposite() {
			return Direction.LEFT;
		}
		
		@Override
		public Direction rotateClockwise() {
			return Direction.DOWN;
		}
		
		@Override
		public Direction rotateCounterclockwise() {
			return Direction.UP;
		}
	};
	
	public final int x;
	public final int y;
	public final float degrees;
	public final String string;
	
	public static final int COUNT = 4;
	
	Direction(int x, int y, float degrees, String string) {
		this.x = x;
		this.y = y;
		this.degrees = degrees;
		this.string = string;
	}
	
	/**
	 * @return {@code true} if this direction goes along the y-axis.
	 */
	public boolean isVertical() {
		return x == 0;
	}
	
	/**
	 * @return {@code true} if this direction goes along the x-axis.
	 */
	public boolean isHorizontal() {
		return y == 0;
	}
	
	/**
	 * @return The opposite direction.
	 */
	public abstract Direction opposite();
	
	/**
	 * @return The next direction in clockwise rotation.
	 */
	public abstract Direction rotateClockwise();
	
	/**
	 * @return The next direction in counterclockwise rotation.
	 */
	public abstract Direction rotateCounterclockwise();
	
	/**
	 * @return This direction as a vector with float precision.
	 */
	public Vector2f toFloatVector() {
		return new Vector2f(x, y);
	}
	
	/**
	 * @return This direction as a vector with integer precision.
	 */
	public Vector2i toIntVector() {
		return new Vector2i(x, y);
	}
	
	@Override
	public String toString() {
		return string;
	}
	
	public static Direction parse(String input) {
		return ArrayUtils.findByString(Direction.values(), input);
	}
	
	public static Direction fromIntVector(Vector2i vector) {
		return vector != null ? fromFloatVector(vector.x, vector.y) : null;
	}
	
	public static Direction fromFloatVector(Vector2f vector) {
		return vector != null ? fromFloatVector(vector.x, vector.y) : null;
	}
	
	public static Direction fromFloatVector(float x, float y) {
		float absX = Math.abs(x);
		if (absX == Math.abs(y)) {
			return null;
		} else if (y < absX && y > -absX) {
			return x > 0 ? Direction.RIGHT : Direction.LEFT;
		} else {
			return y > 0 ? Direction.UP : Direction.DOWN;
		}
	}
	
	public static Direction[] rotations(Direction start) {
		return rotations(start, 4);
	}
	
	public static Direction[] rotations(Direction start, int count) {
		return rotations(start, count, true);
	}
	
	public static Direction[] rotations(Direction start, boolean clockwise) {
		return rotations(start, 4, clockwise);
	}
	
	public static Direction[] rotations(Direction start, int count, boolean clockwise) {
		Checks.isNotNull(start, "start");
		
		Direction[] rotations = new Direction[Math.max(count, 1)];
		rotations[0] = start;
		
		for (int i = 1; i < count; i++) {
			rotations[i] = clockwise ? rotations[i - 1].rotateClockwise() : rotations[i - 1].rotateCounterclockwise();
		}
		return rotations;
	}
	
}
