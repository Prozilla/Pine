package dev.prozilla.pine.examples.snake.entity;

import dev.prozilla.pine.common.math.vector.Vector2i;
import dev.prozilla.pine.core.entity.Entity;
import dev.prozilla.pine.core.entity.prefab.sprite.TilePrefab;
import dev.prozilla.pine.examples.snake.EntityTag;
import dev.prozilla.pine.examples.snake.component.PlayerScript;
import dev.prozilla.pine.examples.snake.component.PlayerTailScript;

public class PlayerTailPrefab extends TilePrefab {
	
	protected PlayerScript playerScript;
	
	public PlayerTailPrefab(Vector2i coordinate, PlayerScript playerScript) {
		super("snake/snake_body_straight.png", coordinate);
		setName("PlayerTail");
		setTag(EntityTag.PLAYER);
		
		this.playerScript = playerScript;
	}
	
	@Override
	protected void apply(Entity entity) {
		super.apply(entity);
		
		entity.addComponent(new PlayerTailScript(playerScript));
	}
}
