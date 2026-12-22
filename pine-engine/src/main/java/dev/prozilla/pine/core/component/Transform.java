package dev.prozilla.pine.core.component;

import dev.prozilla.pine.common.math.MathUtils;
import dev.prozilla.pine.common.math.matrix.Matrix4f;
import dev.prozilla.pine.common.math.vector.Vector3f;
import dev.prozilla.pine.common.math.vector.Vector4f;
import dev.prozilla.pine.common.util.checks.Checks;
import dev.prozilla.pine.core.entity.Entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Transform extends Component {
	
	/** Local position */
	public Vector3f position;
	/** Rotation in degrees */
	public Vector3f rotation;
	public Vector3f scale;
	/** The velocity vector is added to the position each frame. */
	public Vector3f velocity;
	public Vector3f origin;
	
	/** Children of the entity */
	public final List<Transform> children;
	/** Parent of the entity */
	public Transform parent;
	
	private final Matrix4f modelMatrix;

	public Transform() {
		this(0, 0, 0);
	}
	
	public Transform(float x, float y, float z) {
		this(new Vector3f(x, y, z));
	}
	
	public Transform(Vector3f position) {
		this(position, new Vector3f());
	}
	
	public Transform(Vector3f position, Vector3f rotation) {
		this.position = position;
		this.rotation = rotation;
		scale = Vector3f.one();
		origin = new Vector3f();
		modelMatrix = new Matrix4f();
		
		children = new ArrayList<>();
		velocity = new Vector3f();
	}
	
	@Override
	public Entity getFirstChild() {
		if (children.isEmpty()) {
			return null;
		}
		
		return children.getFirst().getEntity();
	}
	
	@Override
	public Entity getLastChild() {
		if (children.isEmpty()) {
			return null;
		}
		
		return children.getLast().getEntity();
	}
	
	@Override
	public Entity getChild(int i) {
		if (i < 0 || i >= children.size()) {
			return null;
		}
		return children.get(i).getEntity();
	}
	
	@Override
	public boolean isDescendantOf(Transform parent) {
		Checks.isNotNull(parent, "parent");
		return this.parent != null && (this.parent.equals(parent) || this.parent.isDescendantOf(parent));
	}
	
	@Override
	public Entity getChildWithTag(String tag) {
		Checks.isNotNull(tag, "tag");
		
		for (Transform child : children) {
			if (child.entity.hasTag(tag)) {
				return child.entity;
			}
		}
		
		return null;
	}
	
	@Override
	public Entity getParentWithTag(String tag) {
		Checks.isNotNull(tag, "tag");
		
		if (parent != null && parent.getEntity().hasTag(tag)) {
			return parent.entity;
		}
		
		return null;
	}
	
	@Override
	public <ComponentType extends Component> ComponentType getComponentAbove(Class<ComponentType> componentClass, ComponentQuery query) {
		if (query.includesSelf()) {
			ComponentType component = getComponent(componentClass);
			if (component != null) {
				return component;
			}
		}
		
		if (parent == null) {
			return null;
		}
		
		ComponentType component = parent.getComponent(componentClass);
		
		if (component == null && query.isRecursive()) {
			return parent.getComponentAbove(componentClass, query.withoutSelf());
		}
		
		return component;
	}
	
	@Override
	public <ComponentType extends Component> List<ComponentType> getComponentsAbove(Class<ComponentType> componentClass, ComponentQuery query) {
		ArrayList<ComponentType> components = new ArrayList<>();
		
		Transform currentParent = query.includesSelf() ? this : parent;
		while (currentParent != null) {
			ComponentType component = currentParent.getComponent(componentClass);
			if (component != null) {
				components.add(component);
			}
			if (currentParent == this || query.getMode() == ComponentQuery.Mode.EXHAUSTIVE || (query.isRecursive() && components.isEmpty())) {
				currentParent = currentParent.parent;
			} else {
				currentParent = null;
			}
		}
		
		return components;
	}
	
	@Override
	public <ComponentType extends Component> List<ComponentType> getComponentsBelow(Class<ComponentType> componentClass, ComponentQuery query) {
		ArrayList<ComponentType> components = new ArrayList<>();
		
		List<Transform> currentLevel = new ArrayList<>();
		if (query.includesSelf()) {
			currentLevel.add(this);
		} else {
			currentLevel.addAll(children);
		}
		
		while (!currentLevel.isEmpty() && (query.getMode() != ComponentQuery.Mode.NEAREST_LEVEL || components.isEmpty())) {
			List<Transform> nextLevel = new ArrayList<>();
			for (Transform transform : currentLevel) {
				ComponentType component = transform.getComponent(componentClass);
				if (component != null) {
					components.add(component);
				}
				if (query.isRecursive() && (query.getMode() != ComponentQuery.Mode.NEAREST_PATHS || component == null)) {
					nextLevel.addAll(transform.children);
				}
			}
			currentLevel = nextLevel;
		}
		
		return components;
	}
	
	public float getGlobalX() {
		if (parent == null) {
			return position.x;
		} else {
			return position.x + parent.getGlobalX();
		}
	}
	
	public float getGlobalY() {
		if (parent == null) {
			return position.y;
		} else {
			return position.y + parent.getGlobalY();
		}
	}
	
	public float getGlobalZ() {
		if (parent == null) {
			return position.z;
		} else {
			return position.z + parent.getGlobalZ();
		}
	}
	
	public Vector3f getBackwards() {
		return getForward().negate();
	}
	
	public Vector3f getForward() {
		float pitch = MathUtils.toRadians(getPitch());
		float yaw = MathUtils.toRadians(getYaw());
		float cosY = MathUtils.cos(yaw);
		float sinY = MathUtils.sin(yaw);
		float cosP = MathUtils.cos(pitch);
		float sinP = MathUtils.sin(pitch);
		
		return new Vector3f(sinY * cosP, -sinP, -cosY * cosP);
	}
	
	public Vector3f getLeft() {
		return getRight().negate();
	}
	
	public Vector3f getRight() {
		float yaw = MathUtils.toRadians(getYaw());
		float cos = MathUtils.cos(yaw);
		float sin = MathUtils.sin(yaw);
		return new Vector3f(cos, 0, sin);
	}
	
	public Vector3f getDown() {
		return getUp().negate();
	}
	
	public Vector3f getUp() {
		float pitch = MathUtils.toRadians(getPitch());
		float yaw = MathUtils.toRadians(getYaw());
		float cosY = MathUtils.cos(yaw);
		float sinY = MathUtils.sin(yaw);
		float cosP = MathUtils.cos(pitch);
		float sinP = MathUtils.sin(pitch);
		
		return new Vector3f(sinY * sinP, cosP, -cosY * sinP);
	}
	
	public Matrix4f getModelMatrix() {
		if (parent != null) {
			modelMatrix.set(parent.getModelMatrix());
		} else {
			modelMatrix.setIdentity();
		}
		
		return modelMatrix.translate(origin)
			.translate(position)
			.rotation(rotation)
			.scale(scale)
			.translate(-origin.x, -origin.y, -origin.z);
	}
	
	/**
	 * Rotates a vector by this transform's current rotation.
	 * @param vector The vector to rotate
	 * @return The rotated vector
	 */
	public Vector3f rotateVector(Vector3f vector) {
		Vector4f rotated = new Matrix4f().rotation(rotation.x, rotation.y, rotation.z)
			.multiply(vector.expand(0));
		return new Vector3f(rotated.x, rotated.y, rotated.z);
	}
	
	public float getPitch() {
		return rotation.x;
	}
	
	public float getYaw() {
		return rotation.y;
	}
	
	public float getRoll() {
		return rotation.z;
	}
	
	public void setParent(Transform parent) {
		if (Objects.equals(parent, this.parent)) {
			return;
		}
		
		this.parent = parent;
		entity.invoke(Entity.EventType.PARENT_UPDATE);
	}
	
	public int getChildCount() {
		return children.size();
	}
	
	public void translate(Vector3f delta) {
		Checks.isNotNull(delta, "delta");
		translate(delta.x, delta.y, delta.z);
	}
	
	public void reset() {
		setPosition(0, 0, 0);
		setRotation(0, 0, 0);
		setScale(1, 1, 1);
		setVelocity(0, 0, 0);
		setOrigin(0, 0, 0);
	}
	
	public void translate(float deltaX, float deltaY, float deltaZ) {
		position.add(deltaX, deltaY, deltaZ);
	}
	
	public void setPosition(Vector3f position) {
		Checks.isNotNull(position, "position");
		setPosition(position.x, position.y, position.z);
	}
	
	public void setPosition(float x, float y, float z) {
		position.set(x, y, z);
	}
	
	public void rotate(Vector3f delta) {
		Checks.isNotNull(delta, "delta");
		rotate(delta.x, delta.y, delta.z);
	}
	
	public void rotate(float deltaX, float deltaY, float deltaZ) {
		rotation.add(deltaX, deltaY, deltaZ);
	}
	
	public void setRotation(Vector3f rotation) {
		Checks.isNotNull(rotation, "rotation");
		setRotation(rotation.x, rotation.y, rotation.z);
	}
	
	public void setRotation(float x, float y, float z) {
		rotation.set(x, y, z);
	}
	
	public void setScale(Vector3f scale) {
		Checks.isNotNull(scale, "scale");
		setScale(scale.x, scale.y, scale.z);
	}
	
	public void setScale(float x, float y, float z) {
		scale.set(x, y, z);
	}
	
	public void setVelocity(Vector3f velocity) {
		Checks.isNotNull(velocity, "velocity");
		setVelocity(velocity.x, velocity.y, velocity.z);
	}
	
	public void setVelocity(float x, float y, float z) {
		velocity.set(x, y, z);
	}
	
	public void setOrigin(Vector3f origin) {
		Checks.isNotNull(origin, "origin");
		setOrigin(origin.x, origin.y, origin.z);
	}
	
	public void setOrigin(float x, float y, float z) {
		origin.set(x, y, z);
	}
}
