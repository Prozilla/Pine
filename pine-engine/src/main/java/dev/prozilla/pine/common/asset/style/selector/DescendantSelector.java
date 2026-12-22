package dev.prozilla.pine.common.asset.style.selector;

import dev.prozilla.pine.core.component.ui.Node;
import org.jetbrains.annotations.NotNull;

/**
 * A selector that matches elements that are descendants of an element matching another selector.
 */
public class DescendantSelector extends Selector {
	
	private final Selector ancestorSelector;
	private final Selector descendantSelector;
	
	public DescendantSelector(Selector ancestorSelector, Selector descendantSelector) {
		this.ancestorSelector = ancestorSelector;
		this.descendantSelector = descendantSelector;
	}
	
	@Override
	public boolean matches(Node node) {
		if (!descendantSelector.matches(node)) {
			return false;
		}
		
		Node ancestor = node.parent;
		while (ancestor != null) {
			if (ancestorSelector.matches(ancestor)) {
				return true;
			}
			ancestor = ancestor.parent;
		}
		
		return false;
	}
	
	@Override
	public int getSpecificity(Node node) {
		int specificity = descendantSelector.getSpecificity(node);
		Node ancestor = node.parent;
		while (ancestor != null) {
			if (ancestorSelector.matches(ancestor)) {
				return ancestorSelector.getSpecificity(ancestor) + specificity;
			}
			ancestor = ancestor.parent;
		}
		return specificity;
	}
	
	@Override
	public @NotNull String toString() {
		return String.format("%s %s", ancestorSelector, descendantSelector);
	}
	
	@Override
	public boolean equals(Selector other) {
		if (!(other instanceof DescendantSelector otherDescendantSelector)) {
			return false;
		}
		
		return descendantSelector.equals(otherDescendantSelector.descendantSelector) && ancestorSelector.equals(otherDescendantSelector.ancestorSelector);
	}
	
}
