package dev.prozilla.pine.common.asset.style;

import dev.prozilla.pine.common.Printable;
import dev.prozilla.pine.common.asset.style.selector.Selector;
import dev.prozilla.pine.core.component.ui.Node;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * A rule that defines the value of a styled property of any node that matches its selector.
 * @param <T> The type of the property
 */
public class StyleRule<T> implements Printable {
	
	protected final Selector selector;
	protected final T value;
	protected final boolean isDefault;
	
	/**
	 * @param value The value this rule assigns to styled properties of elements that match its selector
	 */
	public StyleRule(Selector selector, T value, boolean isDefault) {
		this.selector = selector;
		this.value = value;
		this.isDefault = isDefault;
	}
	
	public Selector getSelector() {
		return selector;
	}
	
	public T apply(T previousValue) {
		return getValue();
	}
	
	public T getValue() {
		return value;
	}
	
	public boolean isDefault() {
		return isDefault;
	}
	
	/**
	 * Checks whether this rule applies to a given node.
	 * @param node The node
	 * @return True if the selectors of this rule matches the node.
	 */
	public boolean matches(Node node) {
		return selector.matches(node);
	}
	
	/**
	 * Returns the specificity of the selector of this rule.
	 * @return The specificity of the selector.
	 */
	public int getSpecificity(Node node) {
		return selector.getSpecificity(node);
	}
	
	public String formatProperty(StyledPropertyKey<?> key) {
		return String.format("%s: %s;", key, value);
	}
	
	@Override
	public boolean equals(Object object) {
		return object == this || (object != null && object.getClass() == getClass() && equals((StyleRule<?>)object));
	}
	
	public boolean equals(StyleRule<?> rule) {
		return rule != null && rule.isDefault == isDefault && Objects.equals(rule.selector, selector) && Objects.equals(rule.value, value);
	}
	
	@Override
	public int hashCode() {
		return Objects.hash(selector, value, isDefault);
	}
	
	@Override
	public @NotNull String toString() {
		return String.format("%s { %s }", selector, value);
	}
	
	
}
