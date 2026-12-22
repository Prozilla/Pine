package dev.prozilla.pine.common.asset.style;

import dev.prozilla.pine.common.asset.style.selector.Selector;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * A rule that defines part of the value of a styled property of any node that matches its selector.
 * @param <P> The type of the partial value
 * @param <T> The type of the property
 */
public class PartialStyleRule<P, T> extends StyleRule<T> {
	
	protected final StyledPropertyLonghand<P, T> longhand;
	protected final P partialValue;
	
	public PartialStyleRule(Selector selector, StyledPropertyLonghand<P, T> longhand, P partialValue, boolean isDefault) {
		super(selector, null, isDefault);
		this.longhand = longhand;
		this.partialValue = partialValue;
	}
	
	@Override
	public T apply(T previousValue) {
		return longhand.apply(previousValue, partialValue);
	}
	
	@Override
	public String formatProperty(StyledPropertyKey<?> key) {
		return String.format("%s: %s;", longhand, partialValue);
	}
	
	@Override
	public boolean equals(Object object) {
		return object == this || (object instanceof PartialStyleRule<?, ?> rule && equals(rule));
	}
	
	public boolean equals(PartialStyleRule<?, ?> rule) {
		return rule != null && rule.isDefault == isDefault && Objects.equals(rule.selector, selector)
			&& Objects.equals(rule.longhand, longhand) && Objects.equals(rule.partialValue, partialValue);
	}
	
	@Override
	public int hashCode() {
		return Objects.hash(selector, longhand, partialValue, isDefault);
	}
	
	@Override
	public @NotNull String toString() {
		return String.format("%s { %s: %s }", selector, longhand, partialValue);
	}
	
}
