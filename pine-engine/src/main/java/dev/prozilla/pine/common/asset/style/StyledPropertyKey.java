package dev.prozilla.pine.common.asset.style;

import dev.prozilla.pine.common.math.dimension.DimensionBase;
import dev.prozilla.pine.common.math.dimension.QuadDimension;
import dev.prozilla.pine.common.math.vector.Alignment;
import dev.prozilla.pine.common.math.vector.Direction;
import dev.prozilla.pine.common.system.Color;
import dev.prozilla.pine.common.util.parser.EnumParser;
import dev.prozilla.pine.common.util.parser.Parser;
import dev.prozilla.pine.core.component.ui.LayoutNode;
import dev.prozilla.pine.core.component.ui.Node;
import dev.prozilla.pine.core.component.ui.style.LineStyle;
import dev.prozilla.pine.core.state.input.CursorType;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * A unique identifier for a styled property.
 */
public final class StyledPropertyKey<T> {
	
	private final String name;
	private final Parser<T> valueParser;
	
	private static final Map<String, StyledPropertyKey<?>> REGISTRY = new HashMap<>();
	
	public static final StyledPropertyKey<Color> COLOR = new StyledPropertyKey<>("color", CSSParser.colorParser);
	public static final StyledPropertyKey<Color> BACKGROUND_COLOR = new StyledPropertyKey<>("background-color", CSSParser.colorParser);
	public static final StyledPropertyKey<DimensionBase> WIDTH = new StyledPropertyKey<>("width", CSSParser.dimensionParser);
	public static final StyledPropertyKey<DimensionBase> HEIGHT = new StyledPropertyKey<>("height", CSSParser.dimensionParser);
	public static final StyledPropertyKey<QuadDimension> PADDING = new StyledPropertyKey<>("padding", CSSParser.quadDimensionParser);
	public static final StyledPropertyKey<QuadDimension> MARGIN = new StyledPropertyKey<>("margin", CSSParser.quadDimensionParser);
	public static final StyledPropertyKey<Node.Position> POSITION = new StyledPropertyKey<>("position", new EnumParser<>(Node.Position.values()));
	public static final StyledPropertyKey<QuadDimension> INSET = new StyledPropertyKey<>("inset", CSSParser.quadDimensionParser);
	public static final StyledPropertyKey<DimensionBase> GAP = new StyledPropertyKey<>("gap", CSSParser.dimensionParser);
	public static final StyledPropertyKey<Direction> DIRECTION = new StyledPropertyKey<>("flex-direction", new Parser<>() {
		@Override
		public boolean parse(String input) {
			Direction direction = switch (input) {
				case "row" -> Direction.RIGHT;
				case "row-reverse" -> Direction.LEFT;
				case "column" -> Direction.DOWN;
				case "column-reverse" -> Direction.UP;
				default -> Direction.parse(input);
			};
			
			if (direction == null) {
				return fail();
			}
			
			return succeed(direction);
		}
	});
	public static final StyledPropertyKey<Alignment> ALIGNMENT = new StyledPropertyKey<>("align-items", new Parser<>() {
		@Override
		public boolean parse(String input) {
			Alignment alignment = switch (input) {
				case "flex-start" -> Alignment.START;
				case "center" -> Alignment.CENTER;
				case "flex-end" -> Alignment.END;
				default -> Alignment.parse(input);
			};
			
			if (alignment == null) {
				return fail();
			}
			
			return succeed(alignment);
		}
	});
	public static final StyledPropertyKey<LayoutNode.Distribution> DISTRIBUTION = new StyledPropertyKey<>("justify-content", new Parser<>() {
		@Override
		public boolean parse(String input) {
			LayoutNode.Distribution distribution = switch (input) {
				case "flex-start" -> LayoutNode.Distribution.START;
				case "center" -> LayoutNode.Distribution.CENTER;
				case "flex-end" -> LayoutNode.Distribution.END;
				case "space-between" -> LayoutNode.Distribution.SPACE_BETWEEN;
				default -> LayoutNode.Distribution.parse(input);
			};
			
			if (distribution == null) {
				return fail();
			}
			
			return succeed(distribution);
		}
	});
	public static final StyledPropertyKey<CursorType> CURSOR = new StyledPropertyKey<>("cursor", new Parser<>() {
		@Override
		public boolean parse(String input) {
			CursorType cursor = switch (input) {
				case "default" -> CursorType.DEFAULT;
				case "pointer" -> CursorType.POINTER;
				case "text" -> CursorType.TEXT;
				case "crosshair" -> CursorType.CROSSHAIR;
				case "n-resize", "s-resize", "ns-resize" -> CursorType.RESIZE_VERTICAL;
				case "e-resize", "w-resize", "ew-resize" -> CursorType.RESIZE_HORIZONTAL;
				case "nesw-resize" -> CursorType.RESIZE_TOP_RIGHT_BOTTOM_LEFT;
				case "nwse-resize" -> CursorType.RESIZE_TOP_LEFT_BOTTOM_RIGHT;
				case "not-allowed", "no-drop" -> CursorType.NOT_ALLOWED;
				case "move", "all-scroll" -> CursorType.RESIZE_ALL;
				default -> null;
			};
			
			return cursor != null ? succeed(cursor) : fail();
		}
	});
	public static final StyledPropertyKey<DimensionBase> BORDER_WIDTH = new StyledPropertyKey<>("border-width", CSSParser.dimensionParser);
	public static final StyledPropertyKey<LineStyle> BORDER_STYLE = new StyledPropertyKey<>("border-style", CSSParser.lineStyleParser);
	public static final StyledPropertyKey<Color> BORDER_COLOR = new StyledPropertyKey<>("border-color", CSSParser.colorParser);
	public static final StyledPropertyKey<DimensionBase> OUTLINE_WIDTH = new StyledPropertyKey<>("outline-width", CSSParser.dimensionParser);
	public static final StyledPropertyKey<LineStyle> OUTLINE_STYLE = new StyledPropertyKey<>("outline-style", CSSParser.lineStyleParser);
	public static final StyledPropertyKey<Color> OUTLINE_COLOR = new StyledPropertyKey<>("outline-color", CSSParser.colorParser);
	public static final StyledPropertyKey<DimensionBase> OUTLINE_OFFSET = new StyledPropertyKey<>("outline-offset", CSSParser.dimensionParser);
	public static final StyledPropertyKey<DimensionBase> FONT_SIZE = new StyledPropertyKey<>("font-size", CSSParser.dimensionParser);
	public static final StyledPropertyKey<String> FONT_FAMILY = new StyledPropertyKey<>("font-family", Parser.STRING_PARSER);
	public static final StyledPropertyKey<Node.BoxSizing> BOX_SIZING = new StyledPropertyKey<>("box-sizing", new EnumParser<>(Node.BoxSizing.values()));
	
	private StyledPropertyKey(String name, Parser<T> valueParser) {
		this.name = name;
		this.valueParser = valueParser;
		REGISTRY.put(name, this);
	}
	
	@Override
	public String toString() {
		return name;
	}
	
	public T parseValue(String input) {
		return valueParser.read(input);
	}
	
	@Override
	public boolean equals(Object object) {
		return object == this || (object instanceof StyledPropertyKey<?> styledPropertyKey && equals(styledPropertyKey));
	}
	
	public boolean equals(StyledPropertyKey<?> styledPropertyKey) {
		return styledPropertyKey != null && Objects.equals(name, styledPropertyKey.name);
	}
	
	public static StyledPropertyKey<?> parse(String input) {
		return REGISTRY.get(input.toLowerCase());
	}
	
}
