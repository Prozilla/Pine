package dev.prozilla.pine.common.asset.style;

import java.util.HashMap;
import java.util.Map;

/**
 * A unique identifier for multiple styled properties.
 */
public final class StyledPropertyShorthand {
	
	private final String name;
	private final boolean heterogeneous;
	private final StyledPropertyKey<?>[] keys;
	
	private static final Map<String, StyledPropertyShorthand> REGISTRY = new HashMap<>();
	
	public static final StyledPropertyShorthand BORDER = new StyledPropertyShorthand("border", true, StyledPropertyKey.BORDER_STYLE, StyledPropertyKey.BORDER_WIDTH, StyledPropertyKey.BORDER_COLOR);
	public static final StyledPropertyShorthand OUTLINE = new StyledPropertyShorthand("outline", true, StyledPropertyKey.OUTLINE_STYLE, StyledPropertyKey.OUTLINE_WIDTH, StyledPropertyKey.OUTLINE_COLOR);
	public static final StyledPropertyShorthand FONT = new StyledPropertyShorthand("font", true, StyledPropertyKey.FONT_SIZE, StyledPropertyKey.FONT_FAMILY);
	
	private StyledPropertyShorthand(String name, boolean heterogeneous, StyledPropertyKey<?>... keys) {
		this.name = name;
		this.heterogeneous = heterogeneous;
		this.keys = keys;
		REGISTRY.put(name, this);
	}
	
	@Override
	public String toString() {
		return name;
	}
	
	public StyledPropertyKey<?>[] getKeys() {
		return keys;
	}
	
	public boolean isHeterogeneous() {
		return heterogeneous;
	}
	
	public static StyledPropertyShorthand parse(String input) {
		return REGISTRY.get(input.toLowerCase());
	}
	
}