package dev.prozilla.pine.core.system.standard.layer;

import dev.prozilla.pine.core.component.RenderLayer;
import dev.prozilla.pine.core.component.Transform;
import dev.prozilla.pine.core.entity.EntityChunk;
import dev.prozilla.pine.core.system.update.UpdateSystemBase;

import java.util.ArrayList;
import java.util.List;

public class RenderLayerUpdater extends UpdateSystemBase {
	
	private final List<RenderLayer> rootLayers;
	private int maxZIndex;
	private float depthMultiplier;

	public RenderLayerUpdater() {
		this(1f);
	}

	public RenderLayerUpdater(float depthMultiplier) {
		super(RenderLayer.class);
		this.depthMultiplier = depthMultiplier;
		rootLayers = new ArrayList<>();
	}
	
	public float getDepthMultiplier() {
		return depthMultiplier;
	}
	
	public void setDepthMultiplier(float depthMultiplier) {
		if (this.depthMultiplier == depthMultiplier) {
			return;
		}
		this.depthMultiplier = depthMultiplier;
		updateDepths();
	}

	@Override
	public void update(float deltaTime) {
		updateZIndices();
	}
	
	@Override
	public boolean shouldRun() {
		return false;
	}

	public void updateZIndices() {
		if ((scene.initialized && !application.getConfig().enableDepthRecalculation.get()) || !hasEntityChunks()) {
			return;
		}
		
		rootLayers.clear();
		for (EntityChunk chunk : getChunks()) {
			RenderLayer layer = chunk.getComponent(RenderLayer.class);
			if (isRootLayer(layer)) {
				rootLayers.add(layer);
			}
		}

		int zIndex = 0;
		for (RenderLayer rootLayer : rootLayers) {
			zIndex = rootLayer.calculateZIndex(zIndex);
		}
		maxZIndex = zIndex;
		updateDepths();
	}
	
	private boolean isRootLayer(RenderLayer layer) {
		Transform parent = layer.getTransform().parent;
		while (parent != null) {
			if (parent.getComponent(RenderLayer.class) != null) {
				return false;
			}
			parent = parent.parent;
		}
		return true;
	}
	
	public void updateDepths() {
		if (!hasEntityChunks()) {
			return;
		}
		
		for (RenderLayer rootLayer : rootLayers) {
			Transform parent = rootLayer.getTransform().parent;
			float parentGlobalZ = parent != null ? parent.getGlobalZ() : 0f;
			rootLayer.updateDepth(maxZIndex, depthMultiplier, parentGlobalZ);
		}
		
		if (scene.getSystemManager() != null) {
			scene.getSystemManager().sortEntities();
		}
	}
}
