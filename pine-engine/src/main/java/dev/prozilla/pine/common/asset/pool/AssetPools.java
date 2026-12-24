package dev.prozilla.pine.common.asset.pool;

import dev.prozilla.pine.common.asset.Asset;
import dev.prozilla.pine.common.logging.Logger;

import java.util.*;

/**
 * Contains asset pools that manage assets efficiently,
 * by avoiding loading assets multiple times.
 */
public final class AssetPools {
	
	private AssetPools() {}
	
	// Pools
	public static final ImagePool images = new ImagePool();
	public static final TexturePool textures = new TexturePool(images);
	public static final CubemapPool cubemaps = new CubemapPool(images);
	public static final FontPool fonts = new FontPool();
	public static final StyleSheetPool styleSheets = new StyleSheetPool();
	public static final ViewPool views = new ViewPool();
	public static final AudioSourcePool audioSources = new AudioSourcePool();
	public static final ShaderPool shaders = new ShaderPool();
	public static final DirectoryWatcherPool directoryWatchers = new DirectoryWatcherPool();
	public static final ModelPool models = new ModelPool();
	
	private static final AssetPool<?>[] pools = new AssetPool[] {
		images,
		textures,
		cubemaps,
		fonts,
		styleSheets,
		views,
		audioSources,
		shaders,
		directoryWatchers,
		models
	};
	
	private static final Set<Asset> heldAssets = new HashSet<>();
	
	public static void holdAssets() {
		Set<Asset> previousAssets = null;
		if (!heldAssets.isEmpty()) {
			// Store previously held assets so they don't get held twice
			previousAssets = new HashSet<>(heldAssets);
			heldAssets.clear();
		}
		
		getAssets(heldAssets);
		for (Asset asset : heldAssets) {
			asset.hold();
		}
		
		if (previousAssets != null) {
			for (Asset asset : previousAssets) {
				asset.drop();
			}
		}
	}
	
	public static void dropAssets() {
		for (Asset asset : heldAssets) {
			asset.drop();
		}
		heldAssets.clear();
	}
	
	public static List<? super Asset> getAssets() {
		ArrayList<Asset> assets = new ArrayList<>();
		getAssets(assets);
		return assets;
	}
	
	public static void getAssets(Collection<? super Asset> out) {
		for (AssetPool<?> pool : pools) {
			pool.getAssets(out);
		}
	}
	
	/**
	 * Clears all asset pools.
	 */
	public static void clear() {
		for (AssetPool<?> pool : pools) {
			pool.destroy();
		}
		heldAssets.clear();
	}
	
	/**
	 * Logs the amount of each type of asset in the asset pool.
	 */
	public static void printInfo() {
		printInfo(Logger.system);
	}
	
	/**
	 * Logs the amount of each type of asset in the asset pool.
	 */
	public static void printInfo(Logger logger) {
		logger.log("Resource pool summary:");
		logger.log("Images: " + images.count());
		logger.log("Textures: " + textures.count());
		logger.log("Cubemaps: " + cubemaps.count());
		logger.log("Texture arrays: " + textures.textureArrayCount());
		logger.log("Fonts: " + fonts.count());
		logger.log("Style sheets: " + styleSheets.count());
		logger.log("Views: " + views.count());
		logger.log("Audio sources: " + audioSources.count());
		logger.log("Shaders: " + shaders.count());
		logger.log("Directory watchers: " + directoryWatchers.count());
		logger.log("Models: " + models.count());
	}
	
}
