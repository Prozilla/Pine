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

import java.util.function.Consumer;

public class Script extends Component implements Initializable, Updatable, Renderable {
	
	public boolean applyTimeScale;
	
	public Script() {
		applyTimeScale = true;
	}
	
	@Override
	public void init() {}
	
	public void input(Input input, float deltaTime) {}
	
	@Override
	public void render(Renderer renderer) {}
	
	@Override
	public void update(float deltaTime) {}
	
	/**
	 * Adds deserialized data to this entity to be used in this script.
	 * @param directory The directory of the file
	 * @param fileName The name of the file
	 * @param dataType The type of data to deserialize to
	 * @param reader The function to call after deserializing the data
	 * @return The new data component.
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
