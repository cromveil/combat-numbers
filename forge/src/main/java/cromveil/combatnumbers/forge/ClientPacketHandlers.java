package cromveil.combatnumbers.forge;

import cromveil.combatnumbers.StableIdMapper;
import cromveil.combatnumbers.client.FloatingTextFactory;
import cromveil.combatnumbers.core.styles.StyleTable;
import cromveil.combatnumbers.forge.modules.client.SyncReceiver;
import cromveil.combatnumbers.packets.RenderPacket;
import cromveil.combatnumbers.packets.SyncAnimationDataPacket;
import cromveil.combatnumbers.packets.SyncSkinDataPacket;
import cromveil.combatnumbers.packets.SyncSpriteTexturePacket;
import cromveil.combatnumbers.packets.SyncStyleTablePacket;

/**
 * Late-binds client packet handling to the client state created during client setup.
 * Forge builds the network channel during common mod construction, before client setup runs.
 */
public final class ClientPacketHandlers {

	private static FloatingTextFactory factory;
	private static SyncReceiver syncReceiver;

	private ClientPacketHandlers() {}

	public static void bind(FloatingTextFactory factory, SyncReceiver syncReceiver) {
		ClientPacketHandlers.factory = factory;
		ClientPacketHandlers.syncReceiver = syncReceiver;
	}

	public static void onRender(RenderPacket packet) {
		if (factory == null)
			return;
		factory.onRenderPacket(packet.entityId(), packet.value(),
				packet.skinIndex(), packet.animationIndex());
	}

	public static void onAnimations(SyncAnimationDataPacket packet) {
		if (syncReceiver == null)
			return;
		syncReceiver.setAnimations(packet.animations());
	}

	public static void onSkins(SyncSkinDataPacket packet) {
		if (syncReceiver == null)
			return;
		syncReceiver.setSkins(packet.skins());
	}

	public static void onTextures(SyncSpriteTexturePacket packet) {
		if (syncReceiver == null)
			return;
		syncReceiver.setTextures(packet.textures());
	}

	public static void onStyleTable(SyncStyleTablePacket packet) {
		if (syncReceiver == null)
			return;
		syncReceiver.setStyleTable(new StyleTable(
				packet.skinIds().stream().map(StableIdMapper::from).toList(),
				packet.animationIds().stream().map(StableIdMapper::from).toList()));
	}
}
