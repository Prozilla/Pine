package dev.prozilla.pine.core.system.standard.camera;

import dev.prozilla.pine.common.system.Color;
import dev.prozilla.pine.core.Application;
import dev.prozilla.pine.core.component.camera.CameraData;
import dev.prozilla.pine.core.system.init.InitSystemBase;

import static org.lwjgl.opengl.GL11.glClearColor;

/**
 * Initializes cameras by displaying their background color and settings their size based on the window's dimensions.
 */
public final class CameraInitializer extends InitSystemBase {
	
	public CameraInitializer() {
		super(CameraData.class);
	}
	
	@Override
	public void init() {
		int width = application.getWindow().getWidth();
		int height = application.getWindow().getHeight();
		
		forEach(chunk -> {
			CameraData cameraData = chunk.getComponent(CameraData.class);
			
			if (application.getMode().hasRendering && cameraData.skybox != null && cameraData.skybox.hasColor()) {
				renderBackgroundColor(cameraData.skybox.color);
			}
			cameraData.setSize(width, height);
		});
	}
	
	public static void renderBackgroundColor(Color color) {
		Application.requireOpenGL();
		glClearColor(color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha());
	}
	
}
