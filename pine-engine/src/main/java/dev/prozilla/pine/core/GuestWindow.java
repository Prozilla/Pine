package dev.prozilla.pine.core;

import dev.prozilla.pine.core.state.config.WindowConfig;

/**
 * Virtual window for guest applications that render into a frame buffer.
 */
public class GuestWindow extends HeadlessWindow {
	
	public GuestWindow(Application application) {
		super(application);
		WindowConfig config = application.getConfig().window;
		width = config.width.get();
		height = config.height.get();
	}
	
	public void resize(int width, int height) {
		if (width <= 0 || height <= 0 || (this.width == width && this.height == height)) {
			return;
		}
		
		this.width = width;
		this.height = height;
		application.getRenderer().resizeGuest(width, height);
	}
	
	@Override
	public void setFullscreen(boolean fullscreen) {}
	
	@Override
	public void focus() {}
	
}
