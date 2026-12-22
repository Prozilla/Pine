package dev.prozilla.pine.common.asset.style;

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
public class StyleSheet implements Printable, TextAsset, Transceivable<StyleSheet> {
	
	private final Map<StyledPropertyKey<?>, Style<?, ?>> styles;
	private List<StyleSheet> sources;
	private final Map<String, Font> fontFamilies;
	
	public String path;
	
	private int holderCount;
	
	private static final Map<Key, StyleSheet> CACHE = new HashMap<>();
	
	public static final StyleSheet DEFAULT = createDefault();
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
		addRule(selector, key, value, false);
	}
	
	protected <T> void addDefaultRule(Selector selector, StyledPropertyKey<T> key, T value) {
		addRule(selector, key, value, true);
	}
	
	public <P, T> void addPartialRule(Selector selector, StyledPropertyLonghand<P, T> longhand, P partialValue) {
		StyledPropertyKey<T> key = longhand.getKey();
		StyleRule<T> rule = new PartialStyleRule<>(selector, longhand, partialValue, false);
		addRule(key, rule);
	}
	
	protected <T> void addRule(Selector selector, StyledPropertyKey<T> key, T value, boolean isDefault) {
		addRule(key, new StyleRule<>(selector, value, isDefault));
	}
	
	protected <T> void addRule(StyledPropertyKey<T> key, StyleRule<T> rule) {
		Style<T, ?> style = getStyle(key, true);
		style.addRule(rule);
		invalidateCached(this);
	}
	
	public void addTransition(Selector selector, StyledPropertyKey<?> key, AnimationCurve value) {
		addTransition(selector, key, value, false);
	}
	
	protected void addDefaultTransition(Selector selector, StyledPropertyKey<?> key, AnimationCurve value) {
		addTransition(selector, key, value, true);
	}
	
	protected void addTransition(Selector selector, StyledPropertyKey<?> key, AnimationCurve value, boolean isDefault) {
		StyleRule<AnimationCurve> transitionRule = new StyleRule<>(selector, value, isDefault);
		Style<?, ?> style = getStyle(key, true);
		style.addTransitionRule(transitionRule);
		invalidateCached(this);
	}
	
	public <T, A extends AdaptiveProperty<T, ?>> void setDefaultValue(StyledPropertyKey<T> key, A defaultValue) {
		Checks.isNotNull(defaultValue, "defaultValue");
		
		Style<T, A> style = getStyle(key, true, defaultValue.getClass());
		style.setDefaultValue(defaultValue);
		invalidateCached(this);
	}
	
	public void addFontFamily(String name, Font font) {
		fontFamilies.put(name, font);
	}
	
	public Font getFontFamily(String name) {
		return fontFamilies.get(name);
	}
	
	@Contract("_ -> new")
	public StyledColorProperty createColorProperty(Node node) {
		return createStyledColorProperty(StyledPropertyKey.COLOR, node, Node.DEFAULT_COLOR.clone());
	}
	
	@Contract("_ -> new")
	public StyledColorProperty createBackgroundColorProperty(Node node) {
		return createStyledColorProperty(StyledPropertyKey.BACKGROUND_COLOR, node, Node.DEFAULT_BACKGROUND_COLOR.clone());
	}
	
	@Contract("_ -> new")
	public StyledDimensionProperty createWidthProperty(Node node) {
		return createStyledDimensionProperty(StyledPropertyKey.WIDTH, node, Dimension.auto());
	}
	
	@Contract("_ -> new")
	public StyledDimensionProperty createHeightProperty(Node node) {
		return createStyledDimensionProperty(StyledPropertyKey.HEIGHT, node, Dimension.auto());
	}
	
	@Contract("_ -> new")
	public StyledQuadDimensionProperty createPaddingProperty(Node node) {
		return createStyledQuadDimensionProperty(StyledPropertyKey.PADDING, node, QuadDimension.zero());
	}
	
	@Contract("_ -> new")
	public StyledQuadDimensionProperty createMarginProperty(Node node) {
		return createStyledQuadDimensionProperty(StyledPropertyKey.MARGIN, node, QuadDimension.zero());
	}
	
	@Contract("_ -> new")
	public StyledPositionProperty createPositionProperty(Node node) {
		return createStyledPositionProperty(StyledPropertyKey.POSITION, node, Node.DEFAULT_POSITION);
	}
	
	@Contract("_ -> new")
	public StyledQuadDimensionProperty createInsetProperty(Node node) {
		return createStyledQuadDimensionProperty(StyledPropertyKey.INSET, node, QuadDimension.auto());
	}
	
	@Contract("_ -> new")
	public StyledDimensionProperty createGapProperty(Node node) {
		return createStyledDimensionProperty(StyledPropertyKey.GAP, node, LayoutNode.DEFAULT_GAP);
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
		return createStyledCursorProperty(StyledPropertyKey.CURSOR, node, CursorType.DEFAULT);
	}
	
	@Contract("_ -> new")
	public StyledDimensionProperty createBorderWidthProperty(Node node) {
		return createStyledDimensionProperty(StyledPropertyKey.BORDER_WIDTH, node, Dimension.zero());
	}
	
	@Contract("_ -> new")
	public StyledLineStyleProperty createBorderStyleProperty(Node node) {
		return createStyledLineStyleProperty(StyledPropertyKey.BORDER_STYLE, node, LineStyle.NONE);
	}
	
	@Contract("_ -> new")
	public StyledColorProperty createBorderColorProperty(Node node) {
		return createStyledColorProperty(StyledPropertyKey.BORDER_COLOR, node, Node.DEFAULT_BORDER_COLOR.clone());
	}
	
	@Contract("_ -> new")
	public StyledDimensionProperty createOutlineWidthProperty(Node node) {
		return createStyledDimensionProperty(StyledPropertyKey.OUTLINE_WIDTH, node, Dimension.zero());
	}
	
	@Contract("_ -> new")
	public StyledLineStyleProperty createOutlineStyleProperty(Node node) {
		return createStyledLineStyleProperty(StyledPropertyKey.OUTLINE_STYLE, node, LineStyle.NONE);
	}
	
	@Contract("_ -> new")
	public StyledColorProperty createOutlineColorProperty(Node node) {
		return createStyledColorProperty(StyledPropertyKey.OUTLINE_COLOR, node, Node.DEFAULT_OUTLINE_COLOR.clone());
	}
	
	@Contract("_ -> new")
	public StyledDimensionProperty createOutlineOffsetProperty(Node node) {
		return createStyledDimensionProperty(StyledPropertyKey.OUTLINE_OFFSET, node, Dimension.zero());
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
		return createStyledBoxSizingProperty(StyledPropertyKey.BOX_SIZING, node, Node.DEFAULT_BOX_SIZING);
	}
	
	protected StyledColorProperty createStyledColorProperty(StyledPropertyKey<Color> key, Node node, Color fallbackValue) {
		return createStyledProperty(key, node, new AdaptiveColorProperty(fallbackValue),  (Style.StyledPropertyFactory<Color, AdaptiveObjectProperty<Color>, StyledColorProperty>)StyledColorProperty::new);
	}
	
	protected StyledDimensionProperty createStyledDimensionProperty(StyledPropertyKey<DimensionBase> key, Node node, DimensionBase fallbackValue) {
		return createStyledProperty(key, node, new AdaptiveObjectProperty<>(fallbackValue),  (Style.StyledPropertyFactory<DimensionBase, AdaptiveObjectProperty<DimensionBase>, StyledDimensionProperty>)StyledDimensionProperty::new);
	}
	
	protected StyledDualDimensionProperty createStyledDualDimensionProperty(StyledPropertyKey<DualDimension> key, Node node, DualDimension fallbackValue) {
		return createStyledProperty(key, node, new AdaptiveObjectProperty<>(fallbackValue),  (Style.StyledPropertyFactory<DualDimension, AdaptiveObjectProperty<DualDimension>, StyledDualDimensionProperty>)StyledDualDimensionProperty::new);
	}
	
	protected StyledQuadDimensionProperty createStyledQuadDimensionProperty(StyledPropertyKey<QuadDimension> key, Node node, QuadDimension fallbackValue) {
		return createStyledProperty(key, node, new AdaptiveObjectProperty<>(fallbackValue),  (Style.StyledPropertyFactory<QuadDimension, AdaptiveObjectProperty<QuadDimension>, StyledQuadDimensionProperty>)StyledQuadDimensionProperty::new);
	}
	
	protected StyledPositionProperty createStyledPositionProperty(StyledPropertyKey<Node.Position> key, Node node, Node.Position fallbackValue) {
		return createStyledProperty(key, node, new AdaptiveObjectProperty<>(fallbackValue),  (Style.StyledPropertyFactory<Node.Position, AdaptiveObjectProperty<Node.Position>, StyledPositionProperty>)StyledPositionProperty::new);
	}
	
	protected StyledIntProperty createStyledIntProperty(StyledPropertyKey<Integer> key, Node node, int fallbackValue) {
		return createStyledProperty(key, node, new AdaptiveIntProperty(fallbackValue),  (Style.StyledPropertyFactory<Integer, AdaptiveIntProperty, StyledIntProperty>)StyledIntProperty::new);
	}
	
	protected StyledDirectionProperty createStyledDirectionProperty(StyledPropertyKey<Direction> key, Node node, Direction fallbackValue) {
		return createStyledProperty(key, node, new AdaptiveObjectProperty<>(fallbackValue),  (Style.StyledPropertyFactory<Direction, AdaptiveObjectProperty<Direction>, StyledDirectionProperty>)StyledDirectionProperty::new);
	}
	
	protected StyledAlignmentProperty createStyledAlignmentProperty(StyledPropertyKey<Alignment> key, Node node, Alignment fallbackValue) {
		return createStyledProperty(key, node, new AdaptiveObjectProperty<>(fallbackValue),  (Style.StyledPropertyFactory<Alignment, AdaptiveObjectProperty<Alignment>, StyledAlignmentProperty>)StyledAlignmentProperty::new);
	}
	
	protected StyledDistributionProperty createStyledDistributionProperty(StyledPropertyKey<LayoutNode.Distribution> key, Node node, LayoutNode.Distribution fallbackValue) {
		return createStyledProperty(key, node, new AdaptiveObjectProperty<>(fallbackValue),  (Style.StyledPropertyFactory<LayoutNode.Distribution, AdaptiveObjectProperty<LayoutNode.Distribution>, StyledDistributionProperty>)StyledDistributionProperty::new);
	}
	
	protected StyledCursorProperty createStyledCursorProperty(StyledPropertyKey<CursorType> key, Node node, CursorType fallbackValue) {
		return createStyledProperty(key, node, new AdaptiveObjectProperty<>(fallbackValue),  (Style.StyledPropertyFactory<CursorType, AdaptiveObjectProperty<CursorType>, StyledCursorProperty>)StyledCursorProperty::new);
	}
	
	protected StyledLineStyleProperty createStyledLineStyleProperty(StyledPropertyKey<LineStyle> key, Node node, LineStyle fallbackValue) {
		return createStyledProperty(key, node, new AdaptiveObjectProperty<>(fallbackValue),  (Style.StyledPropertyFactory<LineStyle, AdaptiveObjectProperty<LineStyle>, StyledLineStyleProperty>)StyledLineStyleProperty::new);
	}
	
	protected StyledStringProperty createStyledStringProperty(StyledPropertyKey<String> key, Node node, String fallbackValue) {
		return createStyledProperty(key, node, new AdaptiveObjectProperty<>(fallbackValue),  (Style.StyledPropertyFactory<String, AdaptiveObjectProperty<String>, StyledStringProperty>)StyledStringProperty::new);
	}
	
	protected StyledBoxSizingProperty createStyledBoxSizingProperty(StyledPropertyKey<Node.BoxSizing> key, Node node, Node.BoxSizing fallbackValue) {
		return createStyledProperty(key, node, new AdaptiveObjectProperty<>(fallbackValue),  (Style.StyledPropertyFactory<Node.BoxSizing, AdaptiveObjectProperty<Node.BoxSizing>, StyledBoxSizingProperty>)StyledBoxSizingProperty::new);
	}
	
	@SuppressWarnings("unchecked")
	protected <T, A extends AdaptiveProperty<T, ?>, P extends StyledProperty<T, ?, A, ?>> P createStyledProperty(StyledPropertyKey<T> key, Node node, A fallbackValue, Style.StyledPropertyFactory<T, A, P> factory) {
		Style<T, A> style = getStyle(key, false, fallbackValue.getClass());
		if (style == null) {
			return null;
		}
		
		P property = style.toProperty(key, node, fallbackValue, factory);
		List<StyleSheet> sources = this.sources != null ? this.sources : List.of(this);
		property.setSources(sources);
		
		for (StyleSheet source : sources) {
			source.trackProperty(property);
		}
		
		return property;
	}
	
	protected void trackProperty(StyledProperty<?, ?, ?, ?> property) {
	
	}
	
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
	
	private static StyleSheet createDefault() {
		StyleSheet styleSheet = new StyleSheet();
		
		// Colors
		Color buttonText = new Color(0, 0, 0);
		Color buttonFace = new Color(233, 233, 237);
		Color buttonHoverFace = new Color(208, 208, 215);
		Color buttonBorder = new Color(143, 143, 157);
		Color buttonBorderHover = new Color(103, 103, 116);
		Color accentColor = new Color(0, 96, 223);
		Color fieldColor = new Color(255, 255, 255);
		Color fieldText = new Color(0, 0, 0);
		
		// Selectors
		SelectorList text = new SelectorList(TypeSelector.P, TypeSelector.H1, TypeSelector.H2, TypeSelector.H3, TypeSelector.H4, TypeSelector.H5, TypeSelector.H6);
		
		styleSheet.addDefaultRule(Selector.UNIVERSAL, StyledPropertyKey.COLOR, Color.white());
		
		// Text
		styleSheet.addDefaultRule(TypeSelector.P, StyledPropertyKey.MARGIN, new QuadDimension(Dimension.zero(), new Dimension(1, Unit.ELEMENT_SIZE)));
		styleSheet.addDefaultRule(text, StyledPropertyKey.CURSOR, CursorType.TEXT);
		styleSheet.addDefaultRule(TypeSelector.P, StyledPropertyKey.FONT_SIZE, new Dimension(1, Unit.ELEMENT_SIZE));
		styleSheet.addDefaultRule(TypeSelector.H1, StyledPropertyKey.FONT_SIZE, new Dimension(2.5f, Unit.ELEMENT_SIZE));
		styleSheet.addDefaultRule(TypeSelector.H2, StyledPropertyKey.FONT_SIZE, new Dimension(2.25f, Unit.ELEMENT_SIZE));
		styleSheet.addDefaultRule(TypeSelector.H3, StyledPropertyKey.FONT_SIZE, new Dimension(2f, Unit.ELEMENT_SIZE));
		styleSheet.addDefaultRule(TypeSelector.H4, StyledPropertyKey.FONT_SIZE, new Dimension(1.75f, Unit.ELEMENT_SIZE));
		styleSheet.addDefaultRule(TypeSelector.H5, StyledPropertyKey.FONT_SIZE, new Dimension(1.5f, Unit.ELEMENT_SIZE));
		styleSheet.addDefaultRule(TypeSelector.H6, StyledPropertyKey.FONT_SIZE, new Dimension(1.25f, Unit.ELEMENT_SIZE));
		
		// Input
		styleSheet.addDefaultRule(TypeSelector.INPUT, StyledPropertyKey.PADDING, new QuadDimension(new Dimension(1), new Dimension(4)));
		styleSheet.addDefaultRule(TypeSelector.INPUT, StyledPropertyKey.COLOR, fieldText);
		styleSheet.addDefaultRule(TypeSelector.INPUT, StyledPropertyKey.BACKGROUND_COLOR, fieldColor);
		styleSheet.addDefaultRule(TypeSelector.INPUT, StyledPropertyKey.WIDTH,  new Dimension(160));
		styleSheet.addDefaultRule(TypeSelector.INPUT, StyledPropertyKey.HEIGHT,  new Dimension(16));
		styleSheet.addDefaultRule(new CompoundSelector(TypeSelector.INPUT, ModifierSelector.FOCUS_VISIBLE), StyledPropertyKey.OUTLINE_WIDTH, new Dimension(2));
		styleSheet.addDefaultRule(new CompoundSelector(TypeSelector.INPUT, ModifierSelector.FOCUS_VISIBLE), StyledPropertyKey.OUTLINE_STYLE, LineStyle.SOLID);
		styleSheet.addDefaultRule(new CompoundSelector(TypeSelector.INPUT, ModifierSelector.FOCUS_VISIBLE), StyledPropertyKey.OUTLINE_COLOR, accentColor);
		
		styleSheet.addDefaultRule(new CompoundSelector(TypeSelector.INPUT, new AttributeSelector(Node.TYPE_ATTRIBUTE, "text")), StyledPropertyKey.CURSOR, CursorType.TEXT);
		styleSheet.addDefaultRule(PseudoElementSelector.PLACEHOLDER, StyledPropertyKey.COLOR, new Color(0, 0, 0, 0.5f));

		styleSheet.addDefaultRule(new CompoundSelector(TypeSelector.INPUT, new AttributeSelector(Node.TYPE_ATTRIBUTE, "range")), StyledPropertyKey.BACKGROUND_COLOR, Color.transparent());
		styleSheet.addDefaultRule(PseudoElementSelector.RANGE_TRACK, StyledPropertyKey.BACKGROUND_COLOR, buttonFace);
		styleSheet.addDefaultRule(PseudoElementSelector.RANGE_PROGRESS, StyledPropertyKey.BACKGROUND_COLOR, accentColor);
		styleSheet.addDefaultRule(PseudoElementSelector.RANGE_THUMB, StyledPropertyKey.BACKGROUND_COLOR, buttonText);
		
		// Buttons
		styleSheet.addDefaultRule(TypeSelector.BUTTON, StyledPropertyKey.PADDING, new QuadDimension(new Dimension(1), new Dimension(4)));
		styleSheet.addDefaultRule(TypeSelector.BUTTON, StyledPropertyKey.COLOR, buttonText);
		styleSheet.addDefaultRule(TypeSelector.BUTTON, StyledPropertyKey.BACKGROUND_COLOR, buttonFace);
		styleSheet.addDefaultRule(TypeSelector.BUTTON, StyledPropertyKey.BORDER_COLOR, buttonBorder);
		styleSheet.addDefaultRule(TypeSelector.BUTTON, StyledPropertyKey.BORDER_STYLE, LineStyle.SOLID);
		styleSheet.addDefaultRule(TypeSelector.BUTTON, StyledPropertyKey.BORDER_WIDTH, new Dimension(2));
		styleSheet.addDefaultRule(TypeSelector.BUTTON, StyledPropertyKey.CURSOR, CursorType.POINTER);
		styleSheet.addDefaultRule(new CompoundSelector(TypeSelector.BUTTON, ModifierSelector.HOVER), StyledPropertyKey.BACKGROUND_COLOR, buttonHoverFace);
		styleSheet.addDefaultRule(new CompoundSelector(TypeSelector.BUTTON, ModifierSelector.HOVER), StyledPropertyKey.BORDER_COLOR, buttonBorderHover);
		styleSheet.addDefaultRule(new CompoundSelector(TypeSelector.BUTTON, ModifierSelector.FOCUS_VISIBLE), StyledPropertyKey.OUTLINE_WIDTH, new Dimension(2));
		styleSheet.addDefaultRule(new CompoundSelector(TypeSelector.BUTTON, ModifierSelector.FOCUS_VISIBLE), StyledPropertyKey.OUTLINE_STYLE, LineStyle.SOLID);
		styleSheet.addDefaultRule(new CompoundSelector(TypeSelector.BUTTON, ModifierSelector.FOCUS_VISIBLE), StyledPropertyKey.OUTLINE_COLOR, accentColor);
		
		return styleSheet;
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
