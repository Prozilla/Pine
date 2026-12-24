package dev.prozilla.pine.common.asset.view;

import dev.prozilla.pine.common.Holdable;
import dev.prozilla.pine.common.asset.Asset;
import dev.prozilla.pine.common.asset.pool.AssetPools;
import dev.prozilla.pine.common.asset.style.StyleSheet;
import dev.prozilla.pine.core.component.ui.ViewNode;
import dev.prozilla.pine.core.entity.Entity;
import dev.prozilla.pine.core.entity.prefab.ui.NodePrefab;
import dev.prozilla.pine.core.scene.Scene;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

public class View implements Asset {
	
	public NodePrefab prefab;
	public String name;
	public String path;
	public Controller controller;
	
	private final Set<StyleSheet> styleSheets;
	private int holderCount;
	
	public View(NodePrefab prefab) {
		this(prefab, null);
	}
	
	public View(NodePrefab prefab, String name) {
		this(prefab, name, null);
	}
	
	public View(NodePrefab prefab, String name, String path) {
		this.prefab = prefab;
		this.name = name;
		this.path = path;
		
		styleSheets = new LinkedHashSet<>();
		if (prefab != null) {
			holdStyleSheets(prefab.getStyleSheets());
		}
	}
	
	public void addStyleSheets(Collection<? extends StyleSheet> styleSheets) {
		if (styleSheets == null) {
			return;
		}
		if (prefab != null) {
			prefab.addStyleSheets(styleSheets);
		}
		holdStyleSheets(styleSheets);
	}
	
	private void holdStyleSheets(Collection<? extends StyleSheet> styleSheets) {
		if (styleSheets == null) {
			return;
		}
		for (StyleSheet styleSheet : styleSheets) {
			if (styleSheet != null && this.styleSheets.add(styleSheet)) {
				styleSheet.hold();
			}
		}
	}
	
	/**
	 * Adds this view to a parent entity.
	 * @param parent The parent entity
	 * @return The new instance of this view.
	 */
	public Entity instantiate(Entity parent) {
		return load(parent.addChild(prefab));
	}
	
	/**
	 * Adds this view to a scene.
	 * @return The new instance of this view.
	 */
	public Entity instantiate(Scene scene) {
		return load(scene.addEntity(prefab));
	}
	
	private Entity load(Entity entity) {
		entity.addComponent(new ViewNode(this, controller));
		return entity;
	}
	
	public void addController(Controller controller) {
		if (controller != null) {
			this.controller = this.controller != null ? this.controller.then(controller) : controller;
		}
	}
	
	@Override
	public String getPath() {
		return path;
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
		AssetPools.views.remove(this);
		for (StyleSheet styleSheet : styleSheets) {
			Holdable.drop(styleSheet);
		}
		styleSheets.clear();
	}
	
}
