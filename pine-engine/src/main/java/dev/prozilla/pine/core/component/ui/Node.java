package dev.prozilla.pine.core.component.ui;

import dev.prozilla.pine.common.Holdable;
import dev.prozilla.pine.common.asset.image.TextureAsset;
import dev.prozilla.pine.common.asset.style.StyleSheet;
import dev.prozilla.pine.common.asset.style.selector.IdSelector;
import dev.prozilla.pine.common.asset.style.selector.Selector;
import dev.prozilla.pine.common.asset.style.selector.SelectorParser;
import dev.prozilla.pine.common.event.Event;
import dev.prozilla.pine.common.event.EventDispatcher;
import dev.prozilla.pine.common.event.EventDispatcherProvider;
import dev.prozilla.pine.common.event.EventListener;
import dev.prozilla.pine.common.math.dimension.DimensionBase;
import dev.prozilla.pine.common.math.dimension.DualDimension;
import dev.prozilla.pine.common.math.dimension.QuadDimension;
import dev.prozilla.pine.common.math.vector.Vector2f;
import dev.prozilla.pine.common.math.vector.Vector2i;
import dev.prozilla.pine.common.math.vector.Vector4f;
import dev.prozilla.pine.common.property.Property;
import dev.prozilla.pine.common.property.adaptive.AdaptiveProperty;
import dev.prozilla.pine.common.property.animated.transitioned.TransitionedProperty;
import dev.prozilla.pine.common.property.style.StyledProperty;
import dev.prozilla.pine.common.system.Color;
import dev.prozilla.pine.common.util.StringUtils;
import dev.prozilla.pine.core.component.Component;
import dev.prozilla.pine.core.component.ComponentQuery;
import dev.prozilla.pine.core.component.animation.AnimationData;
import dev.prozilla.pine.core.component.ui.style.LineStyle;
import dev.prozilla.pine.core.component.ui.style.NodeStyle;
import dev.prozilla.pine.core.entity.Entity;
import dev.prozilla.pine.core.entity.prefab.Prefab;
import dev.prozilla.pine.core.entity.prefab.ui.NodePrefab;
import dev.prozilla.pine.core.rendering.mesh.Line;
import dev.prozilla.pine.core.state.input.CursorType;

import java.util.*;
import java.util.function.BiConsumer;

/**
 * Component for nodes that make up the user interface.
 *
 * <p>Nodes are similar to HTML elements and the <a href="https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Styling_basics/Box_model">CSS box model</a>.</p>
 */
// TODO: Split everything into 4 sides (padding, margin, border, etc.)
public class Node extends Component implements EventDispatcherProvider<NodeEvent.Type, Node, NodeEvent> {
	
	// Current state
	public Vector2f currentPosition;
	public Vector2f currentInnerSize;
	public Vector2f currentOuterSize;
	public Vector2f offset;
	public boolean cursorHit;
	public boolean readyToRender;
	public int iterations;
	
	// Attributes
	public Position position;
	public QuadDimension inset;
	/** If true, allows the cursor to pass through this element. */
	public boolean passThrough;
	/** If true, this node won't be rendered by the node rendering system. */
	public boolean controlledRender;
	public int tabIndex;
	public boolean autoFocus;
	public boolean alwaysVisibleFocus;
	public String pseudoName;
	private final Map<String, String> attributes;
	
	// Style
	public NodeStyle nodeStyle;
	public Color color;
	public Color backgroundColor;
	public DualDimension size;
	public QuadDimension padding;
	public QuadDimension margin;
	public CursorType cursor;
	public BoxSizing boxSizing;
	
	// Border style
	public DimensionBase borderWidth;
	public Color borderColor;
	public TextureAsset borderImage;
	public Vector4f borderImageSlice;
	public boolean borderImageSliceFill;
	public LineStyle borderStyle;
	
	// Outline style
	public DimensionBase outlineWidth;
	public Color outlineColor;
	public LineStyle outlineStyle;
	public DimensionBase outlineOffset;
	
	// Meshes
	public Line borderMesh;
	public Line outlineMesh;
	
	public String htmlTag;
	public final Set<String> classes;
	public final Set<String> modifiers;
	
	// Hierarchy
	public NodeRoot root;
	public Node parent;
	public final List<Node> children;
	public final Map<String, Node> pseudoElements;
	
	private final NodeEventDispatcher eventDispatcher;
	
	// Defaults
	public static final Color DEFAULT_COLOR = Color.white();
	public static final Color DEFAULT_BACKGROUND_COLOR = Color.transparent();
	public static final Color DEFAULT_BORDER_COLOR = Color.transparent();
	public static final Color DEFAULT_OUTLINE_COLOR = Color.transparent();
	public static final Position DEFAULT_POSITION = Position.RELATIVE;
	public static final BoxSizing DEFAULT_BOX_SIZING = BoxSizing.CONTENT_BOX;
	
	// Modifiers
	public static final String HOVER_MODIFIER = "hover";
	public static final String FOCUS_MODIFIER = "focus";
	public static final String FOCUS_VISIBLE_MODIFIER = "focus-visible";
	
	// Attributes
	public static final String CLASS_ATTRIBUTE = "class";
	public static final String ID_ATTRIBUTE = "id";
	public static final String TYPE_ATTRIBUTE = "type";
	public static final String TITLE_ATTRIBUTE = "title";
	public static final String REL_ATTRIBUTE = "rel";
	public static final String HREF_ATTRIBUTE = "href";
	public static final String VALUE_ATTRIBUTE = "value";
	
	// HTML tags
	public static final String PARAGRAPH_TAG = "p";
	public static final String ANCHOR_TAG = "a";
	public static final String HEADING_1_TAG = "h1";
	public static final String HEADING_2_TAG = "h2";
	public static final String HEADING_3_TAG = "h3";
	public static final String HEADING_4_TAG = "h4";
	public static final String HEADING_5_TAG = "h5";
	public static final String HEADING_6_TAG = "h6";
	public static final String BUTTON_TAG = "button";
	public static final String INPUT_TAG = "input";
	public static final String IMAGE_TAG = "img";
	public static final String DIV_TAG = "div";
	public static final String SPAN_TAG = "span";
	public static final String HTML_TAG = "html";
	public static final String HEAD_TAG = "head";
	public static final String STYLE_TAG = "style";
	public static final String LINK_TAG = "link";
	public static final String HEADER_TAG = "header";
	public static final String BODY_TAG = "body";
	public static final String FOOTER_TAG = "footer";
	public static final String TITLE_TAG = "title";
	
	private static final SelectorParser selectorParser = new SelectorParser();
	
	public Node() {
		currentPosition = new Vector2f();
		currentInnerSize = new Vector2f();
		currentOuterSize = new Vector2f();
		offset = new Vector2f();
		cursorHit = false;
		readyToRender = false;
		iterations = 0;
		
		position = DEFAULT_POSITION;
		passThrough = false;
		controlledRender = false;
		tabIndex = -1;
		autoFocus = false;
		alwaysVisibleFocus = false;
		attributes = new HashMap<>();
		
		boxSizing = DEFAULT_BOX_SIZING;
		
		classes = new HashSet<>();
		modifiers = new HashSet<>();
		
		eventDispatcher = new NodeEventDispatcher();
		children = new ArrayList<>();
		pseudoElements = new HashMap<>();
	}
	
	@Override
	protected void onEntityChange(Entity oldEntity, Entity newEntity) {
		if (oldEntity != null) {
			oldEntity.removeListener(Entity.EventType.PARENT_UPDATE, this::handleParentChange);
			oldEntity.removeListener(Entity.EventType.CHILDREN_UPDATE, this::handleChildrenChange);
		}
		if (entity != null) {
			entity.addListener(Entity.EventType.PARENT_UPDATE, this::handleParentChange);
			entity.addListener(Entity.EventType.CHILDREN_UPDATE, this::handleChildrenChange);
		}
	}
	
	public void updateHierarchy() {
		handleParentChange(null);
		handleChildrenChange(null);
	}
	
	private void handleParentChange(Event<Entity.EventType, Entity> event) {
		parent = entity.getComponentAbove(Node.class, ComponentQuery.SHALLOW);
		invalidateSelector();
	}
	
	private void handleChildrenChange(Event<Entity.EventType, Entity> event) {
		children.clear();
		children.addAll(entity.getComponentsBelow(Node.class));
		for (Node childNode : children) {
			childNode.parent = this;
			if (nodeStyle != null) {
				childNode.addStyleSheets(nodeStyle.getStyleSheets());
			}
		}
		invalidateSelector();
	}
	
	public void updateBorderMesh() {
		float borderWidth = getBorderWidth();
		if (borderWidth <= 0 || borderColor == null) {
			borderMesh = null;
			return;
		}
		
		if (borderMesh == null) {
			borderMesh = new Line();
		}
		
		borderMesh.setThickness(new float[]{ borderWidth });
		borderMesh.setClosed(true);
		
		float x = borderWidth / 2f;
		float y = borderWidth / 2f;
		float width = currentInnerSize.x - borderWidth;
		float height = currentInnerSize.y - borderWidth;
		borderMesh.setPoints(Line.pointsOnRect(x, y, width, height));
	}
	
	public void updateOutlineMesh() {
		float outlineWidth = getOutlineWidth();
		if (outlineWidth <= 0 || outlineColor == null) {
			outlineMesh = null;
			return;
		}
		
		if (outlineMesh == null) {
			outlineMesh = new Line();
		}
		
		outlineMesh.setThickness(new float[]{ outlineWidth });
		outlineMesh.setClosed(true);
		
		float offset = getOutlineOffset();
		float x = outlineWidth / -2f - offset;
		float y = outlineWidth / -2f - offset;
		float width = currentInnerSize.x + outlineWidth + offset * 2f;
		float height = currentInnerSize.y + outlineWidth + offset * 2f;
		outlineMesh.setPoints(Line.pointsOnRect(x, y, width, height));
	}
	
	/**
	 * Checks if a point is inside this rectangle.
	 * @return True if the point is inside the rectangle
	 */
	public boolean isInside(Vector2i point) {
		return isInside(point.x, point.y);
	}
	
	/**
	 * Checks if a point is inside this rectangle.
	 * @param x X position
	 * @param y Y position
	 * @return True if the point is inside the rectangle
	 */
	public boolean isInside(int x, int y) {
		return isInsideRect(x, y, currentPosition, currentInnerSize);
	}
	
	public NodeContext getContext() {
		LayoutNode layoutNode = entity.getComponentAbove(LayoutNode.class);
		if (layoutNode != null) {
			return layoutNode;
		}
		
		return getRoot();
	}
	
	public boolean isOutOfFlow() {
		return position == Position.ABSOLUTE || position == Position.FIXED;
	}
	
	public boolean isInLayout() {
		LayoutNode layoutNode = entity.getComponentAbove(LayoutNode.class, ComponentQuery.SHALLOW);
		
		if (layoutNode == null) {
			return false;
		}
		
		return layoutNode.arrangeChildren;
	}
	
	public boolean isInTooltip() {
		return entity != null && getComponentAbove(TooltipNode.class) != null;
	}
	
	/**
	 * Gets the node root of this node.
	 * @throws IllegalStateException When this entity is not a child of an entity with a node root component.
	 */
	public NodeRoot getRoot() throws IllegalStateException {
		if (root != null) {
			return root;
		}
		
		NodeRoot nodeRoot = entity.getComponentAbove(NodeRoot.class);
		
		if (nodeRoot == null) {
			throw new IllegalStateException("node must be a child of a node root: " + entity);
		}
		
		root = nodeRoot;
		return nodeRoot;
	}
	
	public boolean hasTopInset() {
		return inset != null && isInsetSpecified(inset.y);
	}
	
	public boolean hasBottomInset() {
		return inset != null && isInsetSpecified(inset.w);
	}
	
	public boolean hasLeftInset() {
		return inset != null && isInsetSpecified(inset.x);
	}
	
	public boolean hasRightInset() {
		return inset != null && isInsetSpecified(inset.z);
	}
	
	private static boolean isInsetSpecified(DimensionBase dimension) {
		return dimension != null && !dimension.isAuto();
	}
	
	public float getTopInset() {
		return inset != null ? inset.computeY(this) : 0;
	}
	
	public float getBottomInset() {
		return inset != null ? inset.computeW(this) : 0;
	}
	
	public float getLeftInset() {
		return inset != null ? inset.computeX(this) : 0;
	}
	
	public float getRightInset() {
		return inset != null ? inset.computeZ(this) : 0;
	}
	
	public float getTotalWidth() {
		return getBoxWidth() + getMarginLeft() + getMarginRight();
	}
	
	public float getTotalHeight() {
		return getBoxHeight() + getMarginTop() + getMarginBottom();
	}
	
	public float getWidth() {
		return size != null ? size.computeX(this) : 0;
	}
	
	public float getHeight() {
		return size != null ? size.computeY(this) : 0;
	}
	
	public float getBoxWidth() {
		return getContentWidth() + getBoxLeft() + getBoxRight();
	}
	
	public float getBoxHeight() {
		return getContentHeight() + getBoxTop() + getBoxBottom();
	}
	
	public float getContentWidth() {
		float width = getWidth();
		return boxSizing == BoxSizing.BORDER_BOX ? Math.max(0, width - getBoxLeft() - getBoxRight()) : width;
	}
	
	public float getContentHeight() {
		float height = getHeight();
		return boxSizing == BoxSizing.BORDER_BOX ? Math.max(0, height - getBoxTop() - getBoxBottom()) : height;
	}
	
	public float getBoxTop() {
		return getPaddingTop() + getBorderWidth();
	}
	
	public float getBoxBottom() {
		return getPaddingBottom() + getBorderWidth();
	}
	
	public float getBoxLeft() {
		return getPaddingLeft() + getBorderWidth();
	}
	
	public float getBoxRight() {
		return getPaddingRight() + getBorderWidth();
	}
	
	public float getPaddingTop() {
		return padding != null ? padding.computeY(this) : 0;
	}
	
	public float getPaddingBottom() {
		return padding != null ? padding.computeW(this) : 0;
	}
	
	public float getPaddingLeft() {
		return padding != null ? padding.computeX(this) : 0;
	}
	
	public float getPaddingRight() {
		return padding != null ? padding.computeZ(this) : 0;
	}
	
	public float getX() {
		return getMarginLeft() + offset.x;
	}
	
	public float getY() {
		return getMarginBottom() + offset.y;
	}
	
	public float getMarginTop() {
		return margin != null ? margin.computeY(this) : 0;
	}
	
	public float getMarginBottom() {
		return margin != null ? margin.computeW(this) : 0;
	}
	
	public float getMarginLeft() {
		return margin != null ? margin.computeX(this) : 0;
	}
	
	public float getMarginRight() {
		return margin != null ? margin.computeZ(this) : 0;
	}
	
	public float getBorderWidth() {
		return borderWidth != null && borderStyle != LineStyle.NONE ? borderWidth.compute(this, true) : 0;
	}
	
	public float getOutlineWidth() {
		return outlineWidth != null && outlineStyle != LineStyle.NONE ? outlineWidth.compute(this, true) : 0;
	}
	
	public float getOutlineOffset() {
		return outlineOffset != null ? outlineOffset.compute(this, true) : 0;
	}
	
	public boolean isAutoMarginTop() {
		return margin != null && margin.y != null && margin.y.isAuto();
	}
	
	public boolean isAutoMarginBottom() {
		return margin != null && margin.w != null && margin.w.isAuto();
	}
	
	public boolean isAutoMarginLeft() {
		return margin != null && margin.x != null && margin.x.isAuto();
	}
	
	public boolean isAutoMarginRight() {
		return margin != null && margin.z != null && margin.z.isAuto();
	}
	
	@Override
	public EventDispatcher<NodeEvent.Type, Node, NodeEvent> getEventDispatcher() {
		return eventDispatcher;
	}
	
	public void toggleClass(String className) {
		toggleClass(className, classes.contains(className));
	}
	
	public void toggleClass(String className, boolean active) {
		if (active) {
			addClass(className);
		} else {
			removeClass(className);
		}
	}
	
	public void addClass(String className) {
		if (classes.add(className)) {
			invalidateSelector();
		}
	}
	
	public void removeClass(String className) {
		if (classes.remove(className)) {
			invalidateSelector();
		}
	}
	
	public void toggleModifier(String modifier) {
		toggleClass(modifier, modifiers.contains(modifier));
	}
	
	public void toggleModifier(String modifier, boolean active) {
		if (active) {
			addModifier(modifier);
		} else {
			removeModifier(modifier);
		}
	}
	
	public void addModifier(String modifier) {
		if (modifiers.add(modifier)) {
			invalidateSelector();
		}
	}
	
	public void removeModifier(String modifier) {
		if (modifiers.remove(modifier)) {
			invalidateSelector();
		}
	}
	
	public Node getPseudoElement(String name) {
		return pseudoElements.get(name);
	}
	
	public Node addPseudoElement(String name) {
		return addPseudoElement(name, new NodePrefab());
	}
	
	public Node addPseudoElement(String name, Prefab pseudoPrefab) {
		pseudoPrefab.setName(StringUtils.capitalize(name));
		return addPseudoElement(name, getEntity().addChild(pseudoPrefab));
	}
	
	public Node addPseudoElement(String name, Entity pseudoChild) {
		Node pseudoElement = pseudoChild.getComponent(Node.class);
		if (pseudoElement == null) {
			return null;
		}
		addPseudoElement(name, pseudoElement);
		return pseudoElement;
	}
	
	public void addPseudoElement(String name, Node pseudoElement) {
		Node previous = pseudoElements.put(name, pseudoElement);
		if (previous == pseudoElement) {
			return;
		}
		if (previous != null) {
			getEntity().removeChild(previous.getEntity());
		}
		pseudoElement.pseudoName = name;
		pseudoElement.controlledRender = true;
		getEntity().addChild(pseudoElement.getEntity());
		if (nodeStyle != null) {
			pseudoElement.addStyleSheets(nodeStyle.getStyleSheets());
		}
		pseudoElement.updateHierarchy();
	}
	
	public void removePseudoElement(String name) {
		Node pseudoElement = pseudoElements.remove(name);
		if (pseudoElement != null) {
			getEntity().removeChild(pseudoElement.getEntity());
		}
	}
	
	public boolean isPseudoElement() {
		return pseudoName != null;
	}
	
	public void addStyleSheets(Set<? extends StyleSheet> styleSheets) {
		for (StyleSheet styleSheet : styleSheets) {
			addStyleSheet(styleSheet);
		}
	}
	
	public void addStyleSheet(StyleSheet styleSheet) {
		requireNodeStyle().applyStyleSheet(styleSheet);
	}
	
	public Set<StyleSheet> getStyleSheets() {
		NodeStyle nodeStyle = this.nodeStyle;
		if (nodeStyle == null) {
			nodeStyle = getEntity().getComponent(NodeStyle.class);
		}
		return nodeStyle != null ? nodeStyle.getStyleSheets() : null;
	}
	
	public NodeStyle requireNodeStyle() {
		if (nodeStyle == null) {
			nodeStyle = getEntity().getOrAddComponent(NodeStyle.class, () -> {
				AnimationData animationData = getEntity().getOrAddComponent(AnimationData.class, AnimationData::new);
				return new NodeStyle(animationData, this);
			});
		}
		return nodeStyle;
	}
	
	public void overwriteMargin(QuadDimension margin) {
		this.margin = margin;
		overwriteStyle(NodeStyle::setMarginProperty);
	}
	
	public void overwritePadding(QuadDimension padding) {
		this.padding = padding;
		overwriteStyle(NodeStyle::setPaddingProperty);
	}
	
	public void overwriteSize(DualDimension size) {
		this.size = size;
		overwriteStyle(NodeStyle::setWidthProperty);
		overwriteStyle(NodeStyle::setHeightProperty);
	}
	
	private <T, P extends Property<T>, A extends AdaptiveProperty<T, P>, R extends TransitionedProperty<T>, S extends StyledProperty<T, P, A, R>> void overwriteStyle(BiConsumer<NodeStyle, S> setter) {
		NodeStyle nodeStyle = getComponent(NodeStyle.class);
		if (nodeStyle != null) {
			setter.accept(nodeStyle, null);
		}
	}
	
	public String getTooltipText() {
		return getAttribute(TITLE_ATTRIBUTE);
	}
	
	public void setBorderImage(TextureAsset borderImage) {
		this.borderImage = Holdable.swap(this.borderImage, borderImage);
	}
	
	public void setTooltipText(String text) {
		setAttribute(TITLE_ATTRIBUTE, text);
	}
	
	public boolean hasAttribute(String name) {
		return getAttribute(name) != null;
	}
	
	public String getAttribute(String name) {
		return switch (name) {
			case CLASS_ATTRIBUTE -> {
				if (classes.isEmpty()) {
					yield null;
				}
				StringJoiner stringJoiner = new StringJoiner(" ");
				for (String className : classes) {
					stringJoiner.add(className);
				}
				yield stringJoiner.toString();
			}
			case ID_ATTRIBUTE -> getId();
			default -> attributes.get(name);
		};
	}
	
	public void setAttributes(Map<String, String> attributes) {
		if (attributes != null) {
			for (Map.Entry<String, String> attribute : attributes.entrySet()) {
				setAttribute(attribute.getKey(), attribute.getValue());
			}
		}
	}
	
	public void setAttribute(String name, String value) {
		switch (StringUtils.toLowerCase(name)) {
			case CLASS_ATTRIBUTE -> {
				classes.clear();
				if (value != null) {
					classes.addAll(Arrays.asList(value.split("\\s+")));
				}
				invalidateSelector();
			}
			case ID_ATTRIBUTE -> setId(value);
			case null -> {}
			default -> attributes.put(name, value);
		}
	}
	
	public String getId() {
		return entity.tag;
	}
	
	public void setId(String id) {
		if (Objects.equals(entity.tag, id)) {
			return;
		}
		
		entity.tag = id;
		invalidateSelector();
	}
	
	private void invalidateSelector() {
		invoke(NodeEvent.Type.SELECTOR_CHANGE);
	}
	
	public void click() {
		invoke(NodeEvent.Type.CLICK);
	}
	
	public void focus() {
		if (getRoot().focusNode(this, false)) {
			invoke(NodeEvent.Type.FOCUS);
		}
	}
	
	public boolean isFocused() {
		Node focusedNode = getRoot().getFocusedNode();
		return focusedNode != null && focusedNode.equals(this) && isActive();
	}
	
	public boolean canBeRendered() {
		return readyToRender && !controlledRender;
	}
	
	public EventListener<NodeEvent> onClick(EventListener<NodeEvent> listener) {
		return addListener(NodeEvent.Type.CLICK, listener);
	}
	
	public void invoke(NodeEvent.Type type) {
		invoke(type, this);
	}
	
	@Override
	public void destroy() {
		if (root == null) {
			root = entity.getComponentAbove(NodeRoot.class);
		}
		if (root != null) {
			root.removeNode(this);
		}
		super.destroy();
		borderImage = Holdable.drop(borderImage);
		eventDispatcher.destroy();
	}
	
	/**
	 * Finds the first node with the given ID.
	 * @param id The ID of the node
	 * @return The first node with the given ID, or {@code null} if there isn't one.
	 */
	public Node getNodeById(String id) {
		return querySelector(new IdSelector(id));
	}
	
	/**
	 * Finds the first node that matches the given selector.
	 * @param selector The selector
	 * @return The first node that matches the given selector.
	 */
	public Node querySelector(String selector) {
		if (!selectorParser.parse(selector)) {
			selectorParser.printError(getLogger());
			return null;
		} else {
			return querySelector(selectorParser.getResult());
		}
	}
	
	/**
	 * Finds the first node that matches the given selector.
	 * @param selector The selector
	 * @return The first node that matches the given selector.
	 */
	public Node querySelector(Selector selector) {
		return selector != null ? selector.query(this) : null;
	}
	
	/**
	 * Finds all nodes that match the given selector.
	 * @param selector The selector
	 * @return All nodes that match the given selector.
	 */
	public List<Node> querySelectorAll(String selector) {
		if (!selectorParser.parse(selector)) {
			selectorParser.printError(getLogger());
			return new ArrayList<>();
		} else {
			return querySelectorAll(selectorParser.getResult());
		}
	}
	
	/**
	 * Finds all nodes that match the given selector.
	 * @param selector The selector
	 * @return All nodes that match the given selector.
	 */
	public List<Node> querySelectorAll(Selector selector) {
		List<Node> out = new ArrayList<>();
		if (selector != null) {
			selector.queryAll(this, out);
		}
		return out;
	}
	
	/**
	 * Checks if a point is inside a given rectangle.
	 * @param rectPosition Position of the rectangle
	 * @param rectSize Size of the rectangle
	 * @return True if the point is inside the rectangle
	 */
	public static boolean isInsideRect(Vector2f point, Vector2f rectPosition, Vector2f rectSize) {
		return isInsideRect(point.x, point.y, rectPosition, rectSize);
	}
	
	/**
	 * Checks if a point is inside a given rectangle.
	 * @param rectPosition Position of the rectangle
	 * @param rectSize Size of the rectangle
	 * @return True if the point is inside the rectangle
	 */
	public static boolean isInsideRect(float x, float y, Vector2f rectPosition, Vector2f rectSize) {
		return x >= rectPosition.x && x < rectPosition.x + rectSize.x
			       && y >= rectPosition.y && y < rectPosition.y + rectSize.y;
	}
	
	public enum Position {
		STATIC("static"),
		RELATIVE("relative"),
		FIXED("fixed"),
		ABSOLUTE("absolute");
		
		private final String string;
		
		Position(String string) {
			this.string = string;
		}
		
		@Override
		public String toString() {
			return string;
		}
		
	}
	
	public enum BoxSizing {
		BORDER_BOX("border-box"),
		CONTENT_BOX("content-box");
		
		private final String string;
		
		BoxSizing(String string) {
			this.string = string;
		}
		
		@Override
		public String toString() {
			return string;
		}
		
	}
	
}
