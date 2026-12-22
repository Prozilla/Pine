package dev.prozilla.pine.core.system.standard.ui.tooltip;

import dev.prozilla.pine.common.math.vector.Vector2i;
import dev.prozilla.pine.core.component.ui.Node;
import dev.prozilla.pine.core.component.ui.TooltipNode;
import dev.prozilla.pine.core.system.input.InputSystemBase;

public final class TooltipInputHandler extends InputSystemBase {
	
	public TooltipInputHandler() {
		super(TooltipNode.class, Node.class);
	}
	
	@Override
	public void input(float deltaTime) {
		Vector2i cursorPosition = getInput().getCursor(true);
		
		int windowWidth = application.getWindow().getWidth();
		int windowHeight = application.getWindow().getHeight();
		
		forEach((chunk) -> {
			Node node = chunk.getComponent(Node.class);
			TooltipNode tooltipNode = chunk.getComponent(TooltipNode.class);
			
			boolean pinRight = !node.hasLeftInset() && node.hasRightInset();
			boolean pinBottom = !node.hasTopInset() && node.hasBottomInset();
			
			tooltipNode.cursorX.setValue(pinRight ? -cursorPosition.x : cursorPosition.x);
			tooltipNode.baseX.setValue(pinRight ? windowWidth : 0);
			tooltipNode.cursorY.setValue(pinBottom ? -cursorPosition.y : cursorPosition.y);
			tooltipNode.baseY.setValue(pinBottom ? windowHeight : 0);
		});
	}
}
