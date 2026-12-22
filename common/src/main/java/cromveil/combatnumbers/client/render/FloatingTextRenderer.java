package cromveil.combatnumbers.client.render;

import cromveil.combatnumbers.core.config.IConfigState;
import cromveil.combatnumbers.config.Configs;
import net.minecraft.world.phys.Vec3;

public final class FloatingTextRenderer {

	private FloatingTextRenderer() {
	}

	private static final float MIN_FADE_DISTANCE = 0.5f;

	public static void renderAll(IStrategy strategy, IConfigState config, FloatingTextManager textManager) {
		float baseFontSize = config.get(Configs.BASE_FONT_SIZE).floatValue();
		float nearFadeDistance = config.get(Configs.NEAR_FADE_DISTANCE).floatValue();
		float maxRenderDistance = config.get(Configs.MAX_RENDER_DISTANCE).floatValue();
		float falloffStart = config.get(Configs.DISTANCE_FALLOFF_START).floatValue();
		float falloffEnd = config.get(Configs.DISTANCE_FALLOFF_END).floatValue();
		float minScale = config.get(Configs.DISTANCE_MIN_SCALE).floatValue();
		float fontRef = BillboardHelper.fontReferenceHeight();
		float offsetScale = baseFontSize / fontRef;
		double maxRenderDistanceSq = (double) maxRenderDistance * maxRenderDistance;
		Vec3 camPos = strategy.camPos();

		for (FloatingText text : textManager.getActive()) {
			Vec3 worldPos = text.worldPos;
			double distanceSq = camPos.distanceToSqr(worldPos);
			if (distanceSq > maxRenderDistanceSq)
				continue;

			if (strategy.cull(text))
				continue;

			float alpha = text.getAlpha();
			if (alpha <= 0f)
				continue;

			double distance = Math.sqrt(distanceSq);
			if (distance < nearFadeDistance) {
				float t = (float) Math.clamp(
						(distance - MIN_FADE_DISTANCE) / (nearFadeDistance - MIN_FADE_DISTANCE),
						0.0, 1.0);
				alpha *= t;
				if (alpha <= 0f)
					continue;
			}

			float perceivedScale;
			if (distance <= falloffStart) {
				perceivedScale = 1.0f;
			} else if (distance >= falloffEnd) {
				perceivedScale = minScale;
			} else {
				float t = (float) ((distance - falloffStart) / (falloffEnd - falloffStart));
				perceivedScale = 1.0f + (minScale - 1.0f) * t;
			}

			float animScale = text.getScaleMultiplier();
			float scale = baseFontSize * text.scale * animScale;
			float rot = text.getRotation();
			float offX = text.getOffsetX() * offsetScale;
			float offY = text.getOffsetY() * offsetScale;

			if (text.hasPerCharStagger()) {
				int charCount = text.getCharCount();
				for (int c = 0; c < charCount; c++) {
					float charAlpha = text.getCharAlpha(c) * alpha;
					if (charAlpha <= 0f)
						continue;
					float charScale = scale * text.getCharScaleMultiplier(c);
					float charRot = text.getCharRotation(c);
					float charOffX = text.getCharOffsetX(c) * offsetScale;
					float charOffY = text.getCharOffsetY(c) * offsetScale;
					strategy.draw(text, c, true, new IStrategy.GlyphPlacement(
							charOffX, charOffY, charScale, charRot, perceivedScale, charAlpha));
				}
			} else {
				strategy.draw(text, 0, false, new IStrategy.GlyphPlacement(
						offX, offY, scale, rot, perceivedScale, alpha));
			}
		}
		strategy.flush();
	}
}
