package dev.prozilla.pine.examples.flappybird.component;

import dev.prozilla.pine.common.math.vector.Vector2f;
import dev.prozilla.pine.core.component.mesh.SpriteRenderer;
import dev.prozilla.pine.core.component.physics.collision.RectCollider;
import dev.prozilla.pine.core.component.script.Script;
import dev.prozilla.pine.examples.flappybird.GameManager;

public class PipeScript extends Script {
	
	// Components
	public RectCollider collider;

	// State
	public final boolean isTop;
	
	// Constants
	public static final int SPRITE_WIDTH = 52;
	public static final int SPRITE_HEIGHT = 320;
	public static final float SCALE = 1.25f;
	public static final float WIDTH = SPRITE_WIDTH * SCALE;
	public static final float HEIGHT = SPRITE_HEIGHT * SCALE;
	public static final float RIM_HEIGHT = 30f;
	
	public PipeScript(boolean isTop) {
		this.isTop = isTop;
	}
	
	@Override
	public void init() {
		// Store components
		collider = entity.addComponent(new RectCollider(new Vector2f(WIDTH, HEIGHT)));
		SpriteRenderer spriteRenderer = getComponent(SpriteRenderer.class);
		
		// Set sprite properties
		spriteRenderer.getMesh().setRegion(SPRITE_WIDTH * GameManager.instance.pipeVariant, 0, SPRITE_WIDTH, SPRITE_HEIGHT);
		getTransform().scale.set(SCALE);
		if (isTop) {
			// Flip sprite
			spriteRenderer.getMesh().setFlipVertical(true);
		}
	}
	
}
