package dev.prozilla.pine.editor.controller;

import dev.prozilla.pine.common.asset.view.Controller;
import dev.prozilla.pine.common.property.adaptive.AdaptiveStringProperty;
import dev.prozilla.pine.common.util.function.Callback;
import dev.prozilla.pine.core.Application;
import dev.prozilla.pine.core.component.script.Script;
import dev.prozilla.pine.core.component.ui.DynamicText;
import dev.prozilla.pine.core.component.ui.Node;
import dev.prozilla.pine.core.component.ui.NodeEvent;
import dev.prozilla.pine.core.entity.Entity;
import dev.prozilla.pine.core.state.input.Input;
import dev.prozilla.pine.core.state.input.Key;
import dev.prozilla.pine.core.state.input.MouseButton;

import java.util.ArrayList;
import java.util.List;

public class HeaderController implements Controller {
	
	public static final int HEIGHT = 28;
	public static final String VIEW_PATH = "editor/view/header.html";
	
	private static final String OPEN_CLASS = "open";
	
	private final Application guest;
	private final List<MenuGroup> menus;
	private MenuGroup activeMenu;
	
	public HeaderController(Application guest) {
		this.guest = guest;
		menus = new ArrayList<>();
	}
	
	@Override
	public void load(Node view) {
		menus.clear();
		activeMenu = null;
		
		for (Node groupNode : view.querySelectorAll(".menu-group")) {
			Node trigger = groupNode.querySelector(".menu-trigger");
			Node dropdown = groupNode.querySelector(".menu-dropdown");
			if (trigger == null || dropdown == null) {
				continue;
			}
			
			MenuGroup menu = new MenuGroup(groupNode, trigger, dropdown);
			menus.add(menu);
			dropdown.getEntity().setActive(false);
			
			trigger.onClick((event) -> {
				if (activeMenu == menu) {
					closeAll();
				} else {
					openMenu(menu);
				}
			});
			
			trigger.addListener(NodeEvent.Type.SELECTOR_CHANGE, (event) -> {
				if (activeMenu != null && activeMenu != menu && trigger.cursorHit) {
					openMenu(menu);
				}
			});
		}
		
		// File menu
		registerAction(view, "exit", () -> view.getApplication().stop());
		
		// Run menu
		Node pauseButton = view.getNodeById("pause");
		if (pauseButton != null) {
			pauseButton.getEntity().addComponent(new DynamicText(AdaptiveStringProperty.adapt(
				() -> guest.isPaused() ? "Resume" : "Pause"
			)));
			registerAction(pauseButton, guest::togglePause);
		}
		registerAction(view, "reload-scene", guest::reloadScene);
		registerAction(view, "previous-scene", guest::previousScene);
		registerAction(view, "next-scene", guest::nextScene);
		
		// View menu
		registerAction(view, "fullscreen", () -> {
			view.getApplication().getWindow().setFullscreen(!view.getApplication().getWindow().isFullscreen());
		});
		
		// Dismiss open dropdown on outside click or Escape
		view.getEntity().addComponent(new Script() {
			@Override
			public void input(Input input, float deltaTime) {
				if (activeMenu == null) {
					return;
				}
				
				if (input.getKeyDown(Key.ESCAPE, true)) {
					closeAll();
					return;
				}
				
				boolean mousePressed = input.getMouseButtonDown(MouseButton.LEFT)
					|| input.getMouseButtonDown(MouseButton.RIGHT)
					|| input.getMouseButtonDown(MouseButton.MIDDLE);
				if (mousePressed && !isInsideMenuGroup(input.getCursorBlocker())) {
					closeAll();
				}
			}
		});
	}
	
	@Override
	public void unload(Node view) {
		menus.clear();
		activeMenu = null;
	}
	
	protected void registerAction(Node view, String id, Callback action) {
		registerAction(view.getNodeById(id), action);
	}
	
	protected void registerAction(Node button, Callback action) {
		if (button == null) {
			return;
		}
		button.onClick((event) -> {
			closeAll();
			action.run();
		});
	}
	
	private void openMenu(MenuGroup menu) {
		if (activeMenu == menu) {
			return;
		}
		
		closeAll();
		activeMenu = menu;
		menu.trigger.addClass(OPEN_CLASS);
		menu.dropdown.getEntity().setActive(true);
	}
	
	private void closeAll() {
		if (activeMenu == null) {
			return;
		}
		
		activeMenu.trigger.removeClass(OPEN_CLASS);
		activeMenu.dropdown.getEntity().setActive(false);
		activeMenu = null;
	}
	
	private boolean isInsideMenuGroup(Entity entity) {
		if (entity == null) {
			return false;
		}
		for (MenuGroup menu : menus) {
			Entity groupEntity = menu.group.getEntity();
			if (entity == groupEntity || entity.isDescendantOf(groupEntity)) {
				return true;
			}
		}
		return false;
	}
	
	private record MenuGroup(Node group, Node trigger, Node dropdown) {}
	
}
