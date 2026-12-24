package dev.prozilla.pine.core.rendering;

import dev.prozilla.pine.common.asset.image.Texture;
import dev.prozilla.pine.common.asset.image.TextureAsset;
import dev.prozilla.pine.common.math.vector.Vector2f;
import dev.prozilla.pine.common.math.vector.Vector3f;
import dev.prozilla.pine.common.system.Color;

public class Vertex {

	public final Vector3f position;
	public final Vector3f normal;
	public final Color color;
	public final Vector3f textureCoordinates;
	public float textureId;
	public float textureType;
	
	public static final int ARRAY_TEXTURE_FLAG = 1;
	public static final int SIGNED_DISTANCE_FIELD_FLAG = 2;
	public static final int BITMAP_FONT_FLAG = 4;
	
	public Vertex() {
		position = new Vector3f();
		normal = new Vector3f();
		color = new Color();
		textureCoordinates = new Vector3f();
	}
	
	public Vertex setPosition(Vector3f position) {
		this.position.receive(position);
		return this;
	}
	
	public Vertex setNormal(Vector3f normal) {
		this.normal.receive(normal);
		return this;
	}
	
	public Vertex setColor(Color color) {
		this.color.receive(color);
		return this;
	}
	
	public Vertex setTextureCoordinates(Vector3f textureCoordinates) {
		this.textureCoordinates.set(textureCoordinates);
		return this;
	}
	
	public Vertex setTextureCoordinates(Vector2f textureCoordinates) {
		this.textureCoordinates.x = textureCoordinates.x;
		this.textureCoordinates.y = textureCoordinates.y;
		return this;
	}
	
	public void reset() {
		position.set(0);
		normal.set(0);
		color.set(0f, 0f, 0f, 1f);
		textureCoordinates.set(0);
		resetTexture();
	}

	public Vertex resetTexture() {
		return setTexture(null);
	}
	
	public Vertex setTexture(TextureAsset texture) {
		if (texture != null && texture.isValid()) {
			int flags = 0;
			if (texture.isInArray()) {
				flags |= ARRAY_TEXTURE_FLAG;
			}
			if (texture.getEncoding() == Texture.Encoding.SIGNED_DISTANCE_FIELD) {
				flags |= SIGNED_DISTANCE_FIELD_FLAG;
			} else if (texture.getEncoding() == Texture.Encoding.BITMAP_FONT) {
				flags |= BITMAP_FONT_FLAG;
			}
			
			textureId = texture.getId();
			textureType = flags;
		} else {
			textureId = -1;
			textureType = 0f;
		}
		return this;
	}
	
}
