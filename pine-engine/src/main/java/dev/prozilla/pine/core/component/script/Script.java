package dev.prozilla.pine.core.component.script;

import dev.prozilla.pine.common.lifecycle.Initializable;
import dev.prozilla.pine.common.lifecycle.Renderable;
import dev.prozilla.pine.common.lifecycle.Updatable;
import dev.prozilla.pine.common.property.deserialized.FileDeserializer;
import dev.prozilla.pine.common.system.Directory;
import dev.prozilla.pine.core.component.Component;
import dev.prozilla.pine.core.component.deserialization.DeserializedData;
import dev.prozilla.pine.core.rendering.Renderer;
import dev.prozilla.pine.core.state.input.Input;
import dev.prozilla.pine.core.system.input.InputSystem;
import dev.prozilla.pine.core.system.render.RenderSystem;
import dev.prozilla.pine.core.system.standard.script.ScriptInitializer;
import dev.prozilla.pine.core.system.standard.script.ScriptInputHandler;
import dev.prozilla.pine.core.system.standard.script.ScriptRenderSystem;
import dev.prozilla.pine.core.system.standard.script.ScriptUpdater;
import dev.prozilla.pine.core.system.update.UpdateSystem;

import java.util.function.Consumer;

/**
 * A component that combines different lifecycle stages instead of relying on several decoupled systems for each of them.
 *
 * <p>
 *     One component that stores the data associated with an entity and separate systems that use that data in each of
 *     the scene's stages (e.g., an {@link InputSystem}, {@link UpdateSystem} and a {@link RenderSystem}) can all be
 *     replaced with a single {@link Script} component. The {@link Script} component can store its own data and define
 *     its own logic by hooking into lifecycle stages (e.g., by overriding the {@link #input}, {@link #update} and
 *     {@link #render} methods).
 * </p>
 */
public class Script extends Component implements Initializable, Updatable, Renderable {
	
	public boolean applyTimeScale;
	
	public Script() {
		applyTimeScale = true;
	}
	
	/**
	 * Called when the entity is being initialized.
	 * @see ScriptInitializer
	 */
	@Override
	public void init() {}
	
	/**
	 * Called when the entity is handling input.
	 * @see ScriptInputHandler
	 */
	public void input(Input input, float deltaTime) {}
	
	/**
	 * Called when the entity is being updated.
	 * @see ScriptUpdater
	 */
	@Override
	public void update(float deltaTime) {}
	
	/**
	 * Called after all scripts have been updated.
	 * @see ScriptUpdater
	 */
	public void lateUpdate(float deltaTime) {}
	
	/**
	 * Called when the entity is being rendered.
	 * @see ScriptRenderSystem
	 */
	@Override
	public void render(Renderer renderer) {}
	
	/**
	 * Adds deserialized data to the entity to be used in this script.
	 * @param directory The directory of the file
	 * @param fileName The name of the file
	 * @param dataType The type of data to deserialize to
	 * @param reader The function to call after deserializing the data
	 * @return The new data component.
	 * @see DeserializedData
	 */
	public <Data> DeserializedData<Data> addData(Directory directory, String fileName, Class<Data> dataType, Consumer<FileDeserializer<Data>> reader) {
		DeserializedData<Data> data = getEntity().addComponent(new DeserializedData<Data>() {
			@Override
			public void readData(FileDeserializer<Data> deserializer) {
				super.readData(deserializer);
				if (reader != null) {
					reader.accept(deserializer);
				}
			}
		});
		data.readData(directory, fileName, dataType);
		return data;
	}
	
}
