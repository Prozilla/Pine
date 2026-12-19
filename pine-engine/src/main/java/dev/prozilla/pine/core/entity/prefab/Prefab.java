package dev.prozilla.pine.core.entity.prefab;

import dev.prozilla.pine.common.math.vector.Vector3f;
import dev.prozilla.pine.common.property.adaptive.AdaptiveVector3fProperty;
import dev.prozilla.pine.common.property.vector.Vector3fProperty;
import dev.prozilla.pine.common.util.checks.Checks;
import dev.prozilla.pine.common.util.function.mapper.Mapper;
import dev.prozilla.pine.core.component.Component;
import dev.prozilla.pine.core.component.Transform;
import dev.prozilla.pine.core.component.animation.AnimationData;
import dev.prozilla.pine.core.component.driver.TransformDriver;
import dev.prozilla.pine.core.entity.Entity;
import dev.prozilla.pine.core.scene.Scene;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

/**
 * Abstract class representing a prefab for creating entities with predefined components and values.
 */
@Components({ Transform.class })
public class Prefab {
	
	protected String name;
	protected String tag;
	protected boolean isActive = true;
	protected final List<Prefab> children;
	protected final List<Mapper<Entity, Component>> componentFactories;
	
	protected AdaptiveVector3fProperty positionProperty;
	protected AdaptiveVector3fProperty rotationProperty;
	protected AdaptiveVector3fProperty scaleProperty;
	protected AdaptiveVector3fProperty originProperty;
	
	public Prefab() {
		children = new ArrayList<>();
		componentFactories = new ArrayList<>();
		positionProperty = AdaptiveVector3fProperty.adapt(new Vector3f());
		rotationProperty = AdaptiveVector3fProperty.adapt(new Vector3f());
		scaleProperty = AdaptiveVector3fProperty.adapt(Vector3f.one());
		originProperty = AdaptiveVector3fProperty.adapt(new Vector3f());
	}
	
	public String getName() {
		return name;
	}
	
	public void setName(String name) {
		this.name = name;
	}
	
	public void setTag(String tag) {
		this.tag = tag;
	}
	
	public boolean isActive() {
		return isActive;
	}
	
	public void setActive(boolean active) {
		isActive = active;
	}
	
	public int getChildCount() {
		return children.size();
	}
	
	public List<Prefab> getChildren() {
		return children;
	}
	
	public void addChildren(Prefab... children) {
		addChildren(List.of(children));
	}
	
	public void addChildren(Collection<? extends Prefab> children) {
		this.children.addAll(children);
	}
	
	public void addChild(Prefab child) {
		Checks.isNotNull(child, "child");
		children.add(child);
	}
	
	public boolean removeChild(Prefab child) {
		return children.remove(child);
	}
	
	public int getComponentCount() {
		return componentFactories.size();
	}
	
	public List<Mapper<Entity, Component>> getComponents() {
		return componentFactories;
	}
	
	public Mapper<Entity, Component> addComponent(Supplier<Component> componentFactory) {
		return addComponent((entity) -> componentFactory.get());
	}
	
	public Mapper<Entity, Component> addComponent(Mapper<Entity, Component> componentFactory) {
		Checks.isNotNull(componentFactory, "componentFactory");
		componentFactories.add(componentFactory);
		return componentFactory;
	}
	
	public boolean removeComponent(Mapper<Entity, Component> componentFactory) {
		return componentFactories.remove(componentFactory);
	}
	
	public Vector3f getPosition() {
		return positionProperty.getValue();
	}
	
	public AdaptiveVector3fProperty getPositionProperty() {
		return positionProperty;
	}
	
	public void setPosition(Vector3f position) {
		positionProperty = AdaptiveVector3fProperty.adapt(position);
	}
	
	public void setPosition(Vector3fProperty position) {
		positionProperty = AdaptiveVector3fProperty.adapt(position);
	}
	
	public Vector3f getRotation() {
		return rotationProperty.getValue();
	}
	
	public AdaptiveVector3fProperty getRotationProperty() {
		return rotationProperty;
	}
	
	public void setRotation(Vector3f rotation) {
		rotationProperty = AdaptiveVector3fProperty.adapt(rotation);
	}
	
	public void setRotation(Vector3fProperty rotation) {
		rotationProperty = AdaptiveVector3fProperty.adapt(rotation);
	}
	
	public Vector3f getScale() {
		return scaleProperty.getValue();
	}
	
	public AdaptiveVector3fProperty getScaleProperty() {
		return scaleProperty;
	}
	
	public void setScale(Vector3f scale) {
		scaleProperty = AdaptiveVector3fProperty.adapt(scale);
	}
	
	public void setScale(Vector3fProperty scale) {
		scaleProperty = AdaptiveVector3fProperty.adapt(scale);
	}
	
	public Vector3f getOrigin() {
		return originProperty.getValue();
	}
	
	public AdaptiveVector3fProperty getOriginProperty() {
		return originProperty;
	}
	
	public void setOrigin(Vector3f origin) {
		originProperty = AdaptiveVector3fProperty.adapt(origin);
	}
	
	public void setOrigin(Vector3fProperty origin) {
		originProperty = AdaptiveVector3fProperty.adapt(origin);
	}
	
	public Entity instantiate(Scene scene, Vector3f position) {
		Checks.isNotNull(position, "position");
		return instantiate(scene, position.x, position.y, position.z);
	}
	
	/**
	 * Creates a new entity instance with the prefab's default components.
	 * @param scene The scene to add this entity to.
	 * @param x X position
	 * @param y Y position
	 * @param z Z position
	 * @return A new entity instance.
	 */
	public Entity instantiate(Scene scene, float x, float y, float z) {
		Entity entity = instantiate(scene);
		entity.transform.setPosition(x, y, z);
		return entity;
	}
	
	/**
	 * Creates a new entity instance with the prefab's default components at position (0, 0, 0).
	 * @param scene The scene to add this entity to.
	 * @return A new entity instance.
	 */
	public Entity instantiate(Scene scene) {
		Entity entity;
		if (name != null) {
			entity = new Entity(scene, name);
		} else {
			entity = new Entity(scene);
		}
		
		try {
			apply(entity);
		} catch (RuntimeException e) {
			String message = "Failed to instantiate prefab";
			if (name != null) {
				message += ": " + name;
			}
			
			scene.getLogger().error(message, e);
		}
		
		if (!isActive) {
			entity.setActive(false);
		}
		
		return entity;
	}
	
	/**
	 * Adds this prefab's predefined components to a given entity and copies values from this prefab.
	 */
	protected void apply(Entity entity) {
		if (tag != null) {
			entity.tag = tag;
		}
		
		entity.transform.setPosition(positionProperty.getValue());
		entity.transform.setRotation(rotationProperty.getValue());
		entity.transform.setScale(scaleProperty.getValue());
		entity.transform.setOrigin(originProperty.getValue());
		if (positionProperty.isDynamic() || rotationProperty.isDynamic() || scaleProperty.isDynamic() || originProperty.isDynamic()) {
			AnimationData animationData = entity.addComponent(new AnimationData());
			TransformDriver driver = entity.addComponent(new TransformDriver(animationData));
			
			if (positionProperty.isDynamic()) {
				driver.setPositionProperty(positionProperty);
			}
			if (rotationProperty.isDynamic()) {
				driver.setRotationProperty(rotationProperty);
			}
			if (scaleProperty.isDynamic()) {
				driver.setScaleProperty(scaleProperty);
			}
			if (originProperty.isDynamic()) {
				driver.setOriginProperty(originProperty);
			}
		}
		
		for (Prefab child : getChildren()) {
			entity.addChild(child);
		}
		
		for (Mapper<Entity, Component> componentFactory : getComponents()) {
			entity.addComponent(componentFactory.map(entity));
		}
	}
	
}
