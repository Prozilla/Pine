package dev.prozilla.pine.core;

import dev.prozilla.pine.core.audio.AudioDevice;
import dev.prozilla.pine.core.audio.HeadlessAudioDevice;
import dev.prozilla.pine.core.rendering.HeadlessRenderer;
import dev.prozilla.pine.core.rendering.Renderer;
import dev.prozilla.pine.core.state.HeadlessTimer;
import dev.prozilla.pine.core.state.Timer;
import dev.prozilla.pine.core.state.input.GuestInput;
import dev.prozilla.pine.core.state.input.HeadlessInput;
import dev.prozilla.pine.core.state.input.Input;

public enum ApplicationMode {
	/** An application that runs independently. */
	HOST(true, true),
	/** An application that runs inside another application. */
	GUEST(false, true) {
		@Override
		public Window createWindow(Application application) {
			return new GuestWindow(application);
		}
		
		@Override
		public AudioDevice createAudioDevice(Application application) {
			return new HeadlessAudioDevice(application);
		}
		
		@Override
		public Input createInput(Application application) {
			return new GuestInput(application);
		}
	},
	/** An application that runs without rendering to a window. */
	HEADLESS(false, false) {
		@Override
		public Window createWindow(Application application) {
			return new HeadlessWindow(application);
		}
		
		@Override
		public Timer createTimer() {
			return new HeadlessTimer();
		}
		
		@Override
		public Renderer createRenderer(Application application) {
			return new HeadlessRenderer(application);
		}
		
		@Override
		public AudioDevice createAudioDevice(Application application) {
			return new HeadlessAudioDevice(application);
		}
		
		@Override
		public Input createInput(Application application) {
			return new HeadlessInput(application);
		}
	};
	
	/** Whether an application in this mode owns the rendering context. */
	public final boolean ownsRendering;
	/** Whether an application in this mode has access to a rendering context. */
	public final boolean hasRendering;
	
	ApplicationMode(boolean ownsRendering, boolean hasRendering) {
		this.ownsRendering = ownsRendering;
		this.hasRendering = hasRendering;
	}
	
	/**
	 * Creates a window for an application in this mode.
	 */
	public Window createWindow(Application application) {
		return new Window(application);
	}
	
	/**
	 * Creates a timer for an application in this mode.
	 */
	public Timer createTimer() {
		return new Timer();
	}
	
	/**
	 * Creates a renderer for an application in this mode.
	 */
	public Renderer createRenderer(Application application) {
		return new Renderer(application);
	}
	
	/**
	 * Creates an audio device for an application in this mode.
	 */
	public AudioDevice createAudioDevice(Application application) {
		return new AudioDevice(application);
	}
	
	/**
	 * Creates an input handler for an application in this mode.
	 */
	public Input createInput(Application application) {
		return new Input(application);
	}
	
}
