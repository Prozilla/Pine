package dev.prozilla.pine.examples.snake.component;

import dev.prozilla.pine.common.asset.image.TextureAsset;
import dev.prozilla.pine.common.asset.pool.AssetPools;
import dev.prozilla.pine.common.math.vector.Vector2f;
import dev.prozilla.pine.common.math.vector.Vector2i;
import dev.prozilla.pine.core.component.mesh.SpriteRenderer;
import dev.prozilla.pine.core.component.script.Script;
import dev.prozilla.pine.core.component.sprite.TileRenderer;
import dev.prozilla.pine.core.rendering.Renderer;
import dev.prozilla.pine.examples.snake.GameScene;

public class PlayerTailScript extends Script {
	
	// Components
	private SpriteRenderer sprite;
	public TileRenderer tile;
	
	// State
	public boolean isDirty;
	public boolean isCurved;
	
	private final PlayerScript playerScript;
	public TileRenderer previousTile;
	public TileRenderer nextTile;
	
	public PlayerTailScript(PlayerScript playerScript) {
		this.playerScript = playerScript;
		
		isDirty = true;
		isCurved = false;
		previousTile = null;
		nextTile = null;
	}
	
	@Override
	public void init() {
		sprite = getComponent(SpriteRenderer.class);
		tile = getComponent(TileRenderer.class);
	}
	
	@Override
	public void render(Renderer renderer) {
		if (!isCurved) {
			return;
		}
		
		renderGap(renderer, previousTile, nextTile);
		renderGap(renderer, nextTile, previousTile);
	}
	
	private void renderGap(Renderer renderer, TileRenderer neighbor, TileRenderer otherNeighbor) {
		if (neighbor == null) {
			return;
		}
		
		Vector2i offset = neighbor.getCoordinate().clone().subtract(tile.getCoordinate());
		float gap = getGap(neighbor, offset);
		if (gap <= 0) {
			return;
		}
		
		TextureAsset texture = AssetPools.textures.load("snake/snake_body_straight.png");
		int size = tile.size;
		Vector2i otherDirection = otherNeighbor == null
			? new Vector2i()
			: otherNeighbor.getCoordinate().clone().subtract(tile.getCoordinate());
		boolean neighborIsHead = neighbor.getComponent(PlayerTailScript.class) == null;
		float farOverlap = neighborIsHead ? 1f : 0.5f;
		
		float thickness = 31f;
		float crossStart = (size - thickness) / 2f;
		
		if (offset.x != 0) {
			float width = gap + 0.5f + farOverlap;
			float x = offset.x > 0 ? size - 0.5f : -gap - farOverlap;
			float y = crossStart + otherDirection.y * 0.5f;
			float s1 = 0.5f / texture.getWidth();
			float s2 = (width + 0.5f) / texture.getWidth();
			float t1 = (size + 5.5f) / texture.getHeight();
			float t2 = (size + 34.5f) / texture.getHeight();
			renderer.drawQuad(texture, x, y, 0, x + width, y + thickness, 0, s1, t1, s2, t2);
		} else {
			float height = gap + 0.5f + farOverlap;
			float x = crossStart + otherDirection.x * 0.5f;
			float y = offset.y > 0 ? size - 0.5f : -gap - farOverlap;
			float s1 = 5.5f / texture.getWidth();
			float s2 = 34.5f / texture.getWidth();
			float t1 = 0.5f / texture.getHeight();
			float t2 = (height + 0.5f) / texture.getHeight();
			renderer.drawQuad(texture, x, y, 0, x + thickness, y + height, 0, s1, t1, s2, t2);
		}
	}
	
	private float getGap(TileRenderer neighbor, Vector2i offset) {
		PlayerTailScript neighborData = neighbor.getComponent(PlayerTailScript.class);
		if (neighborData != null && neighborData.isCurved) {
			return 0;
		}
		
		float delta = (0.5f - playerScript.timeUntilNextMove / PlayerScript.TIME_BETWEEN_MOVES) * GameScene.CELL_SIZE;
		Vector2i offsetDirection;
		if (neighborData == null) {
			offsetDirection = playerScript.direction.toIntVector();
		} else {
			offsetDirection = neighborData.previousTile.getCoordinate().clone().subtract(neighbor.getCoordinate());
		}
		
		return Math.max(0, delta * offsetDirection.dot(offset));
	}
	
	@Override
	public void lateUpdate(float deltaTime) {
		if (previousTile == null) {
			return;
		}
		
		Vector2i direction = previousTile.getCoordinate().clone().subtract(tile.getCoordinate());
		
		// Update tail segment sprite if needed before computing offset
		if (isDirty) {
			float regionOffsetY;
			if (nextTile == null) {
				// Snake butt segment
				sprite.getMaterial().setTexture("snake/snake_tail.png");
				isCurved = false;
				
				if (direction.y == 1) {
					regionOffsetY = tile.size * 3;
				} else if (direction.y == -1) {
					regionOffsetY = tile.size;
				} else if (direction.x == 1) {
					regionOffsetY = 0;
				} else {
					regionOffsetY = tile.size * 2;
				}
			} else {
				Vector2i otherDirection = nextTile.getCoordinate().clone().subtract(tile.getCoordinate());
				float dotProduct = direction.dot(otherDirection);
				
				if (dotProduct != 0) {
					// Straight tail segment
					sprite.getMaterial().setTexture("snake/snake_body_straight.png");
					isCurved = false;
					
					if (direction.x != 0) {
						regionOffsetY = tile.size;
					} else {
						regionOffsetY = 0;
					}
				} else {
					// Curved tail segment
					sprite.getMaterial().setTexture("snake/snake_body_curved.png");
					isCurved = true;
					
					Vector2i cornerDirection = direction.clone().add(otherDirection);
					
					if (cornerDirection.x == -1) {
						if (cornerDirection.y == -1) {
							regionOffsetY = 0;
						} else {
							regionOffsetY = tile.size;
						}
					} else {
						if (cornerDirection.y == -1) {
							regionOffsetY = tile.size * 3;
						} else {
							regionOffsetY = tile.size * 2;
						}
					}
				}
			}
			
			setRegion(regionOffsetY, !isCurved, nextTile == null);
			isDirty = false;
			sprite.preserveTexture();
		}
		
		// Interpolate movement between tiles
		float offset = 0;
		if (!isCurved) {
			offset = (0.5f - playerScript.timeUntilNextMove / PlayerScript.TIME_BETWEEN_MOVES) * GameScene.CELL_SIZE;
		}
		sprite.getMesh().setOffset(direction.x * offset, direction.y * offset);
	}
	
	private void setRegion(float regionOffsetY, boolean insetVertical, boolean insetHorizontal) {
		float size = GameScene.CELL_SIZE;
		TextureAsset texture = sprite.getTexture();
		float textureWidth = texture.getWidth();
		float textureHeight = texture.getHeight();
		float insetU = insetHorizontal ? 0.5f / textureWidth : 0f;
		
		sprite.getMesh().setRegion(new Vector2f(0, regionOffsetY), new Vector2f(size), new Vector2f(texture.getSize()));
		if (insetVertical || insetHorizontal) {
			sprite.getMesh().getUVModifier().setRegion(insetU, (regionOffsetY + 0.5f) / textureHeight, 1f - insetU, (regionOffsetY + size - 0.5f) / textureHeight);
		}
	}
	
}
