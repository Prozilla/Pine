package dev.prozilla.pine.examples.sokoban;

import dev.prozilla.pine.common.Holdable;
import dev.prozilla.pine.common.asset.audio.AudioSource;
import dev.prozilla.pine.common.asset.pool.AssetPools;
import dev.prozilla.pine.common.asset.text.Font;
import dev.prozilla.pine.common.system.Color;
import dev.prozilla.pine.core.Application;
import dev.prozilla.pine.core.ApplicationManager;
import dev.prozilla.pine.examples.sokoban.level.Level;
import dev.prozilla.pine.examples.sokoban.request.NextLevelRequest;
import dev.prozilla.pine.examples.sokoban.scene.GameScene;
import dev.prozilla.pine.extensions.pinet.component.NetworkManager;

public class GameManager extends ApplicationManager {
	
	public static GameManager instance;
	
	public Font font;
	private AudioSource music;
	
	public Level level;
	public int completedCrates;
	
	private SessionConfig sessionConfig;
	public NetworkManager network;
	
	public static final boolean ENABLE_MUSIC = false;
	public static final boolean ENABLE_LEVEL_GENERATION = true;
	public static final boolean ENABLE_NETWORK_DEBUGGING = false;
	public static final int TILE_SIZE = 64;
	public static final Color BACKGROUND_COLOR = Color.hex("#3399da");
	
	public GameManager(Application application) {
		super(application);
		
		completedCrates = 0;
		
		instance = this;
	}
	
	@Override
	public void onInit(long window) {
		font = Holdable.hold(AssetPools.fonts.load("fonts/poppins/Poppins-Regular.ttf"));
		
		// Play background music
		if (ENABLE_MUSIC || !Application.isDevMode()) {
			music = Holdable.hold(AssetPools.audioSources.load("audio/pixel-playground.ogg"));
			music.init();
			music.setVolume(0.21f);
			music.setLoop(true);
			music.play();
		}
	}
	
	@Override
	public void onDestroy() {
		font = Holdable.drop(font);
		music = Holdable.drop(music);
	}
	
	public void hostGame(int port) {
		sessionConfig = new SessionConfig(true, null, port);
		application.loadScene(new GameScene());
	}
	
	public void joinGame(String address, int port) {
		sessionConfig = new SessionConfig(false, address, port);
		application.loadScene(new GameScene());
	}
	
	public void loadMenu() {
		application.loadScene(0);
	}
	
	public SessionConfig getSessionConfig() {
		return sessionConfig;
	}
	
	public boolean isMultiplayer() {
		return sessionConfig != null;
	}
	
	public boolean isHost() {
		return sessionConfig == null || sessionConfig.hosting;
	}
	
	public void leaveSession() {
		sessionConfig = null;
		application.loadScene(0);
	}
	
	public void setCompletedCrateCount(int completedCrates) {
		this.completedCrates = completedCrates;
		if (completedCrates >= getCrateCount() && isHost() && network != null) {
			network.send(new NextLevelRequest());
		}
	}
	
	public int getCrateCount() {
		return level != null ? level.getCrateCount() : 0;
	}
	
	public record SessionConfig(boolean hosting, String address, int port) {}
	
}
