package dev.prozilla.pine.common.asset.pool;

import dev.prozilla.pine.common.asset.Asset;
import dev.prozilla.pine.common.event.EventListener;
import dev.prozilla.pine.common.lifecycle.Destructible;
import dev.prozilla.pine.common.logging.Logger;
import dev.prozilla.pine.common.system.PathUtils;
import dev.prozilla.pine.common.util.checks.Checks;
import org.jetbrains.annotations.Contract;

import java.util.*;

/**
 * Base class for pools of assets.
 * Pools manage asset loading efficiently by avoiding loading assets multiple times.
 * @param <T> The type of assets in this pool
 */
public abstract class AssetPool<T extends Asset> implements Destructible {
	
	protected final Map<String, T> pool;
	protected final AssetPoolEventDispatcher<T> eventDispatcher;
	protected StringBuilder errorBuilder;
	
	public static final String UNKNOWN_ERROR = "Unknown error";
	public static final String NOT_FOUND_ERROR = "File not found";
	
	public AssetPool() {
		pool = new HashMap<>();
		eventDispatcher = new AssetPoolEventDispatcher<>();
		errorBuilder = new StringBuilder();
	}
	
	/**
	 * Loads an asset from a path or retrieves it from the pool if it has already been loaded once.
	 *
	 * <p>This method is protected because some subclasses may require additional parameters to load an asset.</p>
	 * @param path The path of the asset
	 * @return The asset, or {@code null} if it failed to load.
	 */
	protected T load(String path) {
		Checks.isNotNull(path, "path");
		path = normalize(path);
		String key = createKey(path);
		if (pool.containsKey(key)) {
			prepareNext();
			return pool.get(key);
		}
		
		eventDispatcher.invoke(AssetPoolEvent.Type.LOADING, this, path);
		
		// Create asset
		T asset;
		try {
			asset = createAsset(path);
		} catch (Exception exception) {
			return fail(path, "Failed to load asset", exception);
		}
		
		// Verify asset
		if (asset == null) {
			return null;
		}
		
		eventDispatcher.invoke(AssetPoolEvent.Type.LOADED, this, path);
		pool.put(key, asset);
		prepareNext();
		return asset;
	}
	
	protected String pathToKey(String path) {
		Checks.isNotNull(path, "path");
		path = normalize(path);
		return createKey(path);
	}
	
	/**
	 * Prepares this pool for the next asset.
	 */
	protected void prepareNext() {
		errorBuilder = new StringBuilder();
	}
	
	/**
	 * Creates a new asset from a normalized path.
	 * @param path The normalized path
	 * @return The new asset, or {@code null} if the asset creation failed.
	 */
	protected abstract T createAsset(String path);
	
	/**
	 * Utility method for marking the asset creation as failed and reporting an error message.
	 * @return {@code null}
	 * @see #fail(String, String, Exception)
	 */
	protected T fail(String path) {
		return fail(path, null, null);
	}
	
	/**
	 * Utility method for marking the asset creation as failed and reporting an error message.
	 * @param reason The reason of the failure
	 * @return {@code null}
	 * @see #fail(String, String, Exception) 
	 */
	protected T fail(String path, String reason) {
		return fail(path, reason, null);
	}
	
	/**
	 * Utility method for marking the asset creation as failed and reporting an error message.
	 * @return {@code null}
	 * @see #fail(String, String, Exception) 
	 */
	protected T fail(String path, Exception exception) {
		return fail(path, null, exception);
	}
	
	/**
	 * Utility method for marking the asset creation as failed and reporting an error message.
	 * <p>
	 *     This method should only be called at the end of the pipeline. Intermediate errors should be reported using {@link #error(String)}.
	 * </p>
	 * @param reason The reason of the failure
	 * @return {@code null}
	 */
	@Contract("_, _, _ -> null")
	protected T fail(String path, String reason, Exception exception) {
		if (!errorBuilder.isEmpty()) {
			error(reason);
			reason = errorBuilder.toString();
		}
		
		if (!eventDispatcher.invoke(AssetPoolEvent.Type.FAILED, this, path, reason, exception)) {
			String message = String.format("Failed to load asset: %s", path);
			if (reason != null) {
				message += System.lineSeparator() + reason;
			}
			Logger.system.error(message, exception);
		}
		
		prepareNext();
		return null;
	}
	
	/**
	 * Prepends an error message to the current error string.
	 * <p>
	 *     The final concatenation of all error messages is appended to the reason and reported when {@link #fail(String, String, Exception)} is called.
	 * </p>
	 * @param message The error message
	 */
	protected void error(String message) {
		if (message == null) {
			return;
		}
		errorBuilder.insert(0, ": ");
		errorBuilder.insert(0, message);
	}
	
	/**
	 * Returns the assets stored in this pool.
	 * @return The assets stored in this pool.
	 */
	public List<T> getAssets() {
		List<T> assets = new ArrayList<>(pool.size());
		getAssets(assets);
		return assets;
	}
	
	/**
	 * Adds all assets stored in this pool to the given list.
	 */
	public void getAssets(Collection<? super T> out) {
		out.addAll(pool.values());
	}
	
	/**
	 * Removes an asset from this pool.
	 * @param asset The asset to remove
	 * @return {@code false} if {@code path} does not match any asset or matches a different asset in this pool.
	 */
	public boolean remove(T asset) {
		if (asset == null) {
			return false;
		}
		String path = asset.getPath();
		if (path == null) {
			return false;
		}
		String key = createKey(normalize(path));
		boolean removed = pool.remove(key, asset);
		if (removed) {
			eventDispatcher.invoke(AssetPoolEvent.Type.REMOVED, this, path);
		}
		return removed;
	}
	
	/**
	 * Removes an asset from this pool.
	 * @param path The path of the asset to remove
	 * @return {@code false} if {@code path} does not match any asset in this pool.
	 */
	protected boolean remove(String path) {
		if (path == null) {
			return false;
		}
		String key = createKey(normalize(path));
		boolean removed = pool.remove(key) != null;
		if (removed) {
			eventDispatcher.invoke(AssetPoolEvent.Type.REMOVED, this, path);
		}
		return removed;
	}
	
	/**
	 * Destroys all assets in this pool and removes them.
	 */
	@Override
	public void destroy() {
		Destructible.destroyAndClear(pool.values());
	}
	
	/**
	 * Returns the number of assets in this pool.
	 * @return The number of assets in this pool.
	 */
	public int count() {
		return pool.size();
	}
	
	/**
	 * Creates a key for the current asset.
	 * @param path The normalized path of the asset
	 * @return The new key.
	 */
	protected String createKey(String path) {
		return path;
	}
	
	/**
	 * Normalizes a path.
	 * @param path The path
	 * @return The normalized path.
	 */
	protected String normalize(String path) {
		return PathUtils.removeLeadingSlash(path);
	}
	
	public void printInfo() {
		printInfo(Logger.system);
	}
	
	public void printInfo(Logger logger) {
		logger.log(getClass().getSimpleName() + ": " + count());
	}
	
	public final EventListener<AssetPoolEvent<T>> addListener(AssetPoolEvent.Type type, EventListener<AssetPoolEvent<T>> listener) {
		return eventDispatcher.addListener(type, listener);
	}
	
	public final void removeListener(AssetPoolEvent.Type type, EventListener<AssetPoolEvent<T>> listener) {
		eventDispatcher.removeListener(type, listener);
	}
	
}
