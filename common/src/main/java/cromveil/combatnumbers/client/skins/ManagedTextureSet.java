package cromveil.combatnumbers.client.skins;

import cromveil.combatnumbers.core.Constants;
import cromveil.combatnumbers.core.StableId;
import cromveil.combatnumbers.StableIdMapper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.Base64TextureProvider2d;

import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Manages dynamically registered textures.
 * 
 * NOTE: Must be used on the render thread.
 */
public class ManagedTextureSet {

	private final Set<StableId> registered = new LinkedHashSet<>();

	public boolean has(StableId id) {
		return registered.contains(id);
	}

	public void register(StableId id, byte[] pngData) {
		if (registered.contains(id)) {
			return;
		}
		try {
			var textureId = StableIdMapper.to(id);
			var textureManager = Minecraft.getInstance().getTextureManager();
			textureManager.registerProvider(textureId,
					new Base64TextureProvider2d(Base64.getEncoder().encodeToString(pngData)));
			textureManager.getTexture(textureId);
			registered.add(id);
		} catch (Exception e) {
			Constants.LOG.warn("Failed to register texture '{}'", id, e);
		}
	}

	public void releaseAll() {
		var textureManager = Minecraft.getInstance().getTextureManager();
		for (StableId id : registered) {
			textureManager.release(StableIdMapper.to(id));
		}
		registered.clear();
	}
}
