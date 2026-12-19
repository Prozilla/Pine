package dev.prozilla.pine.examples.flappybird.entity;

import dev.prozilla.pine.common.asset.text.Font;
import dev.prozilla.pine.common.math.dimension.Dimension;
import dev.prozilla.pine.common.math.dimension.DualDimension;
import dev.prozilla.pine.common.math.vector.Alignment;
import dev.prozilla.pine.common.math.vector.Anchor;
import dev.prozilla.pine.common.math.vector.Direction;
import dev.prozilla.pine.common.system.Color;
import dev.prozilla.pine.core.component.ui.LayoutNode;
import dev.prozilla.pine.core.component.ui.Node;
import dev.prozilla.pine.core.component.ui.NodeEvent;
import dev.prozilla.pine.core.component.ui.TextInputNode;
import dev.prozilla.pine.core.entity.Entity;
import dev.prozilla.pine.core.entity.prefab.ui.LayoutPrefab;
import dev.prozilla.pine.core.entity.prefab.ui.TextButtonPrefab;
import dev.prozilla.pine.core.entity.prefab.ui.TextInputPrefab;
import dev.prozilla.pine.core.entity.prefab.ui.TextPrefab;
import dev.prozilla.pine.examples.flappybird.EntityTag;
import dev.prozilla.pine.examples.flappybird.GameManager;

public class SettingsPrefab extends LayoutPrefab {
	
	public SettingsPrefab(Font font) {
		removeDefaultStyleSheet();
		setBackgroundColor(Color.white());
		setSize(DualDimension.fullscreen());
		setAlignment(Alignment.CENTER);
		setDistribution(LayoutNode.Distribution.CENTER);
		setAbsolutePosition(true);
		setAnchor(Anchor.CENTER);
		setGap(new Dimension(16));
		setActive(false);
		setTag(EntityTag.SETTINGS);
		
		TextPrefab titlePrefab = new TextPrefab("Options", Color.black());
		titlePrefab.removeDefaultStyleSheet();
		titlePrefab.setFont(font);
		
		LayoutPrefab seed = new LayoutPrefab();
		seed.removeDefaultStyleSheet();
		seed.setDirection(Direction.RIGHT);
		seed.setGap(new Dimension(16));
		seed.setAlignment(Alignment.CENTER);
		
		TextPrefab seedLabel = new TextPrefab("Seed", Color.black());
		seedLabel.removeDefaultStyleSheet();
		seedLabel.setFont(font);
		seedLabel.setFontSize(new Dimension(24));
		
		TextInputPrefab seedInput = new TextInputPrefab(String.valueOf(GameManager.instance.seed));
		seedInput.removeDefaultStyleSheet();
		seedInput.setFont(font);
		seedInput.setFontSize(new Dimension(24));
		seedInput.setColor(Color.white());
		seedInput.setBackgroundColor(Color.black());
		seedInput.setPadding(new DualDimension(16, 8));
		seedInput.setType(TextInputNode.Type.NUMBER);
		
		seed.addChildren(seedLabel, seedInput);
		
		TextButtonPrefab backButton = new TextButtonPrefab("Back");
		backButton.removeDefaultStyleSheet();
		backButton.setColor(Color.white());
		backButton.setBackgroundColor(Color.black());
		backButton.setFont(font);
		backButton.setFontSize(new Dimension(24));
		backButton.setPadding(new DualDimension(16, 8));
		backButton.setClickCallback((entity) -> entity.getParentWithTag(EntityTag.SETTINGS).setActive(false));
		
		addChildren(backButton, seed, titlePrefab);
	}
	
	@Override
	protected void apply(Entity entity) {
		super.apply(entity);
		
		TextInputNode seedInput = entity.getChild(1).getLastChild().getComponent(TextInputNode.class);
		seedInput.getComponent(Node.class).addListener(NodeEvent.Type.INPUT, (event) -> {
			entity.getLocalStorage().setItem("seed", seedInput.getText());
			GameManager.instance.seed = Integer.parseInt(seedInput.getText());
		});
	}
	
}
