package dev.prozilla.pine.core;

import dev.prozilla.pine.Pine;
import dev.prozilla.pine.common.asset.image.Image;
import dev.prozilla.pine.common.asset.pool.AssetPools;
import dev.prozilla.pine.common.asset.text.Font;
import dev.prozilla.pine.common.lifecycle.*;
import dev.prozilla.pine.common.logging.AppLogger;
import dev.prozilla.pine.common.logging.Logger;
import dev.prozilla.pine.common.lwjgl.GLFWUtils;
import dev.prozilla.pine.common.lwjgl.GLUtils;
import dev.prozilla.pine.common.property.LazyProperty;
import dev.prozilla.pine.common.property.SystemProperty;
import dev.prozilla.pine.common.property.selection.WrapMode;
import dev.prozilla.pine.common.system.PathUtils;
import dev.prozilla.pine.common.system.Platform;
import dev.prozilla.pine.common.util.BooleanUtils;
import dev.prozilla.pine.common.util.function.Callback;
import dev.prozilla.pine.core.audio.AudioDevice;
import dev.prozilla.pine.core.mod.ModManager;
import dev.prozilla.pine.core.rendering.Renderer;
import dev.prozilla.pine.core.scene.Scene;
import dev.prozilla.pine.core.state.*;
import dev.prozilla.pine.core.state.config.Config;
import dev.prozilla.pine.core.state.input.GuestInput;
import dev.prozilla.pine.core.state.input.Input;
import dev.prozilla.pine.core.storage.LocalStorage;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GLCapabilities;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.StringJoiner;

import static org.lwjgl.glfw.GLFW.glfwInit;
import static org.lwjgl.glfw.GLFW.glfwTerminate;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL43.GL_DEBUG_OUTPUT;

/**
 * 2D application using the LWJGL library.
 */
public class Application implements Initializable, InputHandler, Updatable, Renderable, Destructible, ApplicationContext, StateProvider<Application, ApplicationState> {
	
	// State
	/** The capabilities of the OpenGL context, or {@code null} if OpenGL has not been initialized yet. */
	public static GLCapabilities glCapabilities = null;
	protected boolean shouldStop;
	protected final ApplicationMode mode;
	private static final SystemProperty devModeProperty = new SystemProperty("dev-mode");
	
	protected final LazyProperty<String> persistentDataPathProperty = new LazyProperty<>() {
		@Override
		protected String fetch() {
			StringJoiner stringJoiner = new StringJoiner("/");
			if (config.companyName.isNotNull()) {
				stringJoiner.add(config.companyName.getValue());
			}
			if (config.appName.isNotNull()) {
				stringJoiner.add(config.appName.getValue());
			}
			value = Platform.getPersistentDataPath(stringJoiner.toString(), config.autoCreateDirectories.get());
			return PathUtils.addTrailingSlash(value);
		}
		
	};
	
	// Scene
	protected Scene currentScene;
	private final List<Scene> scenes;
	private int contextId;
	
	// Helpers
	protected final Config config;
	protected final AppLogger logger;
	protected final Timer timer;
	protected final Renderer renderer;
	protected final AudioDevice audioDevice;
	protected final Window window;
	protected Input input;
	protected final Tracker tracker;
	protected final ModManager modManager;
	protected final StateMachine<Application, ApplicationState> stateMachine;
	protected final LocalStorage localStorage;
	
	protected ApplicationManager applicationManager;
	
	private GLFWErrorCallback errorCallback;
	
	public static final String DEFAULT_TITLE = "Untitled";
	public static final int DEFAULT_TARGET_FPS = 120;
	public static final ApplicationMode DEFAULT_MODE = ApplicationMode.HOST;
	
	/**
	 * Creates an application titled {@value DEFAULT_TITLE}.
	 * @param width Width of the window
	 * @param height height of the window
	 */
	public Application(int width, int height) {
		this(DEFAULT_TITLE, width, height);
	}
	
	/**
	 * Creates an application.
	 * @param title Title of the application
	 * @param width Width of the window
	 * @param height height of the window
	 */
	public Application(String title, int width, int height) {
		this(title, width, height, null);
	}
	
	/**
	 * Creates an application.
	 * @param title Title of the application
	 * @param width Width of the window
	 * @param height height of the window
	 * @param scene Starting scene
	 */
	public Application(String title, int width, int height, Scene scene) {
		this(title, width, height, scene, DEFAULT_TARGET_FPS);
	}
	
	/**
	 * Creates an application.
	 * @param title Title of the application
	 * @param width Width of the window
	 * @param height height of the window
	 * @param scene Starting scene
	 * @param targetFps Amount of frames per second to target
	 */
	public Application(String title, int width, int height, Scene scene, int targetFps) {
		this(title, width, height, scene, targetFps, ApplicationMode.HOST);
	}
	
	
	/**
	 * Creates an application.
	 * @param title Title of the application
	 * @param width Width of the window
	 * @param height height of the window
	 * @param scene Starting scene
	 * @param targetFps Amount of frames per second to target
	 */
	public Application(String title, int width, int height, Scene scene, int targetFps, ApplicationMode mode) {
		logger = new AppLogger(this);
		config = new Config(this);
		stateMachine = new StateMachine<>(ApplicationState.INITIALIZING, this);
		
		config.fps.set(targetFps);
		config.window.title.setValue(title);
		config.window.width.set(width);
		config.window.height.set(height);
		config.appName.setValue(title);
		
		timer = mode.createTimer();
		tracker = new Tracker(this);
		renderer = mode.createRenderer(this);
		audioDevice = mode.createAudioDevice(this);
		window = mode.createWindow(this);
		input = mode.createInput(this);
		modManager = new ModManager(this);
		localStorage = new LocalStorage(this);
		
		shouldStop = false;
		this.mode = mode;

		// Prepare scene
		if (scene == null) {
			scene = new Scene();
		}
		scenes = new ArrayList<>();
		addScene(scene);
		currentScene = scene;
	}
	
	/**
	 * Initializes and starts the application and handles exceptions.
	 */
	public void run() {
		try {
			init();
			start();
		} catch (RuntimeException e) {
			// Force application to quit if it is still running
			if (isRunning()) {
				destroy();
			}
			
			// Log exception
			logger.error("Application failed", e);
			
			if (config.stopOnException.get()) {
				stop();
			}
		} finally {
			logger.logProblemCount();
			logger.log("Application finished");
		}
	}
	
	/**
	 * Initializes the application.
	 */
	@Override
	public void init() throws RuntimeException {
		if (!stateMachine.isState(ApplicationState.INITIALIZING)) {
			throw new IllegalStateException("Application has already been initialized");
		}
		
		logger.init();
		if (config.logging.enableApplicationStateLogs.get()) {
			logger.log("Initializing application");
		}
		
		// Set error callback
		errorCallback = GLFWErrorCallback.createPrint(System.err).set();
		
		// Initialize GLFW
		if (!glfwInit()) {
			throw new IllegalStateException("Failed to initialize GLFW");
		}
		logger.log("Initialized GLFW (Initialization: 1/4)");
		
		// Create window
		window.init();
		logger.log("Created window (Initialization: 2/4)");
		
		// Initialize OpenGL
		if (mode.ownsRendering) {
			glCapabilities = GL.createCapabilities();
			if (glCapabilities.OpenGL43) {
				glEnable(GL_DEBUG_OUTPUT);
			}
//			GLUtil.setupDebugMessageCallback(); // TODO: turn into setting (debugMessages)
			logger.log("Initialized OpenGL (Initialization: 3/4)");
		} else {
			logger.log("Skipping initialization of OpenGL (Initialization: 3/4)");
		}
		
		// Initialize application
		timer.init();
		renderer.init();
		audioDevice.init();
		input.init();
		if (applicationManager != null) {
			applicationManager.onInit(window.getId());
		}
		contextId = 0;
		currentScene.init();
		modManager.init();
		localStorage.init();
		
		stateMachine.changeState(ApplicationState.LOADING);
	}
	
	public void initGuest(Input hostInput, int width, int height) {
		requireGuest();
		if (!stateMachine.isState(ApplicationState.INITIALIZING)) {
			throw new IllegalStateException("Application has already been initialized");
		}
		
		logger.init();
		if (config.logging.enableApplicationStateLogs.get()) {
			logger.log("Initializing guest");
		}
		
		if (window instanceof GuestWindow guestWindow) {
			guestWindow.width = width;
			guestWindow.height = height;
		}
		
		if (input instanceof GuestInput guestInput) {
			guestInput.bind(hostInput);
		} else {
			input = hostInput;
		}
		
		timer.init();
		renderer.initGuest(width, height);
		audioDevice.init();
		input.init();
		if (applicationManager != null) {
			applicationManager.onInit(0);
		}
		contextId = 0;
		currentScene.init();
		modManager.init();
		localStorage.init();
		
		stateMachine.changeState(ApplicationState.RUNNING);
		if (applicationManager != null) {
			applicationManager.onStart();
		}
	}
	
	/**
	 * Starts the application loop.
	 * Destroys the application after the application loop has been stopped.
	 */
	public void start() {
		int fps = config.fps.get();
		double targetTime = (fps == 0) ? 0.0 : 1.0 / fps;
		
		stateMachine.changeState(ApplicationState.RUNNING);
		logger.logf("Starting application (fps: %s)", fps);
		
		if (applicationManager != null) {
			applicationManager.onStart();
		}
		
		// Application loop
		while (!window.shouldClose() && !shouldStop) {
			double startTime = timer.getCurrentTime();
			timer.nextFrame();
			float deltaTime = timer.getDeltaTime();
			
			// Handle input and update application
			try {
				input(deltaTime);
				update(deltaTime);
			} catch (Exception e) {
				logger.error("Failed to update application", e);
				if (config.stopOnException.get()) {
					stop();
				}
			} finally {
				timer.incrementUPS();
			}
			
			// Abort application loop
			if (shouldStop) {
				break;
			}
			
			// Render application
			try {
				render(renderer);
			} catch (Exception e) {
				logger.error("Failed to render application", e);
				
				// Abort rendering
				if (renderer.isRendering()) {
					renderer.end();
				}
				
				if (config.stopOnException.get()) {
					stop();
				}
			} finally {
				timer.incrementFPS();
			}
			
			// Check for OpenGL errors
			if (mode.ownsRendering) {
				int error = glGetError();
				if (error != GL_NO_ERROR) {
					logLibraryError("OpenGL", error, GLUtils.getErrorString(error));
				}
			}
			
			// Update the window and timer
			window.update();
			timer.checkCounters();
			
			double endTime = timer.getCurrentTime();
			
			// Sleep until target time is reached, to match target fps
			if (fps != 0) {
				try {
					double timeout = startTime + targetTime - endTime;
					
					if (timeout > 0) {
						Thread.sleep((long)(timeout * 1000));
					}
				} catch (InterruptedException e) {
					throw new RuntimeException(e);
				}
			}
		}
		
		// Stop the application
		destroy();
	}
	
	/**
	 * Handles input for the application.
	 */
	@Override
	public void input(float deltaTime) {
		input.input();
		window.input(input);
		modManager.beforeInput(deltaTime);
		if (applicationManager != null) {
			applicationManager.onInput(deltaTime);
		}
		if (currentScene != null && currentScene.initialized) {
			currentScene.input(deltaTime);
		}
		modManager.afterInput(deltaTime);
	}
	
	public void inputGuest(float deltaTime) {
		if (!isRunning()) {
			return;
		}
		
		timer.nextFrame();
		float guestDeltaTime = timer.getDeltaTime();
		if (guestDeltaTime == 0 && deltaTime > 0) {
			guestDeltaTime = deltaTime;
		}
		
		input.input();
		modManager.beforeInput(guestDeltaTime);
		if (applicationManager != null) {
			applicationManager.onInput(guestDeltaTime);
		}
		if (currentScene != null && currentScene.initialized) {
			currentScene.input(guestDeltaTime);
		}
		modManager.afterInput(guestDeltaTime);
	}
	
	/**
	 * Updates the application.
	 */
	@Override
	public void update(float deltaTime) {
		input.update();
		modManager.beforeUpdate(deltaTime);
		if (applicationManager != null) {
			applicationManager.onUpdate(deltaTime);
		}
		timer.updateTimedActions();
		if (currentScene != null && currentScene.initialized) {
			currentScene.update(deltaTime);
		}
		modManager.afterUpdate(deltaTime);
	}
	
	public void updateGuest(float deltaTime) {
		if (!isRunning()) {
			return;
		}
		
		float guestDeltaTime = timer.getDeltaTime();
		if (guestDeltaTime == 0 && deltaTime > 0) {
			guestDeltaTime = deltaTime;
		}
		
		input.update();
		modManager.beforeUpdate(guestDeltaTime);
		if (applicationManager != null) {
			applicationManager.onUpdate(guestDeltaTime);
		}
		timer.updateTimedActions();
		if (currentScene != null && currentScene.initialized) {
			currentScene.update(guestDeltaTime);
		}
		modManager.afterUpdate(guestDeltaTime);
		timer.incrementUPS();
	}
	
	/**
	 * Renders the application.
	 */
	@Override
	public void render(Renderer renderer) {
		if (!mode.hasRendering) {
			return;
		}
		
		renderer.begin();
		renderer.clear();
		modManager.beforeRender();
		if (applicationManager != null) {
			applicationManager.onRender(renderer);
		}
		if (currentScene != null && currentScene.initialized) {
			currentScene.render(renderer);
		}
		modManager.afterRender();
		renderer.end();
	}
	
	public void renderGuest() {
		if (!isRunning()) {
			return;
		}
		
		try {
			render(renderer);
		} catch (Exception e) {
			logger.error("Failed to render guest", e);
			if (renderer.isRendering()) {
				renderer.end();
			}
		} finally {
			timer.incrementFPS();
			timer.checkCounters();
		}
	}
	
	/**
	 * Pauses the application.
	 */
	public void pause() {
		timer.freeze();
		stateMachine.changeState(ApplicationState.RUNNING, ApplicationState.PAUSED);
		if (applicationManager != null) {
			applicationManager.onPause();
		}
	}
	
	/**
	 * Resumes the application panel.
	 */
	public void resume() {
		timer.unfreeze();
		stateMachine.changeState(ApplicationState.PAUSED, ApplicationState.RUNNING);
		if (applicationManager != null) {
			applicationManager.onResume();
		}
	}
	
	/**
	 * Pauses or resumes the application panel based on the current state.
	 */
	public void togglePause() {
		if (stateMachine.isState(ApplicationState.PAUSED)) {
			resume();
		} else {
			pause();
		}
	}
	
	/**
	 * Tells the application to stop after the current frame.
	 */
	public void stop() {
		shouldStop = true;
		stateMachine.changeState(ApplicationState.STOPPED);
	}
	
	/**
	 * Stops the application and cleans up resources.
	 * This should not be called before the application loop ends.
	 */
	@Override
	public void destroy() {
		stateMachine.changeState(ApplicationState.STOPPED);
		
		renderer.destroy();
		audioDevice.destroy();
		
		if (isHost()) {
			input.destroy();
			modManager.destroy();
			localStorage.destroy();
			
			// Destroy assets
			AssetPools.clear();
			
			// Destroy window and scene
			window.destroy();
			if (applicationManager != null) {
				applicationManager.onDestroy();
			}
			if (currentScene != null && currentScene.initialized) {
				currentScene.destroy();
			}
			
			// Terminate GLFW and release error callback
			glfwTerminate();
			errorCallback = GLFWUtils.free(errorCallback);
		} else {
			input.destroy();
			modManager.destroy();
			localStorage.destroy();
			if (applicationManager != null) {
				applicationManager.onDestroy();
			}
			if (currentScene != null && currentScene.initialized) {
				currentScene.destroy();
			}
		}
	}
	
	/**
	 * Prints system information and library versions.
	 */
	public void printInfo() {
		Logger logger = Objects.requireNonNullElse(this.logger, Logger.system);
		Pine.print(logger);
		if (audioDevice != null && audioDevice.isAvailable()) {
			logger.text( "OpenAL version: " + audioDevice.getALVersion());
		}
		logger.text("Dev mode: " + isDevMode());
		logger.text("App state: " + getState());
		logger.text("App mode: " + mode);
	}
	
	public void addScene(Scene scene) {
		scenes.add(scene);
		scene.setApplication(this);
	}
	
	public void removeScene(Scene scene) {
		if (scene.loaded) {
			scene.destroy();
		}
		scenes.remove(scene);
	}
	
	/**
	 * Reloads the current scene.
	 */
	public void reloadScene() {
		Scene scene = currentScene;
		stateMachine.changeState(ApplicationState.RELOADING);
		unloadScene();
		loadScene(scene);
	}
	
	/**
	 * Loads the next scene.
	 */
	public void nextScene() {
		loadScene(WrapMode.REPEAT.getSuccessor(currentScene, scenes));
	}
	
	/**
	 * Loads the previous scene.
	 */
	public void previousScene() {
		loadScene(WrapMode.REPEAT.getPredecessor(currentScene, scenes));
	}
	
	public void loadScene(int index) {
		loadScene(WrapMode.CLIP.getElement(index, scenes));
	}
	
	public void loadScene(Scene scene) {
		// Check if scene is already loaded
		if (Objects.equals(currentScene, scene) || !isRunning()) {
			return;
		} else if (currentScene != null) {
			unloadScene();
		}
		
		if (scene != null) {
			logger.log("Loading scene: " + scene.name);
		}
		
		currentScene = scene;
		if (!stateMachine.isState(ApplicationState.RELOADING)) {
			stateMachine.changeState(ApplicationState.LOADING);
		}
		
		if (currentScene != null && !currentScene.initialized) {
			try {
				currentScene.setApplication(this);
				currentScene.init();
			} catch (IllegalStateException e) {
				logger.error("Failed to initialize scene", e);
			}
		}
		
		AssetPools.dropAssets();
		
		// Make sure game is resumed when new scene is loaded
		resume();
		stateMachine.changeState(ApplicationState.RUNNING);
		contextId++;
	}
	
	/**
	 * Unloads the current scene.
	 */
	public void unloadScene() {
		if (currentScene == null) {
			return;
		}
		
		logger.log("Unloading scene: " + currentScene.name);
		if (!stateMachine.isState(ApplicationState.RELOADING)) {
			stateMachine.changeState(ApplicationState.LOADING);
		}
		
		AssetPools.holdAssets();
		
		if (currentScene.loaded) {
			currentScene.destroy();
		}
		currentScene = null;
		contextId++;
	}
	
	public Scene getCurrentScene() {
		return currentScene;
	}
	
	public void setApplicationManager(ApplicationManager applicationManager) {
		this.applicationManager = applicationManager;
	}
	
	/**
	 * Checks whether this application hasn't been stopped yet.
	 */
	public boolean isRunning() {
		return !stateMachine.isState(ApplicationState.STOPPED);
	}
	
	public boolean isLoading() {
		return stateMachine.isState(ApplicationState.LOADING) || stateMachine.isState(ApplicationState.RELOADING);
	}
	
	public boolean isPaused() {
		return stateMachine.isState(ApplicationState.PAUSED);
	}
	
	/**
	 * @return The state of this application
	 */
	@Override
	public ApplicationState getState() {
		return stateMachine.getState();
	}
	
	/**
	 * Checks whether this application is in a given state.
	 */
	@Override
	public boolean isState(ApplicationState state) {
		return StateProvider.super.isState(state);
	}
	
	/**
	 * Checks whether this application is in any of the given states.
	 */
	@Override
	public boolean isAnyState(ApplicationState[] states) {
		return StateProvider.super.isAnyState(states);
	}
	
	/**
	 * Sets the icons of the application's window.
	 * @param icons Paths of icons
	 * @deprecated Replaced by {@link Window#setIcon(String...)} as of 3.0.1
	 */
	@Deprecated
	public void setIcons(String... icons) {
		window.setIcon(icons);
	}
	
	/**
	 * Loads the window icons.
	 * @deprecated Obsolete as of 3.0.1
	 */
	@Deprecated
	public void loadIcons() {
		if (config.window.icon.isNull() || !mode.ownsRendering || isGuest()) {
			return;
		}
		
		String[] icons = config.window.icon.getValue();
		if (icons.length == 0) {
			return;
		}
		
		try {
			Image[] images = new Image[icons.length];
			for (int i = 0; i < icons.length; i++) {
				images[i] = AssetPools.images.load(icons[i]);
			}
			window.setIcons(images);
		} catch (Exception e) {
			logger.error("Failed to load icons", e);
		}
	}
	
	/**
	 * Sets the default font path for text elements.
	 * @param fontPath Path to the font file
	 */
	public void setDefaultFont(String fontPath) {
		config.defaultFontPath.setValue(fontPath);
	}
	
	/**
	 * @return The default font of this application.
	 */
	public Font getDefaultFont() {
		if (config.defaultFontPath.isNull()) {
			return null;
		}
		return AssetPools.fonts.load(config.defaultFontPath.getValue());
	}
	
	public String getPersistentDataPath() {
		return persistentDataPathProperty.getValue();
	}
	
	/**
	 * Checks whether this application is in host mode.
	 * @see ApplicationMode#HOST
	 */
	public boolean isHost() {
		return mode == ApplicationMode.HOST;
	}
	
	public void requireGuest() {
		if (!isGuest()) {
			throw new IllegalStateException("Application must be in guest mode");
		}
	}
	
	/**
	 * Checks whether this application is in guest mode.
	 * @see ApplicationMode#GUEST
	 */
	public boolean isGuest() {
		return mode == ApplicationMode.GUEST;
	}
	
	public ApplicationMode getMode() {
		return mode;
	}
	
	/**
	 * Returns an integer that is incremented whenever a scene is loaded/unloaded.
	 * @return The current context ID.
	 */
	public int getContextId() {
		return contextId;
	}
	
	/**
	 * Defers calling a function until the next frame.
	 * @param callback The function to call in the next frame
	 */
	public Timer.Timeout defer(Callback callback) {
		return timer.startTimeout(callback, 0);
	}
	
	public void logLibraryError(String library, int code, String description) {
		logger.error(String.format("%s error: %s - %s", library, code, description));
	}
	
	@Override
	public Input getInput() {
		return input;
	}
	
	@Override
	public Window getWindow() {
		return window;
	}
	
	@Override
	public Renderer getRenderer() {
		return renderer;
	}
	
	@Override
	public Timer getTimer() {
		return timer;
	}
	
	@Override
	public Tracker getTracker() {
		return tracker;
	}
	
	@Override
	public Config getConfig() {
		return config;
	}
	
	@Override
	public ModManager getModManager() {
		return modManager;
	}
	
	@Override
	public AppLogger getLogger() {
		return logger;
	}
	
	@Override
	public AudioDevice getAudioDevice() {
		return audioDevice;
	}
	
	@Override
	public LocalStorage getLocalStorage() {
		return localStorage;
	}
	
	/**
	 * Returns the current time if the application is still running, or the timestamp of the last frame.
	 *
	 * <p>This is the time elapsed since GLFW was initialized.</p>
	 * @return The current time in seconds.
	 */
	public double getTime() {
		if (isState(ApplicationState.STOPPED)) {
			return timer.getTime();
		}
		return timer.getCurrentTime();
	}
	
	/**
	 * Throws an exception if OpenGL has not been initialized yet.
	 * @throws IllegalStateException If OpenGL has not been initialized yet.
	 */
	public static void requireOpenGL() throws IllegalStateException {
		if (!isOpenGLInitialized()) {
			throw new IllegalStateException("OpenGL has not been initialized yet");
		}
	}
	
	public static boolean isOpenGLInitialized() {
		return glCapabilities != null;
	}
	
	/**
	 * Checks if the application is running in developer mode.
	 *
	 * <p>This method is optimized and will only read the system property once.</p>
	 * @see Application#readDevMode()
	 */
	public static boolean isDevMode() {
		return BooleanUtils.isTrue(devModeProperty.getValue());
	}
	
	/**
	 * Checks if the application is currently running in developer mode.
	 * @return {@code true} if system property {@code dev-mode} is currently set to {@code true}.
	 */
	public static boolean readDevMode() {
		return BooleanUtils.isTrue(devModeProperty.fetch());
	}
	
	public static void setDevMode(boolean enabled) {
		devModeProperty.setValue(String.valueOf(enabled));
	}
	
}
