package dev.prozilla.pine.core.system.standard.ui;

import dev.prozilla.pine.common.asset.image.TextureAsset;
import dev.prozilla.pine.common.math.vector.Vector4f;
import dev.prozilla.pine.common.system.Color;
import dev.prozilla.pine.core.component.ui.BorderImage;
import dev.prozilla.pine.core.component.ui.Node;
import dev.prozilla.pine.core.entity.EntityChunk;
import dev.prozilla.pine.core.rendering.Renderer;
import dev.prozilla.pine.core.system.render.RenderPass;
import dev.prozilla.pine.core.system.render.RenderSystem;
import dev.prozilla.pine.core.system.standard.ui.image.ImageRenderer;

public final class BorderImageRenderer extends RenderSystem {
	
	public BorderImageRenderer() {
		super(Node.class, BorderImage.class);
		setRenderPass(RenderPass.OVERLAY);
	}
	
	@Override
	protected void process(EntityChunk chunk, Renderer renderer) {
		Node node = chunk.getComponent(Node.class);
		BorderImage borderImage = chunk.getComponent(BorderImage.class);
		
		if (node.controlledRender) {
			return;
		}
		
		renderBorderImage(renderer, borderImage.texture, node, borderImage.slice, borderImage.fill);
	}
	
	public static void renderBorderImage(Renderer renderer, Node node) {
		renderBorderImage(renderer, node.borderImage, node, node.borderImageSlice, node.borderImageSliceFill);
	}
	
	public static void renderBorderImage(Renderer renderer, TextureAsset texture, Node node, Vector4f slice, boolean fill) {
		float borderWidth = node.getBorderWidth();
		if (borderWidth <= 0) {
			return;
		}
		
		float nodeWidth = node.currentInnerSize.x;
		float nodeHeight = node.currentInnerSize.y;
		float innerWidth = nodeWidth - borderWidth * 2;
		float innerHeight = nodeHeight - borderWidth * 2;
		float z = 0;
		
		float textureWidth = texture.getWidth();
		float textureHeight = texture.getHeight();
		
		float left = slice.x;
		float right = slice.y;
		float top = slice.z;
		float bottom = slice.w;
		
		Color color = node.borderColor != null ? node.borderColor : node.color;
		
		// Texture slice regions
		float textureLeft = textureWidth * left;
		float textureRight = textureWidth * right;
		float textureTop = textureHeight * top;
		float textureBottom = textureHeight * bottom;
		float textureCenterWidth = textureWidth - textureLeft - textureRight;
		float textureCenterHeight = textureHeight - textureTop - textureBottom;
		
		// Bottom-left
		ImageRenderer.renderImage(renderer, texture,
			0, 0, textureLeft, textureBottom,
			0, 0, borderWidth, borderWidth, z, color);
		
		// Bottom
		ImageRenderer.renderImage(renderer, texture,
			textureLeft, 0, textureCenterWidth, textureBottom,
			borderWidth, 0, innerWidth, borderWidth, z, color);
		
		// Bottom-right
		ImageRenderer.renderImage(renderer, texture,
			textureWidth - textureRight, 0, textureRight, textureBottom,
			nodeWidth - borderWidth, 0, borderWidth, borderWidth, z, color);
		
		// Left
		ImageRenderer.renderImage(renderer, texture,
			0, textureBottom, textureLeft, textureCenterHeight,
			0, borderWidth, borderWidth, innerHeight, z, color);
		
		// Center
		if (fill) {
			ImageRenderer.renderImage(renderer, texture,
				textureLeft, textureBottom, textureCenterWidth, textureCenterHeight,
				borderWidth, borderWidth, innerWidth, innerHeight, z, color);
		}
		
		// Right
		ImageRenderer.renderImage(renderer, texture,
			textureWidth - textureRight, textureBottom, textureRight, textureCenterHeight,
			nodeWidth - borderWidth, borderWidth, borderWidth, innerHeight, z, color);
		
		// Top-left
		ImageRenderer.renderImage(renderer, texture,
			0, textureHeight - textureTop, textureLeft, textureTop,
			0, nodeHeight - borderWidth, borderWidth, borderWidth, z, color);
		
		// Top
		ImageRenderer.renderImage(renderer, texture,
			textureLeft, textureHeight - textureTop, textureCenterWidth, textureTop,
			borderWidth, nodeHeight - borderWidth, innerWidth, borderWidth, z, color);
		
		// Top-right
		ImageRenderer.renderImage(renderer, texture,
			textureWidth - textureRight, textureHeight - textureTop, textureRight, textureTop,
			nodeWidth - borderWidth, nodeHeight - borderWidth, borderWidth, borderWidth, z, color);
	}
}
