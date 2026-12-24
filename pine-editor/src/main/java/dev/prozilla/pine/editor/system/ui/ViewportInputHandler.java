package dev.prozilla.pine.editor.system.ui;

import dev.prozilla.pine.core.component.ui.Node;
import dev.prozilla.pine.core.entity.EntityChunk;
import dev.prozilla.pine.core.state.input.GuestInput;
import dev.prozilla.pine.core.state.input.Input;
import dev.prozilla.pine.core.state.input.MouseButton;
import dev.prozilla.pine.core.system.input.InputSystem;
import dev.prozilla.pine.editor.component.ViewportData;

public class ViewportInputHandler extends InputSystem {
	
	public ViewportInputHandler() {
		super(Node.class, ViewportData.class);
	}
	
	@Override
	protected void process(EntityChunk chunk, Input input, float deltaTime) {
		Node node = chunk.getComponent(Node.class);
		ViewportData viewportData = chunk.getComponent(ViewportData.class);
		
		if (!(viewportData.guest.getInput() instanceof GuestInput guestInput)) {
			return;
		}
		
		float x = node.currentPosition.x + node.getBoxLeft();
		float y = node.currentPosition.y + node.getBoxBottom();
		float width = Math.max(0, node.currentInnerSize.x - node.getBoxLeft() - node.getBoxRight());
		float height = Math.max(0, node.currentInnerSize.y - node.getBoxTop() - node.getBoxBottom());
		
		guestInput.setViewport(x, y, width, height, application.getWindow().getHeight());
		guestInput.setHovered(node.cursorHit);
		
		if (input.getMouseButtonDown(MouseButton.LEFT) || input.getMouseButtonDown(MouseButton.RIGHT) || input.getMouseButtonDown(MouseButton.MIDDLE)) {
			guestInput.setFocused(node.cursorHit);
		}
	}
	
}
