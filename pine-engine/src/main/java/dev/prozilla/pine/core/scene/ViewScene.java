package dev.prozilla.pine.core.scene;

import dev.prozilla.pine.common.asset.pool.AssetPools;
import dev.prozilla.pine.common.asset.style.StyleSheet;
import dev.prozilla.pine.common.asset.view.Controller;
import dev.prozilla.pine.common.asset.view.View;
import dev.prozilla.pine.core.component.ui.Node;
import dev.prozilla.pine.core.component.ui.NodeRoot;
import dev.prozilla.pine.core.component.ui.ViewNode;
import dev.prozilla.pine.core.entity.Entity;
import dev.prozilla.pine.core.entity.prefab.Prefab;
import dev.prozilla.pine.core.entity.prefab.ui.NodeRootPrefab;

public class ViewScene extends Scene {
	
	protected String viewPath;
	protected View view;
	protected NodeRoot nodeRoot;
	protected Node viewNode;
	protected String styleSheetPath;
	protected boolean hotStyleSheet;
	protected StyleSheet styleSheet;
	protected Controller controller;
	
	public ViewScene(String viewPath, String styleSheetPath) {
		this(viewPath);
		setStyleSheet(styleSheetPath);
	}
	
	public ViewScene(String viewPath, String styleSheetPath, boolean hot) {
		this(viewPath);
		setStyleSheet(styleSheetPath, hot);
	}
	
	public ViewScene(String viewPath) {
		super(viewPath);
		this.viewPath = viewPath;
	}
	
	public ViewScene(View view, StyleSheet styleSheet) {
		this(view);
		setStyleSheet(styleSheet);
	}
	
	public ViewScene(View view) {
		super(view.name);
		this.view = view;
	}
	
	@Override
	protected void load(Prefab cameraPrefab) throws IllegalStateException {
		super.load(cameraPrefab);
		
		if (viewPath != null) {
			view = AssetPools.views.load(viewPath);
		}
		if (styleSheetPath != null) {
			styleSheet = AssetPools.styleSheets.load(styleSheetPath, hotStyleSheet);
		}
		
		if (view.name != null) {
			name = view.name;
			getConfig().window.title.setValue(view.name);
		}
		
		NodeRootPrefab rootPrefab = new NodeRootPrefab();
		
		Entity root = addEntity(rootPrefab);
		Entity instance = view.instantiate(root);
		if (styleSheet != null) {
			instance.getComponent(Node.class).addStyleSheet(styleSheet);
		}
		if (controller != null) {
			ViewNode node = instance.getComponent(ViewNode.class);
			node.controller = node.controller != null ? node.controller.then(controller) : controller;
		}
		nodeRoot = root.getComponent(NodeRoot.class);
	}
	
	public ViewScene setStyleSheet(String path) {
		return setStyleSheet(path, false);
	}
	
	public ViewScene setStyleSheet(String path, boolean hot) {
		styleSheetPath = path;
		hotStyleSheet = hot;
		styleSheet = null;
		return this;
	}
	
	public ViewScene setStyleSheet(StyleSheet styleSheet) {
		styleSheetPath = null;
		this.styleSheet = styleSheet;
		return this;
	}
	
	public ViewScene addController(Controller controller) {
		if (controller != null) {
			this.controller = this.controller != null ? this.controller.then(controller) : controller;
		}
		return this;
	}
	
	public NodeRoot getRoot() {
		return nodeRoot;
	}
	
	public Node getView() {
		if (viewNode != null || nodeRoot == null || nodeRoot.getFirstChild() == null) {
			return viewNode;
		}
		
		viewNode = nodeRoot.getFirstChild().getComponent(Node.class);
		return viewNode;
	}
	
	@Override
	public void destroy() {
		super.destroy();
		nodeRoot = null;
		viewNode = null;
		if (viewPath != null) {
			view = null;
		}
		if (styleSheetPath != null) {
			styleSheet = null;
		}
	}
	
}
