package dev.prozilla.pine.core.state.config;

import dev.prozilla.pine.common.logging.Logger;
import dev.prozilla.pine.core.Application;
import dev.prozilla.pine.core.state.config.option.BooleanConfigOption;
import dev.prozilla.pine.core.state.config.option.ConfigOption;
import dev.prozilla.pine.core.state.config.option.IntConfigOption;
import dev.prozilla.pine.core.state.config.option.StringConfigOption;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Manages configuration of the application.
 * @see ConfigOption
 */
public class Config {
	
	private final Map<ConfigKey<?>, ConfigOption<?>> options;
	
	// Predefined keys
	public static final ConfigKey<Integer> FPS = new ConfigKey<>("fps", Integer.class);
	public static final ConfigKey<Boolean> ENABLE_DEPTH_RECALCULATION = new ConfigKey<>("enableDepthRecalculation", Boolean.class);
	public static final ConfigKey<String> DEFAULT_FONT_PATH = new ConfigKey<>("defaultFontPath", String.class);
	public static final ConfigKey<String> COMPANY_NAME = new ConfigKey<>("companyName", String.class);
	public static final ConfigKey<String> APP_NAME = new ConfigKey<>("appName", String.class);
	public static final ConfigKey<Boolean> AUTO_CREATE_DIRECTORIES = new ConfigKey<>("autoCreateDirectories", Boolean.class);
	public static final ConfigKey<Boolean> STOP_ON_EXCEPTION = new ConfigKey<>("stopOnException", Boolean.class);
	
	// Predefines options
	/** Target frames per second. When set to <code>0</code>, fps is uncapped. Defaults to <code>120</code>. */
	public final IntConfigOption fps = new IntConfigOption(Application.DEFAULT_TARGET_FPS, (fps) -> fps >= 0);
	/** Determines whether depth values will be recalculated when new entities are added to the scene. Defaults to <code>true</code>. */
	public final BooleanConfigOption enableDepthRecalculation = new BooleanConfigOption(true);
	/** Default font used to render text elements. Defaults to <code>null</code>. */
	public final StringConfigOption defaultFontPath = new StringConfigOption(null);
	/** The name of the company behind the application. Defaults to {@code null}. */
	public final StringConfigOption companyName = new StringConfigOption(null);
	/** The name of the application. Defaults to {@code "Untitled"}. */
	public final StringConfigOption appName = new StringConfigOption("Untitled", Objects::nonNull);
	/** Enables the automatic creation of directories. Defaults to {@code true}. */
	public final BooleanConfigOption autoCreateDirectories = new BooleanConfigOption(true);
	/** Stops the application when an exception occurs. Defaults to {@code false}. */
	public final BooleanConfigOption stopOnException = new BooleanConfigOption(false);
	
	/** Options related to rendering. */
	public final RenderConfig rendering = new RenderConfig();
	/** Options related to logging. */
	public final LogConfig logging = new LogConfig();
	/** Options related to the application window. */
	public final WindowConfig window = new WindowConfig();
	/** Options related to storage. */
	public final StorageConfig storage = new StorageConfig();
	/** Options related to input. */
	public final InputConfig input = new InputConfig();
	
	private final Logger logger;
	
	public Config() {
		this(null);
	}
	
	public Config(Application application) {
		if (application != null) {
			logger = application.getLogger();
		} else {
			logger = Logger.system;
		}
		
		options = new HashMap<>();
		
		// Add predefined options
		addOption(FPS, fps);
		addOption(ENABLE_DEPTH_RECALCULATION, enableDepthRecalculation);
		addOption(DEFAULT_FONT_PATH, defaultFontPath);
		addOption(COMPANY_NAME, companyName);
		addOption(APP_NAME, appName);
		addOption(AUTO_CREATE_DIRECTORIES, autoCreateDirectories);
		addOption(STOP_ON_EXCEPTION, stopOnException);
		
		addOption(RenderConfig.FALLBACK_RENDER_COLOR, rendering.fallbackRenderColor);
		addOption(RenderConfig.ENABLE_BLEND, rendering.enableBlend);
		addOption(RenderConfig.ENABLE_DEPTH_TEST, rendering.enableDepthTest);
		addOption(RenderConfig.RENDER_MODE, rendering.renderMode);
		addOption(RenderConfig.SNAP_PIXELS, rendering.snapPixels);
		addOption(RenderConfig.ENABLE_SHADOWS, rendering.enableShadows);
		addOption(RenderConfig.SHADOW_MAP_SIZE, rendering.shadowMapSize);
		addOption(RenderConfig.SHADOW_DISTANCE, rendering.shadowDistance);
		
		addOption(LogConfig.ENABLE_LOGS, logging.enableLogs);
		addOption(LogConfig.PREFIX, logging.prefix);
		addOption(LogConfig.OUTPUT_LAYER, logging.outputHandler);
		addOption(LogConfig.ERROR_LAYER, logging.errorHandler);
		addOption(LogConfig.WARN_LAYER, logging.warningHandler);
		addOption(LogConfig.ENABLE_ANSI, logging.enableAnsi);
		addOption(LogConfig.ENABLE_APPLICATION_STATE_LOGS, logging.enableApplicationStateLogs);
		addOption(LogConfig.ENABLE_ASSET_POOL_LOGS, logging.enableAssetPoolLogs);
		addOption(LogConfig.ENABLE_TIMESTAMPS, logging.enableTimestamps);
		
		addOption(WindowConfig.WIDTH, window.width);
		addOption(WindowConfig.HEIGHT, window.height);
		addOption(WindowConfig.TITLE, window.title);
		addOption(WindowConfig.ICON, window.icon);
		addOption(WindowConfig.SHOW_DECORATIONS, window.showDecorations);
		addOption(WindowConfig.FULLSCREEN, window.fullscreen);
		addOption(WindowConfig.ENABLE_VSYNC, window.enableVSync);
		addOption(WindowConfig.ENABLE_TOGGLE_FULLSCREEN, window.enableToggleFullscreen);
		
		addOption(StorageConfig.ENABLE_LOCAL_STORAGE, storage.enableLocalStorage);
		addOption(StorageConfig.LOAD_ON_READ, storage.loadOnRead);
		addOption(StorageConfig.SAVE_ON_WRITE, storage.saveOnWrite);
		
		addOption(InputConfig.ENABLE_KEYBOARD, input.enableKeyboard);
		addOption(InputConfig.ENABLE_MOUSE, input.enableMouse);
		addOption(InputConfig.ENABLE_GAMEPAD, input.enableGamepad);
	}
	
	/**
	 * Adds a new config option with a given key.
	 * @param key Key of the config option
	 * @param option Config option
	 * @param <T> Type of the option
	 * @throws IllegalStateException If <code>key</code> is already associated with an option.
	 */
	public <T> void addOption(ConfigKey<T> key, ConfigOption<T> option) throws IllegalStateException {
		if (options.containsKey(key)) {
			throw new IllegalStateException(String.format("option with key '%s' already exists", key));
		}
		
		option.setLogger(logger);
		
		options.put(key, option);
	}
	
	public void removeOption(ConfigKey<?> key) throws IllegalStateException {
		if (!options.containsKey(key)) {
			throw new IllegalStateException(String.format("option with key '%s' does not exist", key));
		}
		
		ConfigOption<?> option = options.remove(key);
		option.destroy();
	}
	
	/**
	 * Checks whether this config has an option with a given key.
	 * @param key Key of the option
	 */
	public boolean hasOption(ConfigKey<?> key) {
		return options.containsKey(key);
	}
	
	public String getOption(String key) {
		for (ConfigKey<?> candidateKey : options.keySet()) {
			if (candidateKey.key().equalsIgnoreCase(key)) {
				return String.valueOf(getOption(candidateKey));
			}
		}
		return null;
	}
	
	/**
	 * Returns the value of an option.
	 * @param key Key of the config option
	 * @return Value of the option associated with <code>key</code>
	 * @param <T> Type of the option
	 */
	public <T> T getOption(ConfigKey<T> key) {
		@SuppressWarnings("unchecked")
		ConfigOption<T> option = (ConfigOption<T>)options.get(key);
		
		return option.getValue();
	}
	
	@SuppressWarnings("unchecked")
	public <T> void setOption(String key, T value) {
		for (ConfigKey<?> candidateKey : options.keySet()) {
			if (candidateKey.key().equalsIgnoreCase(key) && candidateKey.type().isInstance(value)) {
				setOption((ConfigKey<T>)candidateKey, value);
				return;
			}
		}
	}
	
	/**
	 * Sets the value of an option.
	 * @param key Key of the config option
	 * @param value New value for the option associated with <code>key</code>
	 * @param <T> Type of the option
	 * @throws IllegalArgumentException If the option has a validator that evaluates to <code>false</code> for <code>value</code>.
	 */
	public <T> void setOption(ConfigKey<T> key, T value) throws IllegalArgumentException {
		@SuppressWarnings("unchecked")
		ConfigOption<T> option = (ConfigOption<T>)options.get(key);
		
		if (!option.isValidValue(value)) {
			throw new IllegalArgumentException(String.format("Invalid value for option with key '%s': %s", key, value));
		}
		
		option.setValue(value);
	}
	
	/**
	 * Resets an option to its initial value.
	 * @param key Key of the config option
	 */
	public void resetOption(ConfigKey<?> key) {
		ConfigOption<?> option = options.get(key);
		option.reset();
	}
	
	public Collection<ConfigKey<?>> getKeys() {
		return options.keySet();
	}
	
	/**
	 * Returns the collection of options in this configuration.
	 */
	public Collection<ConfigOption<?>> getOptions() {
		return options.values();
	}
	
	/**
	 * Copies all options from another config.
	 * @param otherConfig Config to copy from
	 */
	public void copyFrom(Config otherConfig) {
		copyFrom(otherConfig, otherConfig.getKeys());
	}
	
	/**
	 * Copies all options from another config based on a collection of keys.
	 * @param otherConfig The config to copy from
	 * @param keys The keys of the options to copy
	 */
	public void copyFrom(Config otherConfig, Collection<ConfigKey<?>> keys) {
		for (ConfigKey<?> key : keys) {
			if (hasOption(key) && otherConfig.hasOption(key)) {
				copyFrom(otherConfig, key);
			}
		}
	}
	
	/**
	 * Copies an option with a given key from another config.
	 * @param otherConfig Config to copy from
	 * @param key Key of the option to copy
	 */
	public <T> void copyFrom(Config otherConfig, ConfigKey<T> key) {
		@SuppressWarnings("unchecked")
		ConfigOption<T> option = (ConfigOption<T>)options.get(key);
		option.setValue(otherConfig.getOption(key));
	}
	
	/**
	 * Resets all config options to their initial values.
	 */
	public void reset() {
		for (ConfigOption<?> option : options.values()) {
			option.reset();
		}
	}
}
