package dev.prozilla.pine.common.property.style;

import dev.prozilla.pine.common.Animatable;
import dev.prozilla.pine.common.Printable;
import dev.prozilla.pine.common.asset.style.Style;
import dev.prozilla.pine.common.asset.style.StyleRule;
import dev.prozilla.pine.common.asset.style.StyleSheet;
import dev.prozilla.pine.common.asset.style.StyledPropertyKey;
import dev.prozilla.pine.common.property.Property;
import dev.prozilla.pine.common.property.adaptive.AdaptiveProperty;
import dev.prozilla.pine.common.property.animated.AnimationCurve;
import dev.prozilla.pine.common.property.animated.transitioned.TransitionedProperty;
import dev.prozilla.pine.common.util.checks.Checks;
import dev.prozilla.pine.core.component.ui.Node;
import dev.prozilla.pine.core.component.ui.NodeEvent;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.StringJoiner;

/**
 * A property used to style nodes based on a set of rules.
 *
 * <p>If a transition rule applies to this property, it will start a transition whenever its value changes.</p>
 */
// TODO: Optimize list of rules (delete and merge)
public abstract class StyledProperty<T, P extends Property<T>, A extends AdaptiveProperty<T, P>, R extends TransitionedProperty<T>> implements Property<T>, Animatable, Printable {
	
	protected final StyledPropertyKey<T> key;
	protected final @NotNull Node node;
	
	protected final @NotNull List<StyleRule<T>> rules;
	private List<StyleRule<T>> currentRules;
	protected A adaptiveProperty;
	private final @NotNull A fallbackProperty;
	
	protected final @NotNull List<StyleRule<AnimationCurve>> transitionRules;
	private StyleRule<AnimationCurve> currentTransitionRule;
	private R transitionedProperty;
	
	private List<StyleSheet> sources;
	
	/**
	 * Creates a styled property without any transitions.
	 * @param node The node this property belongs to
	 * @param rules The rules that determine the value of this property
	 * @param defaultValue The initial value of this property. Also used when no rule is applied.
	 */
	public StyledProperty(StyledPropertyKey<T> key, Node node, List<StyleRule<T>> rules, A defaultValue) {
		this(key, node, rules, defaultValue, null);
	}
	
	/**
	 * Creates a styled property with transitions.
	 * @param node The node this property belongs to
	 * @param rules The rules that determine the value of this property
	 * @param defaultValue The initial value of this property. Also used when no rule is applied.
	 * @param transitionRules The rules that determine how the value of this property transitions when changed
	 */
	public StyledProperty(StyledPropertyKey<T> key, Node node, List<StyleRule<T>> rules, A defaultValue, List<StyleRule<AnimationCurve>> transitionRules) {
		this.key = key;
		this.node = Checks.isNotNull(node, "node");
		this.rules = rules != null ? new ArrayList<>(rules) : new ArrayList<>();
		this.adaptiveProperty = Checks.isNotNull(defaultValue, "defaultValue");
		this.transitionRules = transitionRules != null ? new ArrayList<>(transitionRules) : new ArrayList<>();
		fallbackProperty = this.adaptiveProperty;
		
		// Re-apply style when selector changes
		node.addListener(NodeEvent.Type.SELECTOR_CHANGE, (changedNode) -> this.invalidate());
	}
	
	public void applyStyle(Style<T, ?> style) {
		if (style == null) {
			rules.clear();
			transitionRules.clear();
			invalidate();
			return;
		}
		
		setTransitionRules(style.getTransitionRules());
		setRules(style.getRules());
	}
	
	public void addRule(StyleRule<T> rule) {
		rules.add(rule);
		applyRules();
	}
	
	public void setRules(List<StyleRule<T>> rules) {
		this.rules.clear();
		this.rules.addAll(rules);
		applyRules();
	}
	
	
	public void invalidate() {
		applyTransitionRules();
		applyRules();
	}
	
	protected void applyRules() {
		List<StyleRule<T>> rules = getMatchingRules(this.rules);
		if (Objects.equals(rules, currentRules)) {
			return;
		}
		currentRules = rules;
		
		T value = getDefaultValue();
		for (StyleRule<T> rule : rules) {
			value = rule.apply(value);
		}
		
		if (transitionedProperty != null) {
			transitionedProperty.transitionToValue(value);
		} else {
			setAdaptiveProperty(createAdaptiveProperty(value));
		}
	}
	
	public T getDefaultValue() {
		return fallbackProperty.getValue();
	}
	
	public @NotNull A getFallbackProperty() {
		return fallbackProperty;
	}
	
	public StyledPropertyKey<T> getKey() {
		return key;
	}
	
	public List<StyleSheet> getSources() {
		return sources;
	}
	
	public void setSources(List<StyleSheet> sources) {
		this.sources = sources;
	}
	
	public void addTransitionRule(StyleRule<AnimationCurve> transitionRule) {
		transitionRules.add(transitionRule);
		applyTransitionRules();
	}
	
	public void setTransitionRules(List<StyleRule<AnimationCurve>> transitionRules) {
		this.transitionRules.clear();
		this.transitionRules.addAll(transitionRules);
		applyTransitionRules();
	}
	
	protected void applyTransitionRules() {
		if (!supportsTransitions()) {
			return;
		}
		
		StyleRule<AnimationCurve> transitionRule = getBestMatch(transitionRules);
		
		if (Objects.equals(transitionRule, currentTransitionRule)) {
			return;
		}
		currentTransitionRule = transitionRule;
		
		if (transitionRule == null) {
			transitionedProperty = null;
			return;
		}
		
		if (transitionedProperty == null || !transitionedProperty.getCurve().equals(transitionRule.getValue())) {
			transitionedProperty = createTransitionedProperty(adaptiveProperty.getValue(), transitionRule.getValue());
			if (transitionedProperty != null) {
				setAdaptiveProperty(createAdaptiveProperty(transitionedProperty));
			}
		}
	}
	
	abstract protected A createAdaptiveProperty(T value);
	
	abstract protected A createAdaptiveProperty(Property<T> property);
	
	abstract protected R createTransitionedProperty(T initialValue, AnimationCurve curve);
	
	public boolean supportsTransitions() {
		return true;
	}
	
	protected <U> StyleRule<U> getBestMatch(List<StyleRule<U>> rules) {
		StyleRule<U> bestMatch = null;
		int bestSpecificity = 0;
		for (StyleRule<U> rule : rules) {
			if (rule.matches(node)) {
				int specificity = rule.getSpecificity(node);
				if (bestMatch == null || (bestMatch.isDefault() && !rule.isDefault()) || (bestMatch.isDefault() == rule.isDefault() && specificity >= bestSpecificity)) {
					bestMatch = rule;
					bestSpecificity = specificity;
				}
			}
		}
		return bestMatch;
	}
	
	protected List<StyleRule<T>> getMatchingRules(List<StyleRule<T>> rules) {
		List<StyleRule<T>> matchingRules = new ArrayList<>();
		for (StyleRule<T> rule : rules) {
			if (rule.matches(node)) {
				matchingRules.add(rule);
			}
		}
		
		matchingRules.sort(this::compareRules);
		
		if (matchingRules.equals(currentRules)) {
			return currentRules;
		}
		
		return matchingRules;
	}
	
	private <U> int compareRules(StyleRule<U> ruleA, StyleRule<U> ruleB) {
		if (ruleA.isDefault() && !ruleB.isDefault()) {
			return -1;
		} else if (!ruleA.isDefault() && ruleB.isDefault()) {
			return 1;
		}
		
		return ruleA.getSpecificity(node) - ruleB.getSpecificity(node);
	}
	
	protected void setAdaptiveProperty(A adaptiveProperty) {
		if (this.adaptiveProperty == adaptiveProperty) {
			return;
		}
		
		this.adaptiveProperty = adaptiveProperty;
	}
	
	@Override
	public void restartAnimation() {
		adaptiveProperty.restartAnimation();
	}
	
	@Override
	public void updateAnimation(float deltaTime) {
		adaptiveProperty.updateAnimation(deltaTime);
	}
	
	@Override
	public T getValue() {
		return adaptiveProperty.getValue();
	}
	
	@Override
	public @NotNull String toString() {
		StringJoiner stringJoiner = new StringJoiner(" ");
		
		for (StyleRule<T> rule : rules) {
			stringJoiner.add(rule.getSelector().toString());
			stringJoiner.add("{");
			stringJoiner.add(rule.formatProperty(key));
			stringJoiner.add("}");
		}
		
		return stringJoiner.toString();
	}
	
}
