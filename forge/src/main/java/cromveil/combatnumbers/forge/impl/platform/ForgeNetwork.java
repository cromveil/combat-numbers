package cromveil.combatnumbers.forge.impl.platform;

import java.util.function.Consumer;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

import cromveil.combatnumbers.core.Constants;
import cromveil.combatnumbers.forge.ClientPacketHandlers;
import cromveil.combatnumbers.packets.RenderPacket;
import cromveil.combatnumbers.packets.SyncAnimationDataPacket;
import cromveil.combatnumbers.packets.SyncSkinDataPacket;
import cromveil.combatnumbers.packets.SyncSpriteTexturePacket;
import cromveil.combatnumbers.packets.SyncStyleTablePacket;
import cromveil.combatnumbers.platform.IPlatformNetwork;

public class ForgeNetwork implements IPlatformNetwork {

	private final SimpleChannel channel;

	public ForgeNetwork() {
		this.channel = createChannel();
	}

	private static SimpleChannel createChannel() {
		SimpleChannel channel = ChannelBuilder.named(Constants.MOD_ID + ":network")
				.optional()
				.simpleChannel();
		registerMessage(channel, RenderPacket.class, RenderPacket.STREAM_CODEC,
				ClientPacketHandlers::onRender);
		registerMessage(channel, SyncAnimationDataPacket.class, SyncAnimationDataPacket.STREAM_CODEC,
				ClientPacketHandlers::onAnimations);
		registerMessage(channel, SyncSkinDataPacket.class, SyncSkinDataPacket.STREAM_CODEC,
				ClientPacketHandlers::onSkins);
		registerMessage(channel, SyncSpriteTexturePacket.class, SyncSpriteTexturePacket.STREAM_CODEC,
				ClientPacketHandlers::onTextures);
		registerMessage(channel, SyncStyleTablePacket.class, SyncStyleTablePacket.STREAM_CODEC,
				ClientPacketHandlers::onStyleTable);
		return channel.build();
	}

	@SuppressWarnings("unchecked")
	private static <T> void registerMessage(SimpleChannel channel, Class<T> type,
			StreamCodec<?, T> codec, Consumer<T> handler) {
		channel.messageBuilder(type)
				.direction(PacketFlow.CLIENTBOUND)
				.codec((StreamCodec<FriendlyByteBuf, T>) codec)
				.consumerMainThread((packet, ctx) -> handler.accept(packet))
				.add();
	}

	@Override
	public void registerClientbound(CustomPacketPayload.Type type, StreamCodec codec) {
	}

	@Override
	public void sendToPlayer(ServerPlayer player, CustomPacketPayload packet) {
		if (!channel.isRemotePresent(player.connection.getConnection()))
			return;
		channel.send(packet, PacketDistributor.PLAYER.with(player));
	}
}
