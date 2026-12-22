package dev.prozilla.pine.test;

import dev.prozilla.pine.core.Application;
import dev.prozilla.pine.core.ApplicationMode;
import dev.prozilla.pine.core.scene.Scene;
import org.junit.jupiter.api.Assertions;

public class MockApplication extends Application {
	
	public MockApplication() {
		super("Application", 900, 600, new Scene(), 60, ApplicationMode.HEADLESS);
		config.logging.errorHandler.setValue(Assertions::fail);
	}
	
}
