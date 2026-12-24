package dev.prozilla.pine.core.state.input;

import dev.prozilla.pine.common.asset.image.Image;
import dev.prozilla.pine.common.event.Event;
import dev.prozilla.pine.common.event.EventListener;
import dev.prozilla.pine.common.math.vector.Vector2f;
import dev.prozilla.pine.common.math.vector.Vector2i;
import dev.prozilla.pine.common.util.function.Callback;
import dev.prozilla.pine.core.Application;
import dev.prozilla.pine.core.state.input.gamepad.GamepadEventType;
import dev.prozilla.pine.core.state.input.gamepad.GamepadInput;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Input proxy for guest applications that forwards host input.
 */
public class GuestInput extends Input {
	
	private Input hostInput;
	private final TextListener hostTextListener;
	private final List<TextListener> guestTextListeners;
	private final Set<Integer> guestConsumedKeys;
	private final Set<Integer> guestConsumedMouseButtons;
	private final Vector2i guestCursorPosition;
	
	private float viewportX;
	private float viewportY;
	private float viewportWidth;
	private float viewportHeight;
	private int hostHeight;
	
	private boolean hovered;
	private boolean focused;
	private CursorMode desiredCursorMode;
	
	public GuestInput(Application application) {
		super(application);
		guestTextListeners = new ArrayList<>();
		guestConsumedKeys = new HashSet<>();
		guestConsumedMouseButtons = new HashSet<>();
		guestCursorPosition = new Vector2i();
		focused = true;
		desiredCursorMode = CursorMode.NORMAL;
		
		hostTextListener = (character) -> {
			if (!focused) {
				return false;
			}
			for (TextListener listener : guestTextListeners) {
				if (listener.handle(character)) {
					return true;
				}
			}
			return false;
		};
	}
	
	public void bind(Input hostInput) {
		if (this.hostInput == hostInput) {
			return;
		}
		
		if (this.hostInput != null) {
			this.hostInput.removeTextListener(hostTextListener);
			if (focused && desiredCursorMode != CursorMode.NORMAL) {
				this.hostInput.showCursor();
			}
		}
		
		this.hostInput = hostInput;
		if (this.hostInput != null) {
			this.hostInput.addTextListener(hostTextListener);
		}
	}
	
	public void setViewport(float x, float y, float width, float height, int hostHeight) {
		viewportX = x;
		viewportY = y;
		viewportWidth = width;
		viewportHeight = height;
		this.hostHeight = hostHeight;
	}
	
	public void setHovered(boolean hovered) {
		this.hovered = hovered;
	}
	
	public boolean isHovered() {
		return hovered;
	}
	
	public void setFocused(boolean focused) {
		if (this.focused == focused) {
			return;
		}
		
		this.focused = focused;
		if (hostInput != null && desiredCursorMode != CursorMode.NORMAL) {
			hostInput.setCursorMode(focused ? desiredCursorMode : CursorMode.NORMAL);
		}
	}
	
	public boolean isFocused() {
		return focused;
	}
	
	@Override
	public void init() {
	
	}
	
	@Override
	public void input() {
		super.input();
		guestConsumedKeys.clear();
		guestConsumedMouseButtons.clear();
		updateCursorPosition();
	}
	
	@Override
	public void update() {
	
	}
	
	@Override
	public void destroy() {
		bind(null);
		guestTextListeners.clear();
		guestConsumedKeys.clear();
		guestConsumedMouseButtons.clear();
	}
	
	private void updateCursorPosition() {
		if (hostInput == null || viewportWidth <= 0 || viewportHeight <= 0) {
			return;
		}
		
		Vector2i hostCursor = hostInput.getCursor(true);
		if (hostCursor == null) {
			return;
		}
		
		float viewportTop = hostHeight - (viewportY + viewportHeight);
		float x = hostCursor.x - viewportX;
		float y = hostCursor.y - viewportTop;
		float scaleX = application.getWindow().getWidth() / viewportWidth;
		float scaleY = application.getWindow().getHeight() / viewportHeight;
		guestCursorPosition.set(Math.round(x * scaleX), Math.round(y * scaleY));
	}
	
	@Override
	public boolean getKey(int key, boolean stopPropagation) {
		if (hostInput == null || !focused || guestConsumedKeys.contains(key)) {
			return false;
		}
		
		boolean active = hostInput.getKey(key, false);
		if (active && stopPropagation) {
			guestConsumedKeys.add(key);
		}
		return active;
	}
	
	@Override
	public boolean getKeyRepeated(int key, boolean stopPropagation) {
		if (hostInput == null || !focused || guestConsumedKeys.contains(key)) {
			return false;
		}
		
		boolean active = hostInput.getKeyRepeated(key, false);
		if (active && stopPropagation) {
			guestConsumedKeys.add(key);
		}
		return active;
	}
	
	@Override
	public boolean getKeyDown(int key, boolean stopPropagation) {
		if (hostInput == null || !focused || guestConsumedKeys.contains(key)) {
			return false;
		}
		
		boolean active = hostInput.getKeyDown(key, false);
		if (active && stopPropagation) {
			guestConsumedKeys.add(key);
		}
		return active;
	}
	
	@Override
	public void addTextListener(TextListener listener) {
		guestTextListeners.add(listener);
	}
	
	@Override
	public void removeTextListener(TextListener listener) {
		guestTextListeners.remove(listener);
	}
	
	@Override
	public boolean getMouseButton(int button, boolean stopPropagation) {
		if (hostInput == null || (!hovered && !focused) || guestConsumedMouseButtons.contains(button)) {
			return false;
		}
		
		boolean pressed = hostInput.getMouseButton(button, false);
		if (pressed && stopPropagation) {
			guestConsumedMouseButtons.add(button);
		}
		return pressed;
	}
	
	@Override
	public boolean getMouseButtonDown(int button, boolean stopPropagation) {
		if (hostInput == null || !hovered || guestConsumedMouseButtons.contains(button)) {
			return false;
		}
		
		boolean down = hostInput.getMouseButtonDown(button, false);
		if (down && stopPropagation) {
			guestConsumedMouseButtons.add(button);
		}
		return down;
	}
	
	@Override
	public float getScrollX() {
		return hostInput != null && hovered ? hostInput.getScrollX() : 0f;
	}
	
	@Override
	public float getScrollY() {
		return hostInput != null && hovered ? hostInput.getScrollY() : 0f;
	}
	
	@Override
	public Vector2i getCursor(boolean ignoreBlock) {
		if (ignoreBlock) {
			return guestCursorPosition;
		}
		return (!hovered || isCursorBlocked()) ? null : guestCursorPosition;
	}
	
	@Override
	public Vector2f getWorldCursor(boolean ignoreBlock) {
		if (getCursor(ignoreBlock) == null) {
			return null;
		}
		return super.getWorldCursor(ignoreBlock);
	}
	
	@Override
	public void setCursorType(CursorType cursorType) {
		if (hostInput != null && hovered) {
			hostInput.setCursorType(cursorType);
		}
	}
	
	@Override
	public void setCursorType(int cursorType) {
		if (hostInput != null && hovered) {
			hostInput.setCursorType(cursorType);
		}
	}
	
	@Override
	public void setCursorImage(Image image, int offsetX, int offsetY) {
		if (hostInput != null && hovered) {
			hostInput.setCursorImage(image, offsetX, offsetY);
		}
	}
	
	@Override
	public void setCursorMode(CursorMode cursorMode) {
		desiredCursorMode = cursorMode != null ? cursorMode : CursorMode.NORMAL;
		if (hostInput != null && focused) {
			hostInput.setCursorMode(desiredCursorMode);
		}
	}
	
	@Override
	public GamepadInput getGamepad(int id) {
		if (hostInput == null) {
			return super.getGamepad(id);
		}
		return hostInput.getGamepad(id);
	}
	
	@Override
	public boolean isGamepadConnected(int id) {
		return hostInput != null && focused && hostInput.isGamepadConnected(id);
	}
	
	@Override
	public EventListener<Event<GamepadEventType, Integer>> onGamepadConnect(int id, Callback callback) {
		if (hostInput == null) {
			return super.onGamepadConnect(id, callback);
		}
		return hostInput.onGamepadConnect(id, callback);
	}
	
	@Override
	public EventListener<Event<GamepadEventType, Integer>> onGamepadDisconnect(int id, Callback callback) {
		if (hostInput == null) {
			return super.onGamepadDisconnect(id, callback);
		}
		return hostInput.onGamepadDisconnect(id, callback);
	}
	
	@Override
	public String getClipboard() {
		return hostInput != null ? hostInput.getClipboard() : null;
	}
	
	@Override
	public void setClipboard(String content) {
		if (hostInput != null) {
			hostInput.setClipboard(content);
		}
	}
	
}
