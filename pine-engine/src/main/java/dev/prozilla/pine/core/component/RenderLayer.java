package dev.prozilla.pine.core.component;

// TODO: Add way to visualize this in 3D by scaling the depth value and adding more space between different layers/parents.
/**
 * Orders entities into layers on the z-axis based on their z-indices.
 */
public class RenderLayer extends Component {
	
	/** Z-index of the entity, highest values are rendered first. */
	private int zIndex;
	/** If true, sets the depth of children to a lower value than the parent. */
	private boolean renderChildrenBelow;
	
	public RenderLayer() {
		this(false);
	}
	
	public RenderLayer(boolean renderChildrenBelow) {
		this.renderChildrenBelow = renderChildrenBelow;
		zIndex = 0;
	}
	
	public void setRenderChildrenBelow(boolean renderChildrenBelow) {
		if (this.renderChildrenBelow == renderChildrenBelow) {
			return;
		}
		
		this.renderChildrenBelow = renderChildrenBelow;
		getScene().updateZIndices();
	}
	
	/**
	 * Temporarily sets the z-index of this entity to its parent's z-index, until the proper z-index is calculated.
	 */
	public void updateParent() {
		RenderLayer parentLayer = getComponentAbove(RenderLayer.class);
		if (parentLayer != null) {
			zIndex = parentLayer.getzIndex();
		}
	}
	
	/**
	 * Calculates the z-indices of this entity and its children.
	 * @param zIndex Z-index value before calculation
	 * @return Z-index value after calculation
	 */
	public int calculateZIndex(int zIndex) {
		if (!renderChildrenBelow) {
			this.zIndex = zIndex++;
		}
		
		for (Transform child : getTransform().children) {
			RenderLayer childLayer = child.getComponent(RenderLayer.class);
			if (childLayer != null) {
				zIndex = childLayer.calculateZIndex(zIndex);
			} else {
				for (RenderLayer grandChildLayer : child.getComponentsBelow(RenderLayer.class, ComponentQuery.NEAREST_PATHS)) {
					zIndex = grandChildLayer.calculateZIndex(zIndex);
				}
			}
		}
		
		if (renderChildrenBelow) {
			this.zIndex = zIndex++;
		}
		
		return zIndex;
	}
	
	public int getzIndex() {
		return zIndex;
	}
	
	/**
	 * Updates this layer's local {@code position.z} and recursively updates descendant layers so every layer's
	 * global depth matches its {@code zIndex}.
	 */
	public void updateDepth(int maxZIndex, float depthMultiplier, float parentGlobalZ) {
		float targetGlobalZ = maxZIndex == 0 ? 0f : ((float)zIndex / maxZIndex) * depthMultiplier;
		Transform transform = getTransform();
		transform.position.z = targetGlobalZ - parentGlobalZ;
		updateChildDepths(transform, maxZIndex, depthMultiplier, targetGlobalZ);
	}
	
	private static void updateChildDepths(Transform parent, int maxZIndex, float depthMultiplier, float parentGlobalZ) {
		for (Transform child : parent.children) {
			RenderLayer childLayer = child.getComponent(RenderLayer.class);
			if (childLayer != null) {
				childLayer.updateDepth(maxZIndex, depthMultiplier, parentGlobalZ);
			} else {
				updateChildDepths(child, maxZIndex, depthMultiplier, parentGlobalZ + child.position.z);
			}
		}
	}
	
}
