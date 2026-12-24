package dev.prozilla.pine.common.asset.style;

import dev.prozilla.pine.common.Holdable;
import dev.prozilla.pine.common.Printable;
import dev.prozilla.pine.common.Transceivable;
import dev.prozilla.pine.common.asset.TextAsset;
import dev.prozilla.pine.common.asset.pool.AssetPools;
import dev.prozilla.pine.common.asset.style.selector.*;
import dev.prozilla.pine.common.asset.text.Font;
import dev.prozilla.pine.common.logging.Logger;
import dev.prozilla.pine.common.math.dimension.*;
import dev.prozilla.pine.common.math.vector.Alignment;
import dev.prozilla.pine.common.math.vector.Direction;
import dev.prozilla.pine.common.property.adaptive.AdaptiveColorProperty;
import dev.prozilla.pine.common.property.adaptive.AdaptiveIntProperty;
import dev.prozilla.pine.common.property.adaptive.AdaptiveObjectProperty;
import dev.prozilla.pine.common.property.adaptive.AdaptiveProperty;
import dev.prozilla.pine.common.property.animated.AnimationCurve;
import dev.prozilla.pine.common.property.style.*;
import dev.prozilla.pine.common.system.Color;
import dev.prozilla.pine.common.system.DirectoryWatcher;
import dev.prozilla.pine.common.util.checks.Checks;
import dev.prozilla.pine.core.component.ui.LayoutNode;
import dev.prozilla.pine.core.component.ui.Node;
import dev.prozilla.pine.core.component.ui.style.LineStyle;
import dev.prozilla.pine.core.state.input.CursorType;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.*;

/**
 * Manages style rules for different properties of nodes.
 */
// TODO: Return null instead of creating property if node has already defined a value for said property, so that
// prefabs can override default styles
public class StyleSheet implements Printable, TextAsset, Transceivable<StyleSheet> {
	
	private final Map<StyledPropertyKey<?>, Style<?, ?>> styles;
	private List<StyleSheet> sources;
	private final Map<String, Font> fontFamilies;
	
	public String path;
	
	private int holderCount;
	
	private static final Map<Key, StyleSheet> CACHE = new HashMap<>();
	
	public static final StyleSheet DEFAULT = new Default();
	public static final String DEFAULT_FONT_FAMILY = "default";
	
	public StyleSheet() {
		this(null);
	}
	
	public StyleSheet(String path) {
		this.path = path;
		
		styles = new HashMap<>();
		fontFamilies = new HashMap<>();
	}
	
	public <T> void addRule(Selector selector, StyledPropertyKey<T> key, T value) {
		addRule(key, new StyleRule<>(selector, value, isDefault()));
	}
	
	public <P, T> void addPartialRule(Selector selector, StyledPropertyLonghand<P, T> longhand, P partialValue) {
		StyledPropertyKey<T> key = longhand.getKey();
		StyleRule<T> rule = new PartialStyleRule<>(selector, longhand, partialValue, isDefault());
		addRule(key, rule);
	}
	
	protected <T> void addRule(StyledPropertyKey<T> key, StyleRule<T> rule) {
		Style<T, ?> style = getStyle(key, true);
		style.addRule(rule);
		invalidateCached(this);
	}
	
	public void addTransition(Selector selector, StyledPropertyKey<?> key, AnimationCurve value) {
		StyleRule<AnimationCurve> transitionRule = new StyleRule<>(selector, value, isDefault());
		Style<?, ?> style = getStyle(key, true);
		style.addTransitionRule(transitionRule);
		invalidateCached(this);
	}
	
	protected boolean isDefault() {
		return false;
	}
	
	public <T, A extends AdaptiveProperty<T, ?>> void setDefaultValue(StyledPropertyKey<T> key, A defaultValue) {
		Checks.isNotNull(defaultValue, "defaultValue");
		
		Style<T, A> style = getStyle(key, true, defaultValue.getClass());
		style.setDefaultValue(defaultValue);
		invalidateCached(this);
	}
	
	public void addFontFamily(String name, Font font) {
		Font previousFont = fontFamilies.put(name, font);
		Holdable.hold(font);
		Holdable.drop(previousFont);
	}
	
	public Font getFontFamily(String name) {
		return fontFamilies.get(name);
	}
	
	public boolean removeFontFamily(String name) {
		Font font = fontFamilies.remove(name);
		if (font != null) {
			font.drop();
			return true;
		}
		return false;
	}
	
	@Contract("_ -> new")
	public StyledColorProperty createColorProperty(Node node) {
		Color fallback = node.color != null ? node.color : Node.DEFAULT_COLOR.clone();
		return createStyledColorProperty(StyledPropertyKey.COLOR, node, fallback);
	}
	
	@Contract("_ -> new")
	public StyledColorProperty createBackgroundColorProperty(Node node) {
		Color fallback = node.backgroundColor != null ? node.backgroundColor : Node.DEFAULT_BACKGROUND_COLOR.clone();
		return createStyledColorProperty(StyledPropertyKey.BACKGROUND_COLOR, node, fallback);
	}
	
	@Contract("_ -> new")
	public StyledDimensionProperty createWidthProperty(Node node) {
		DimensionBase fallback = node.size != null && node.size.x != null ? node.size.x : Dimension.auto();
		return createStyledDimensionProperty(StyledPropertyKey.WIDTH, node, fallback);
	}
	
	@Contract("_ -> new")
	public StyledDimensionProperty createHeightProperty(Node node) {
		DimensionBase fallback = node.size != null && node.size.y != null ? node.size.y : Dimension.auto();
		return createStyledDimensionProperty(StyledPropertyKey.HEIGHT, node, fallback);
	}
	
	@Contract("_ -> new")
	public StyledQuadDimensionProperty createPaddingProperty(Node node) {
		QuadDimension fallback = node.padding != null ? node.padding : QuadDimension.zero();
		return createStyledQuadDimensionProperty(StyledPropertyKey.PADDING, node, fallback);
	}
	
	@Contract("_ -> new")
	public StyledQuadDimensionProperty createMarginProperty(Node node) {
		QuadDimension fallback = node.margin != null ? node.margin : QuadDimension.zero();
		return createStyledQuadDimensionProperty(StyledPropertyKey.MARGIN, node, fallback);
	}
	
	@Contract("_ -> new")
	public StyledPositionProperty createPositionProperty(Node node) {
		Node.Position fallback = node.position != null ? node.position : Node.DEFAULT_POSITION;
		return createStyledPositionProperty(StyledPropertyKey.POSITION, node, fallback);
	}
	
	@Contract("_ -> new")
	public StyledQuadDimensionProperty createInsetProperty(Node node) {
		QuadDimension fallback = node.inset != null ? node.inset : QuadDimension.auto();
		return createStyledQuadDimensionProperty(StyledPropertyKey.INSET, node, fallback);
	}
	
	@Contract("_ -> new")
	public StyledDimensionProperty createGapProperty(Node node) {
		return createStyledDimensionProperty(StyledPropertyKey.GAP, node, LayoutNode.DEFAULT_GAP.clone());
	}
	
	@Contract("_ -> new")
	public StyledDirectionProperty createDirectionProperty(Node node) {
		return createStyledDirectionProperty(StyledPropertyKey.DIRECTION, node, LayoutNode.DEFAULT_DIRECTION);
	}
	
	@Contract("_ -> new")
	public StyledAlignmentProperty createAlignmentProperty(Node node) {
		return createStyledAlignmentProperty(StyledPropertyKey.ALIGNMENT, node, LayoutNode.DEFAULT_ALIGNMENT);
	}
	
	@Contract("_ -> new")
	public StyledDistributionProperty createDistributionProperty(Node node) {
		return createStyledDistributionProperty(StyledPropertyKey.DISTRIBUTION, node, LayoutNode.DEFAULT_DISTRIBUTION);
	}
	
	@Contract("_ -> new")
	public StyledCursorProperty createCursorProperty(Node node) {
		CursorType fallback = node.cursor != null ? node.cursor : CursorType.DEFAULT;
		return createStyledCursorProperty(StyledPropertyKey.CURSOR, node, fallback);
	}
	
	@Contract("_ -> new")
	public StyledDimensionProperty createBorderWidthProperty(Node node) {
		DimensionBase fallback = node.borderWidth != null ? node.borderWidth : Dimension.zero();
		return createStyledDimensionProperty(StyledPropertyKey.BORDER_WIDTH, node, fallback);
	}
	
	@Contract("_ -> new")
	public StyledLineStyleProperty createBorderStyleProperty(Node node) {
		LineStyle fallback = node.borderStyle != null ? node.borderStyle : LineStyle.NONE;
		return createStyledLineStyleProperty(StyledPropertyKey.BORDER_STYLE, node, fallback);
	}
	
	@Contract("_ -> new")
	public StyledColorProperty createBorderColorProperty(Node node) {
		Color fallback = node.borderColor != null ? node.borderColor : Node.DEFAULT_BORDER_COLOR.clone();
		return createStyledColorProperty(StyledPropertyKey.BORDER_COLOR, node, fallback);
	}
	
	@Contract("_ -> new")
	public StyledDimensionProperty createOutlineWidthProperty(Node node) {
		DimensionBase fallback = node.outlineWidth != null ? node.outlineWidth : Dimension.zero();
		return createStyledDimensionProperty(StyledPropertyKey.OUTLINE_WIDTH, node, fallback);
	}
	
	@Contract("_ -> new")
	public StyledLineStyleProperty createOutlineStyleProperty(Node node) {
		LineStyle fallback = node.outlineStyle != null ? node.outlineStyle :  LineStyle.NONE;
		return createStyledLineStyleProperty(StyledPropertyKey.OUTLINE_STYLE, node, fallback);
	}
	
	@Contract("_ -> new")
	public StyledColorProperty createOutlineColorProperty(Node node) {
		Color fallback = node.outlineColor != null ? node.outlineColor : Node.DEFAULT_OUTLINE_COLOR.clone();
		return createStyledColorProperty(StyledPropertyKey.OUTLINE_COLOR, node, fallback);
	}
	
	@Contract("_ -> new")
	public StyledDimensionProperty createOutlineOffsetProperty(Node node) {
		DimensionBase fallback = node.outlineOffset != null ? node.outlineOffset : Dimension.zero();
		return createStyledDimensionProperty(StyledPropertyKey.OUTLINE_OFFSET, node, fallback);
	}
	
	@Contract("_ -> new")
	public StyledDimensionProperty createFontSizeProperty(Node node) {
		return createStyledDimensionProperty(StyledPropertyKey.FONT_SIZE, node, new Dimension(Font.DEFAULT_SIZE));
	}
	
	@Contract("_ -> new")
	public StyledStringProperty createFontFamilyProperty(Node node) {
		return createStyledStringProperty(StyledPropertyKey.FONT_FAMILY, node, DEFAULT_FONT_FAMILY);
	}
	
	@Contract("_ -> new")
	public StyledBoxSizingProperty createBoxSizingProperty(Node node) {
		Node.BoxSizing fallback = node.boxSizing != null ? node.boxSizing : Node.DEFAULT_BOX_SIZING;
		return createStyledBoxSizingProperty(StyledPropertyKey.BOX_SIZING, node, fallback);
	}
	
	protected StyledColorProperty createStyledColorProperty(StyledPropertyKey<Color> key, Node node, Color fallback) {
		return createStyledProperty(key, node, new AdaptiveColorProperty(fallback),  (Style.StyledPropertyFactory<Color, AdaptiveObjectProperty<Color>, StyledColorProperty>)StyledColorProperty::new);
	}
	
	protected StyledDimensionProperty createStyledDimensionProperty(StyledPropertyKey<DimensionBase> key, Node node, DimensionBase fallback) {
		return createStyledProperty(key, node, new AdaptiveObjectProperty<>(fallback),  (Style.StyledPropertyFactory<DimensionBase, AdaptiveObjectProperty<DimensionBase>, StyledDimensionProperty>)StyledDimensionProperty::new);
	}
	
	protected StyledDualDimensionProperty createStyledDualDimensionProperty(StyledPropertyKey<DualDimension> key, Node node, DualDimension fallback) {
		return createStyledProperty(key, node, new AdaptiveObjectProperty<>(fallback),  (Style.StyledPropertyFactory<DualDimension, AdaptiveObjectProperty<DualDimension>, StyledDualDimensionProperty>)StyledDualDimensionProperty::new);
	}
	
	protected StyledQuadDimensionProperty createStyledQuadDimensionProperty(StyledPropertyKey<QuadDimension> key, Node node, QuadDimension fallback) {
		return createStyledProperty(key, node, new AdaptiveObjectProperty<>(fallback),  (Style.StyledPropertyFactory<QuadDimension, AdaptiveObjectProperty<QuadDimension>, StyledQuadDimensionProperty>)StyledQuadDimensionProperty::new);
	}
	
	protected StyledPositionProperty createStyledPositionProperty(StyledPropertyKey<Node.Position> key, Node node, Node.Position fallback) {
		return createStyledProperty(key, node, new AdaptiveObjectProperty<>(fallback),  (Style.StyledPropertyFactory<Node.Position, AdaptiveObjectProperty<Node.Position>, StyledPositionProperty>)StyledPositionProperty::new);
	}
	
	protected StyledIntProperty createStyledIntProperty(StyledPropertyKey<Integer> key, Node node, int fallback) {
		return createStyledProperty(key, node, new AdaptiveIntProperty(fallback),  (Style.StyledPropertyFactory<Integer, AdaptiveIntProperty, StyledIntProperty>)StyledIntProperty::new);
	}
	
	protected StyledDirectionProperty createStyledDirectionProperty(StyledPropertyKey<Direction> key, Node node, Direction fallback) {
		return createStyledProperty(key, node, new AdaptiveObjectProperty<>(fallback),  (Style.StyledPropertyFactory<Direction, AdaptiveObjectProperty<Direction>, StyledDirectionProperty>)StyledDirectionProperty::new);
	}
	
	protected StyledAlignmentProperty createStyledAlignmentProperty(StyledPropertyKey<Alignment> key, Node node, Alignment fallback) {
		return createStyledProperty(key, node, new AdaptiveObjectProperty<>(fallback),  (Style.StyledPropertyFactory<Alignment, AdaptiveObjectProperty<Alignment>, StyledAlignmentProperty>)StyledAlignmentProperty::new);
	}
	
	protected StyledDistributionProperty createStyledDistributionProperty(StyledPropertyKey<LayoutNode.Distribution> key, Node node, LayoutNode.Distribution fallback) {
		return createStyledProperty(key, node, new AdaptiveObjectProperty<>(fallback),  (Style.StyledPropertyFactory<LayoutNode.Distribution, AdaptiveObjectProperty<LayoutNode.Distribution>, StyledDistributionProperty>)StyledDistributionProperty::new);
	}
	
	protected StyledCursorProperty createStyledCursorProperty(StyledPropertyKey<CursorType> key, Node node, CursorType fallback) {
		return createStyledProperty(key, node, new AdaptiveObjectProperty<>(fallback),  (Style.StyledPropertyFactory<CursorType, AdaptiveObjectProperty<CursorType>, StyledCursorProperty>)StyledCursorProperty::new);
	}
	
	protected StyledLineStyleProperty createStyledLineStyleProperty(StyledPropertyKey<LineStyle> key, Node node, LineStyle fallback) {
		return createStyledProperty(key, node, new AdaptiveObjectProperty<>(fallback),  (Style.StyledPropertyFactory<LineStyle, AdaptiveObjectProperty<LineStyle>, StyledLineStyleProperty>)StyledLineStyleProperty::new);
	}
	
	protected StyledStringProperty createStyledStringProperty(StyledPropertyKey<String> key, Node node, String fallback) {
		return createStyledProperty(key, node, new AdaptiveObjectProperty<>(fallback),  (Style.StyledPropertyFactory<String, AdaptiveObjectProperty<String>, StyledStringProperty>)StyledStringProperty::new);
	}
	
	protected StyledBoxSizingProperty createStyledBoxSizingProperty(StyledPropertyKey<Node.BoxSizing> key, Node node, Node.BoxSizing fallback) {
		return createStyledProperty(key, node, new AdaptiveObjectProperty<>(fallback),  (Style.StyledPropertyFactory<Node.BoxSizing, AdaptiveObjectProperty<Node.BoxSizing>, StyledBoxSizingProperty>)StyledBoxSizingProperty::new);
	}
	
	@SuppressWarnings("unchecked")
	protected <T, A extends AdaptiveProperty<T, ?>, P extends StyledProperty<T, ?, A, ?>> P createStyledProperty(StyledPropertyKey<T> key, Node node, A fallback, Style.StyledPropertyFactory<T, A, P> factory) {
		Checks.isNotNull(fallback, "fallback");
		Style<T, A> style = getStyle(key, false, fallback.getClass());
		if (style == null) {
			return null;
		}
		
		P property = style.toProperty(key, node, fallback, factory);
		List<StyleSheet> sources = this.sources != null ? this.sources : List.of(this);
		property.setSources(sources);
		
		for (StyleSheet source : sources) {
			source.trackProperty(property);
		}
		
		return property;
	}
	
	protected void trackProperty(StyledProperty<?, ?, ?, ?> property) {}
	
	@Contract("_, true, _ -> !null")
	@SuppressWarnings("unchecked")
	protected <T, A extends AdaptiveProperty<T, ?>> Style<T, A> getStyle(StyledPropertyKey<T> key, boolean createIfMissing, Class<A> adaptiveType) {
		return (Style<T, A>)getGenericStyle(key, createIfMissing);
	}
	
	@Contract("_, true -> !null")
	@SuppressWarnings("unchecked")
	protected <T> Style<T, ?> getStyle(StyledPropertyKey<T> key, boolean createIfMissing) {
		return (Style<T, ?>)getGenericStyle(key, createIfMissing);
	}
	
	@Contract("_, true -> !null")
	protected Style<?, ?> getGenericStyle(StyledPropertyKey<?> key, boolean createIfMissing) {
		Style<?, ?> style = styles.get(key);
		
		if (style == null && createIfMissing) {
			style = new Style<>();
			styles.put(key, style);
		}
		
		return style;
	}
	
	@Override
	public String getPath() {
		return path;
	}
	
	@Override
	public void transmit(StyleSheet target) {
		target.reset();
		target.styles.putAll(styles);
	}
	
	@Override
	public void hold() {
		holderCount++;
	}
	
	@Override
	public void drop() {
		holderCount--;
		checkHoldState();
	}
	
	@Override
	public int getHolderCount() {
		return holderCount;
	}
	
	@Override
	public void destroy() {
		AssetPools.styleSheets.remove(this);
		reset();
	}
	
	public void reset() {
		styles.clear();
		for (Font font : fontFamilies.values()) {
			font.drop();
		}
		fontFamilies.clear();
		invalidateCached(this);
	}
	
	@Override
	public @NotNull String toString() {
		return toFormattedString(false);
	}
	
	@Override
	public void print(Logger logger) {
		logger.log(toFormattedString(true));
	}
	
	public @NotNull String toFormattedString(boolean newLines) {
		String delimiter = newLines ? "\n" : " ";
		Map<String, StringJoiner> selectorToProperties = new HashMap<>();
		
		for (Map.Entry<StyledPropertyKey<?>, Style<?, ?>> styleEntry : styles.entrySet()) {
			StyledPropertyKey<?> key = styleEntry.getKey();
			Style<?, ?> style = styleEntry.getValue();
			
			for (StyleRule<?> rule : style.getRules()) {
				String selector = rule.getSelector().toString();
				String property = rule.formatProperty(key);
				
				if (newLines) {
					property = "\t" + property;
				}
				
				selectorToProperties
					.computeIfAbsent(selector, k -> new StringJoiner(delimiter))
					.add(property);
			}
			
			for (StyleRule<AnimationCurve> transitionRule : style.getTransitionRules()) {
				String selector = transitionRule.getSelector().toString();
				String property = String.format("transition: %s %s;", key.toString(), transitionRule.getValue().toString());
				
				if (newLines) {
					property = "\t" + property;
				}
				
				selectorToProperties
					.computeIfAbsent(selector, k -> new StringJoiner(delimiter))
					.add(property);
			}
		}
		
		StringJoiner result = new StringJoiner(delimiter);
		for (Map.Entry<String, StringJoiner> entry : selectorToProperties.entrySet()) {
			result.add(entry.getKey() + " {");
			result.add(entry.getValue().toString());
			result.add("}");
		}
		
		return result.toString();
	}
	
	@Override
	public boolean equals(Object object) {
		return object == this || (object instanceof StyleSheet styleSheet && equals(styleSheet));
	}
	
	public boolean equals(StyleSheet styleSheet) {
		return styleSheet != null && Objects.equals(styles, styleSheet.styles);
	}
	
	@Override
	public StyleSheet self() {
		return this;
	}
	
	public HotStyleSheet toHotStyleSheet(DirectoryWatcher directoryWatcher) {
		return HotStyleSheet.fromStyleSheet(directoryWatcher, this);
	}
	
	public StyleSheet merge(StyleSheet styleSheet) {
		return mergeAll(List.of(this, styleSheet));
	}
	
	public static StyleSheet mergeAll(Collection<? extends StyleSheet> sheets) {
		Key key = new Key(sheets);
		StyleSheet merged = CACHE.get(key);
		
		if (merged == null) {
			merged = createMerged(key.sheets);
			merged.sources = key.sheets;
			CACHE.put(key, merged);
		}
		
		return merged;
	}
	
	private static void invalidateCached(StyleSheet styleSheet) {
		CACHE.entrySet().removeIf(entry -> entry.getKey().contains(styleSheet));
	}
	
	private static StyleSheet createMerged(List<StyleSheet> styleSheets) {
		StyleSheet merged = new StyleSheet();
		Map<StyledPropertyKey<?>, List<Style<?, ?>>> sources = new LinkedHashMap<>();
		
		for (StyleSheet sheet : styleSheets) {
			for (Map.Entry<StyledPropertyKey<?>, Style<?, ?>> entry : sheet.styles.entrySet()) {
				sources.computeIfAbsent(entry.getKey(), key -> new ArrayList<>()).add(entry.getValue());
			}
		}
		
		for (Map.Entry<StyledPropertyKey<?>, List<Style<?, ?>>> entry : sources.entrySet()) {
			merged.styles.put(entry.getKey(), mergeStyles(entry.getValue()));
		}
		
		return merged;
	}
	
	@SuppressWarnings("unchecked")
	private static <T, A extends AdaptiveProperty<T, ?>> Style<T, A> mergeStyles(List<Style<?, ?>> sources) {
		Style<T, A> merged = new Style<>();
		
		for (Style<?, ?> source : sources) {
			for (StyleRule<?> rule : source.getRules()) {
				merged.addRule((StyleRule<T>)rule);
			}
		}
		
		for (Style<?, ?> style : sources) {
			for (StyleRule<AnimationCurve> transitionRule : style.getTransitionRules()) {
				merged.addTransitionRule(transitionRule);
			}
		}
		
		for (Style<?, ?> source : sources) {
			if (source.getDefaultValue() != null) {
				merged.setDefaultValue((A)source.getDefaultValue());
			}
		}
		
		return merged;
	}
	
	private static final class Default extends StyleSheet {
		
		private Default() {
			// Colors
			Color buttonText = Color.black();
			Color buttonFace = new Color(233 / 255f, 233 / 255f, 237 / 255f);
			Color buttonHoverFace = new Color(208 / 255f, 208 / 255f, 215 / 255f);
			Color buttonBorder = new Color(143 / 255f, 143 / 255f, 157 / 255f);
			Color buttonBorderHover = new Color(103 / 255f, 103 / 255f, 116 / 255f);
			Color accentColor = new Color(0f, 96 / 255f, 223 / 255f);
			Color fieldColor = Color.white();
			Color fieldText = Color.black();
			
			// Selectors
			SelectorList text = new SelectorList(TypeSelector.P, TypeSelector.H1, TypeSelector.H2, TypeSelector.H3, TypeSelector.H4, TypeSelector.H5, TypeSelector.H6);
			
			addRule(Selector.UNIVERSAL, StyledPropertyKey.COLOR, Color.white());
			
			// Text
			addRule(TypeSelector.P, StyledPropertyKey.MARGIN, new QuadDimension(Dimension.zero(), new Dimension(1, Unit.ELEMENT_SIZE)));
			addRule(text, StyledPropertyKey.CURSOR, CursorType.TEXT);
			addRule(TypeSelector.P, StyledPropertyKey.FONT_SIZE, new Dimension(1, Unit.ELEMENT_SIZE));
			addRule(TypeSelector.H1, StyledPropertyKey.FONT_SIZE, new Dimension(2.5f, Unit.ELEMENT_SIZE));
			addRule(TypeSelector.H2, StyledPropertyKey.FONT_SIZE, new Dimension(2.25f, Unit.ELEMENT_SIZE));
			addRule(TypeSelector.H3, StyledPropertyKey.FONT_SIZE, new Dimension(2f, Unit.ELEMENT_SIZE));
			addRule(TypeSelector.H4, StyledPropertyKey.FONT_SIZE, new Dimension(1.75f, Unit.ELEMENT_SIZE));
			addRule(TypeSelector.H5, StyledPropertyKey.FONT_SIZE, new Dimension(1.5f, Unit.ELEMENT_SIZE));
			addRule(TypeSelector.H6, StyledPropertyKey.FONT_SIZE, new Dimension(1.25f, Unit.ELEMENT_SIZE));
			
			// Input
			addRule(TypeSelector.INPUT, StyledPropertyKey.PADDING, new QuadDimension(new Dimension(1), new Dimension(4)));
			addRule(TypeSelector.INPUT, StyledPropertyKey.COLOR, fieldText);
			addRule(TypeSelector.INPUT, StyledPropertyKey.BACKGROUND_COLOR, fieldColor);
			addRule(TypeSelector.INPUT, StyledPropertyKey.WIDTH,  new Dimension(160));
			addRule(TypeSelector.INPUT, StyledPropertyKey.HEIGHT,  new Dimension(16));
			addRule(new CompoundSelector(TypeSelector.INPUT, ModifierSelector.FOCUS_VISIBLE), StyledPropertyKey.OUTLINE_WIDTH, new Dimension(2));
			addRule(new CompoundSelector(TypeSelector.INPUT, ModifierSelector.FOCUS_VISIBLE), StyledPropertyKey.OUTLINE_STYLE, LineStyle.SOLID);
			addRule(new CompoundSelector(TypeSelector.INPUT, ModifierSelector.FOCUS_VISIBLE), StyledPropertyKey.OUTLINE_COLOR, accentColor);
			
			addRule(new CompoundSelector(TypeSelector.INPUT, new AttributeSelector(Node.TYPE_ATTRIBUTE, "text")), StyledPropertyKey.CURSOR, CursorType.TEXT);
			addRule(PseudoElementSelector.PLACEHOLDER, StyledPropertyKey.COLOR, new Color(0f, 0f, 0f, 0.5f));
			
			addRule(new CompoundSelector(TypeSelector.INPUT, new AttributeSelector(Node.TYPE_ATTRIBUTE, "range")), StyledPropertyKey.BACKGROUND_COLOR, Color.transparent());
			addRule(PseudoElementSelector.RANGE_TRACK, StyledPropertyKey.BACKGROUND_COLOR, buttonFace);
			addRule(PseudoElementSelector.RANGE_PROGRESS, StyledPropertyKey.BACKGROUND_COLOR, accentColor);
			addRule(PseudoElementSelector.RANGE_THUMB, StyledPropertyKey.BACKGROUND_COLOR, buttonText);
			
			// Buttons
			addRule(TypeSelector.BUTTON, StyledPropertyKey.PADDING, new QuadDimension(new Dimension(1), new Dimension(4)));
			addRule(TypeSelector.BUTTON, StyledPropertyKey.COLOR, buttonText);
			addRule(TypeSelector.BUTTON, StyledPropertyKey.BACKGROUND_COLOR, buttonFace);
			addRule(TypeSelector.BUTTON, StyledPropertyKey.BORDER_COLOR, buttonBorder);
			addRule(TypeSelector.BUTTON, StyledPropertyKey.BORDER_STYLE, LineStyle.SOLID);
			addRule(TypeSelector.BUTTON, StyledPropertyKey.BORDER_WIDTH, new Dimension(2));
			addRule(TypeSelector.BUTTON, StyledPropertyKey.CURSOR, CursorType.POINTER);
			addRule(new CompoundSelector(TypeSelector.BUTTON, ModifierSelector.HOVER), StyledPropertyKey.BACKGROUND_COLOR, buttonHoverFace);
			addRule(new CompoundSelector(TypeSelector.BUTTON, ModifierSelector.HOVER), StyledPropertyKey.BORDER_COLOR, buttonBorderHover);
			addRule(new CompoundSelector(TypeSelector.BUTTON, ModifierSelector.FOCUS_VISIBLE), StyledPropertyKey.OUTLINE_WIDTH, new Dimension(2));
			addRule(new CompoundSelector(TypeSelector.BUTTON, ModifierSelector.FOCUS_VISIBLE), StyledPropertyKey.OUTLINE_STYLE, LineStyle.SOLID);
			addRule(new CompoundSelector(TypeSelector.BUTTON, ModifierSelector.FOCUS_VISIBLE), StyledPropertyKey.OUTLINE_COLOR, accentColor);
		}
		
		@Override
		protected boolean isDefault() {
			return true;
		}
		
		@Override
		public void drop() {}
		
		@Override
		public void hold() {}
		
		@Override
		public void destroy() {}
		
	}
	
	private static final class Key {
		
		private final List<StyleSheet> sheets;
		private final int hash;
		
		private Key(Collection<? extends StyleSheet> sheets) {
			this.sheets = List.copyOf(sheets);
			int hash = 1;
			for (StyleSheet sheet : this.sheets) {
				hash = 31 * hash + System.identityHashCode(sheet);
			}
			this.hash = hash;
		}
		
		private boolean contains(StyleSheet styleSheet) {
			for (StyleSheet sheet : sheets) {
				if (sheet == styleSheet) {
					return true;
				}
			}
			return false;
		}
		
		@Override
		public boolean equals(Object object) {
			if (this == object) {
				return true;
			}
			if (!(object instanceof Key other) || hash != other.hash || sheets.size() != other.sheets.size()) {
				return false;
			}
			for (int i = 0; i < sheets.size(); i++) {
				if (sheets.get(i) != other.sheets.get(i)) {
					return false;
				}
			}
			return true;
		}
		
		@Override
		public int hashCode() {
			return hash;
		}
		
	}
	
}
