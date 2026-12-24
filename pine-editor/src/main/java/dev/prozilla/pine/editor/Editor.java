package dev.prozilla.pine.editor;

import dev.prozilla.pine.common.util.checks.Checks;
import dev.prozilla.pine.core.Application;
import dev.prozilla.pine.core.ApplicationBuilder;
import dev.prozilla.pine.core.ApplicationMode;
import dev.prozilla.pine.core.rendering.Renderer;
import dev.prozilla.pine.core.state.config.Config;
import dev.prozilla.pine.core.state.config.WindowConfig;

public class Editor extends Application {
	
	private final Application guest;
	
	public Editor(ApplicationBuilder guestBuilder) {
		this(Checks.isNotNull(guestBuilder, "guestBuilder").setMode(ApplicationMode.GUEST).build());
	}
	
	public Editor(Application guest) {
		super("Pine Editor - " + Checks.isNotNull(guest, "guest").getWindow().getTitle(), 1200, 900, new EditorScene(guest));
		guest.requireGuest();
		
		this.guest = guest;
		this.guest.getConfig().copyFrom(getConfig(), Config.FPS);
	}
	
	@Override
	public void init() {
		super.init();
		WindowConfig config = guest.getConfig().window;
		guest.initGuest(input, config.width.get(), config.height.get());
	}
	
	@Override
	public void input(float deltaTime) {
		super.input(deltaTime);
		try {
			guest.inputGuest(deltaTime);
		} catch (Exception e) {
			logger.error("Failed to handle guest input", e);
		}
	}
	
	@Override
	public void update(float deltaTime) {
		try {
			guest.updateGuest(deltaTime);
		} catch (Exception e) {
			logger.error("Failed to update guest", e);
		} finally {
			super.update(deltaTime);
		}
	}
	
	@Override
	public void render(Renderer renderer) {
		try {
			guest.renderGuest();
		} catch (Exception e) {
			logger.error("Failed to render guest", e);
		} finally {
			super.render(renderer);
		}
	}
	
	@Override
	public void destroy() {
		try {
			guest.destroy();
		} catch (Exception e) {
			logger.error("Failed to destroy guest", e);
		} finally {
			super.destroy();
		}
	}
	
}
