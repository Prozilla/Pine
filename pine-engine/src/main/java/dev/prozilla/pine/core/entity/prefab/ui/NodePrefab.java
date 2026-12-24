package dev.prozilla.pine.core.entity.prefab.ui;

import dev.prozilla.pine.common.TriState;
import dev.prozilla.pine.common.asset.image.TextureAsset;
import dev.prozilla.pine.common.asset.pool.AssetPools;
import dev.prozilla.pine.common.asset.style.StyleSheet;
import dev.prozilla.pine.common.asset.style.StyledPropertyKey;
import dev.prozilla.pine.common.math.dimension.Dimension;
import dev.prozilla.pine.common.math.dimension.DimensionBase;
import dev.prozilla.pine.common.math.dimension.DualDimension;
import dev.prozilla.pine.common.math.dimension.QuadDimension;
import dev.prozilla.pine.common.math.vector.Vector4f;
import dev.prozilla.pine.common.property.Property;
import dev.prozilla.pine.common.property.adaptive.AdaptiveColorProperty;
import dev.prozilla.pine.common.property.adaptive.AdaptiveObjectProperty;
import dev.prozilla.pine.common.property.adaptive.AdaptiveProperty;
import dev.prozilla.pine.common.system.Color;
import dev.prozilla.pine.common.util.checks.Checks;
import dev.prozilla.pine.core.component.Transform;
import dev.prozilla.pine.core.component.ui.Node;
import dev.prozilla.pine.core.entity.Entity;
import dev.prozilla.pine.core.entity.prefab.Components;
import dev.prozilla.pine.core.entity.prefab.LayerPrefab;
import dev.prozilla.pine.core.state.input.CursorType;

import java.util.*;

/**
 * Prefab for UI elements.
 */
@Components({ Node.class, Transform.class })
public class NodePrefab extends LayerPrefab {
	
	protected DualDimension size;
	protected QuadDimension padding;
	protected QuadDimension margin;
	protected Dimension border;
	protected TextureAsset borderImage;
	protected Vector4f borderImageSlice;
	protected boolean borderImageSliceFill;
	protected Color color;
	protected Color backgroundColor;
	protected Color borderColor;
	protected Node.Position position;
	protected QuadDimension inset;
	protected CursorType cursor;
	protected boolean passThrough;
	public int tabIndex;
	public boolean autoFocus;
	
	protected String htmlTag;
	protected Set<String> classes;
	protected Map<String, String> attributes;
	
	protected final SequencedSet<StyleSheet> styleSheets;
	protected TriState useDefaultStyleSheet;
	
	public NodePrefab() {
		passThrough = false;
		tabIndex = -1;
		autoFocus = false;
		
		attributes = new HashMap<>();
		
		styleSheets = new LinkedHashSet<>();
		useDefaultStyleSheet = TriState.TRUE;
		
		setName("Node");
	}
	
	public SequencedSet<StyleSheet> getStyleSheets() {
		return styleSheets;
	}
	
	public void setStyleSheets(List<? extends StyleSheet> styleSheets) {
		this.styleSheets.clear();
		this.styleSheets.addAll(styleSheets);
	}
	
	public void setStyleSheet(String filePath) {
		setStyleSheet(AssetPools.styleSheets.load(filePath));
	}
	
	public void setStyleSheet(StyleSheet styleSheet) {
		this.styleSheets.clear();
		this.styleSheets.add(styleSheet);
	}
	
	/**
	 * Sets the style sheet that is applied to this node by loading it from a CSS file.
	 */
	public void addStyleSheet(String filePath) {
		addStyleSheet(AssetPools.styleSheets.load(filePath));
	}
	
	/**
	 * Sets the style sheet that is applied to this node.
	 */
	public void addStyleSheet(StyleSheet styleSheet) {
		styleSheets.add(styleSheet);
	}
	
	public void addStyleSheets(Collection<? extends StyleSheet> styleSheets) {
		if (styleSheets != null) {
			this.styleSheets.addAll(styleSheets);
		}
	}
	
	public void removeStyleSheet(StyleSheet styleSheet) {
		styleSheets.remove(styleSheet);
	}
	
	public void addDefaultStyleSheet() {
		setUseDefaultStyleSheet(TriState.TRUE);
	}
	
	public void removeDefaultStyleSheet() {
		setUseDefaultStyleSheet(TriState.FALSE);
	}
	
	public void setUseDefaultStyleSheet(TriState useDefaultStyleSheet) {
		this.useDefaultStyleSheet = useDefaultStyleSheet;
	}
	
	/**
	 * Sets the position to fixed, inset to zero and margin to auto so this node is positioned at the center.
	 */
	public void center() {
		setPosition(Node.Position.FIXED);
		setInset(QuadDimension.zero());
		setMargin(QuadDimension.auto());
	}
	
	/**
	 * Sets the size of this node.
	 */
	public void setSize(DimensionBase x, DimensionBase y) {
		setSize(new DualDimension(x, y));
	}
	
	/**
	 * Sets the size of this node.
	 */
	public void setSize(DualDimension size) {
		if (styleSheets.isEmpty()) {
			this.size = size;
		} else {
			setSize(AdaptiveObjectProperty.adapt(size));
		}
	}
	
	/**
	 * Sets the size of this node.
	 */
	public void setSize(Property<DualDimension> size) {
		setDefaultPropertyValue(StyledPropertyKey.WIDTH, AdaptiveObjectProperty.adapt(size.map(DualDimension::getX)));
		setDefaultPropertyValue(StyledPropertyKey.HEIGHT, AdaptiveObjectProperty.adapt(size.map(DualDimension::getY)));
		this.size = size.getValue();
	}
	
	/**
	 * Sets the padding around the content of this node.
	 */
	public void setPadding(DimensionBase x, DimensionBase y, DimensionBase z, DimensionBase w) {
		setPadding(new QuadDimension(x, y, z, w));
	}
	
	/**
	 * Sets the padding around the content of this node.
	 */
	public void setPadding(QuadDimension padding) {
		if (styleSheets.isEmpty()) {
			this.padding = padding;
		} else {
			setPadding(AdaptiveObjectProperty.adapt(padding));
		}
	}
	
	/**
	 * Sets the padding around the content of this node.
	 */
	public void setPadding(Property<QuadDimension> padding) {
		setDefaultPropertyValue(StyledPropertyKey.PADDING, AdaptiveObjectProperty.adapt(padding));
		this.padding = padding.getValue();
	}
	
	public void setMargin(DimensionBase x, DimensionBase y, DimensionBase z, DimensionBase w) {
		setMargin(new QuadDimension(x, y, z, w));
	}
	
	public void setMargin(QuadDimension margin) {
		if (styleSheets.isEmpty()) {
			this.margin = margin;
		} else {
			setMargin(AdaptiveObjectProperty.adapt(margin));
		}
	}
	
	public void setMargin(Property<QuadDimension> margin) {
		setDefaultPropertyValue(StyledPropertyKey.MARGIN, AdaptiveObjectProperty.adapt(margin));
		this.margin = margin.getValue();
	}
	
	public void setInset(DimensionBase x, DimensionBase y, DimensionBase z, DimensionBase w) {
		setInset(new QuadDimension(x, y, z, w));
	}
	
	public void setInset(QuadDimension inset) {
		if (styleSheets.isEmpty()) {
			this.inset = inset;
		} else {
			setInset(AdaptiveObjectProperty.adapt(inset));
		}
	}
	
	public void setInset(Property<QuadDimension> inset) {
		setDefaultPropertyValue(StyledPropertyKey.INSET, AdaptiveObjectProperty.adapt(inset));
		this.inset = inset.getValue();
	}
	
	/**
	 * Sets the foreground color of this node.
	 */
	public void setColor(Color color) {
		if (styleSheets.isEmpty()) {
			this.color = color;
		} else {
			setColor(AdaptiveColorProperty.adapt(color));
		}
	}
	
	/**
	 * Sets the foreground color of this node.
	 */
	public void setColor(Property<Color> color) {
		setDefaultPropertyValue(StyledPropertyKey.COLOR, AdaptiveColorProperty.adapt(color));
		this.color = color.getValue();
	}
	
	/**
	 * Sets the background color of this node.
	 */
	public void setBackgroundColor(Color color) {
		if (styleSheets.isEmpty() || color == null) {
			backgroundColor = color;
		} else {
			setBackgroundColor(AdaptiveColorProperty.adapt(color));
		}
	}
	
	/**
	 * Sets the background color of this node.
	 */
	public void setBackgroundColor(Property<Color> color) {
		setDefaultPropertyValue(StyledPropertyKey.BACKGROUND_COLOR, AdaptiveColorProperty.adapt(color));
		backgroundColor = color.getValue();
	}
	
	public void setBorderColor(Color color) {
		borderColor = color;
	}
	
	/**
	 * Sets the position of this node.
	 */
	public void setPosition(Node.Position position) {
		this.position = position;
	}
	
	public void setCursor(CursorType cursor) {
		this.cursor = cursor;
	}
	
	/**
	 * If <code>passThrough</code> is true, the cursor will not interact with this node.
	 */
	public void setPassThrough(boolean passThrough) {
		this.passThrough = passThrough;
	}
	
	/**
	 * Sets the text that appears in a tooltip when the cursor hovers over this node.
	 */
	public void setTooltipText(String tooltipText) {
		setAttribute(Node.TITLE_ATTRIBUTE, tooltipText);
	}
	
	public void setBorder(Dimension border) {
		this.border = border;
	}
	
	public void setBorderImage(String borderImagePath, Vector4f slice, boolean fill) {
		setBorderImage(AssetPools.textures.load(borderImagePath), slice, fill);
	}
	
	public void setBorderImage(TextureAsset borderImage, Vector4f slice, boolean fill) {
		this.borderImage = Checks.isNotNull(borderImage, "borderImage");
		borderImageSlice = Checks.isNotNull(slice, "slice");
		borderImageSliceFill = fill;
	}
	
	/**
	 * Adds multiple classes to this node.
	 */
	public void addClasses(String... classNames) {
		if (classes == null) {
			classes = new HashSet<>();
		}
		
		classes.addAll(List.of(classNames));
	}
	
	/**
	 * Adds a class to this node.
	 */
	public void addClass(String className) {
		if (classes == null) {
			classes = new HashSet<>();
		}
		
		classes.add(className);
	}
	
	public void setAttributes(Map<String, String> attributes) {
		this.attributes.putAll(attributes);
	}
	
	public void setAttribute(String key, String value) {
		attributes.put(key, value);
	}
	
	public void setTabIndex(int tabIndex) {
		this.tabIndex = tabIndex;
	}
	
	public void setAutoFocus(boolean autoFocus) {
		this.autoFocus = autoFocus;
		if (tabIndex < 0) {
			tabIndex = 0;
		}
	}
	
	public void setHTMLTag(String htmlTag) {
		this.htmlTag = htmlTag;
	}
	
	protected <T> void setDefaultPropertyValue(StyledPropertyKey<T> key, AdaptiveProperty<T, ?> value) {
		if (styleSheets.isEmpty()) {
			return;
		}
		
		styleSheets.getLast().setDefaultValue(key, value);
	}
	
	@Override
	protected void apply(Entity entity) {
		super.apply(entity);
		
		Node node = entity.addComponent(new Node());
		node.passThrough = passThrough;
		node.tabIndex = tabIndex;
		node.autoFocus = autoFocus;
		node.htmlTag = htmlTag;
		node.cursor = cursor;
		
		if (size != null) {
			node.size = size.clone();
		}
		if (padding != null) {
			node.padding = padding.clone();
		}
		if (margin != null) {
			node.margin = margin.clone();
		}
		if (color != null) {
			node.color = color.clone();
		}
		if (backgroundColor != null) {
			node.backgroundColor = backgroundColor.clone();
		}
		if (position != null) {
			node.position = position;
		}
		if (inset != null) {
			node.inset = inset.clone();
		}
		if (border != null) {
			node.borderWidth = border.clone();
		}
		if (borderImage != null) {
			node.setBorderImage(borderImage);
			node.borderImageSlice = borderImageSlice.clone();
			node.borderImageSliceFill = borderImageSliceFill;
		}
		if (borderColor != null) {
			node.borderColor = borderColor.clone();
		}
		
		if (classes != null) {
			node.classes.addAll(classes);
		}
		if (!attributes.isEmpty()) {
			node.setAttributes(attributes);
		}
		
		if (useDefaultStyleSheet == TriState.TRUE || (useDefaultStyleSheet == TriState.UNDEFINED && !styleSheets.isEmpty())) {
			node.addStyleSheet(StyleSheet.DEFAULT);
		}
		node.addStyleSheets(styleSheets);
	}
}
