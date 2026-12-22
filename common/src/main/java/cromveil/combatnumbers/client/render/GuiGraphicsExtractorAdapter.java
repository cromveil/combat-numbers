package cromveil.combatnumbers.client.render;

import cromveil.combatnumbers.StableIdMapper;
import cromveil.combatnumbers.client.mixin.GuiGraphicsExtractorAccessor;
import cromveil.combatnumbers.core.StableId;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3x2fc;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

public final class GuiGraphicsExtractorAdapter implements IHudRenderContext {

	private final GuiGraphicsExtractor graphics;
	private final Map<StableId, SpriteBatch> spriteBatches = new LinkedHashMap<>();

	public GuiGraphicsExtractorAdapter(GuiGraphicsExtractor graphics) {
		this.graphics = graphics;
	}

	@Override
	public void pushMatrix() {
		graphics.pose().pushMatrix();
	}

	@Override
	public void popMatrix() {
		graphics.pose().popMatrix();
	}

	@Override
	public void translate(float x, float y) {
		graphics.pose().translate(x, y);
	}

	@Override
	public void scale(float x, float y) {
		graphics.pose().scale(x, y);
	}

	@Override
	public void rotate(float radians) {
		graphics.pose().rotate(radians);
	}

	@Override
	public void drawString(Font font, FormattedCharSequence sequence, int x, int y, int color,
			boolean shadow) {
		graphics.text(font, sequence, x, y, color, shadow);
	}

	@Override
	public void blitSprite(StableId texture, int x, int y, float u, float v, int width,
			int height, int textureWidth, int textureHeight, int color) {
		if (width <= 0 || height <= 0) {
			return;
		}
		spriteBatches.computeIfAbsent(texture, this::createSpriteBatch)
				.addQuad(x, y, width, height, u, v, textureWidth, textureHeight,
						color, graphics.pose());
	}

	/** Submits all collected sprite glyphs as one GUI element per texture. */
	@Override
	public void flush() {
		if (spriteBatches.isEmpty()) {
			return;
		}
		GuiRenderState renderState = ((GuiGraphicsExtractorAccessor) graphics)
				.combatnumbers$getGuiRenderState();
		for (SpriteBatch batch : spriteBatches.values()) {
			if (batch.vertexCount == 0) {
				continue;
			}
			int minX = (int) Math.floor(batch.minX);
			int minY = (int) Math.floor(batch.minY);
			int maxX = (int) Math.ceil(batch.maxX);
			int maxY = (int) Math.ceil(batch.maxY);
			batch.bounds = new ScreenRectangle(minX, minY,
					Math.max(1, maxX - minX), Math.max(1, maxY - minY));
			renderState.addGuiElement(batch);
		}
		spriteBatches.clear();
	}

	private SpriteBatch createSpriteBatch(StableId texture) {
		AbstractTexture handle = Minecraft.getInstance().getTextureManager()
				.getTexture(StableIdMapper.to(texture));
		return new SpriteBatch(TextureSetup.singleTexture(handle.getTextureView(), handle.getSampler()));
	}

	@Override
	public int guiWidth() {
		return graphics.guiWidth();
	}

	@Override
	public int guiHeight() {
		return graphics.guiHeight();
	}

	private static final class SpriteBatch implements GuiElementRenderState {

		private final TextureSetup texture;
		private float[] vertices = new float[128 * 4];
		private int[] colors = new int[128];
		private int vertexCount;
		private float minX = Float.POSITIVE_INFINITY;
		private float minY = Float.POSITIVE_INFINITY;
		private float maxX = Float.NEGATIVE_INFINITY;
		private float maxY = Float.NEGATIVE_INFINITY;
		private ScreenRectangle bounds;

		private SpriteBatch(TextureSetup texture) {
			this.texture = texture;
		}

		private void addQuad(int x, int y, int width, int height, float u, float v,
				int textureWidth, int textureHeight, int color, Matrix3x2fc pose) {
			if (vertexCount + 4 > colors.length) {
				int capacity = colors.length * 2;
				vertices = Arrays.copyOf(vertices, capacity * 4);
				colors = Arrays.copyOf(colors, capacity);
			}
			float x1 = x + width;
			float y1 = y + height;
			float u0 = u / textureWidth;
			float v0 = v / textureHeight;
			float u1 = (u + width) / textureWidth;
			float v1 = (v + height) / textureHeight;
			float m00 = pose.m00();
			float m01 = pose.m01();
			float m10 = pose.m10();
			float m11 = pose.m11();
			float m20 = pose.m20();
			float m21 = pose.m21();
			int base = vertexCount;
			putVertex(base, x, y, u0, v0, color, m00, m01, m10, m11, m20, m21);
			putVertex(base + 1, x, y1, u0, v1, color, m00, m01, m10, m11, m20, m21);
			putVertex(base + 2, x1, y1, u1, v1, color, m00, m01, m10, m11, m20, m21);
			putVertex(base + 3, x1, y, u1, v0, color, m00, m01, m10, m11, m20, m21);
			vertexCount += 4;
		}

		private void putVertex(int index, float x, float y, float u, float v, int color,
				float m00, float m01, float m10, float m11, float m20, float m21) {
			float tx = m00 * x + m10 * y + m20;
			float ty = m01 * x + m11 * y + m21;
			int base = index * 4;
			vertices[base] = tx;
			vertices[base + 1] = ty;
			vertices[base + 2] = u;
			vertices[base + 3] = v;
			colors[index] = color;
			minX = Math.min(minX, tx);
			minY = Math.min(minY, ty);
			maxX = Math.max(maxX, tx);
			maxY = Math.max(maxY, ty);
		}

		@Override
		public void buildVertices(VertexConsumer consumer) {
			for (int i = 0; i < vertexCount; i++) {
				int base = i * 4;
				consumer.addVertex(vertices[base], vertices[base + 1], 0f)
						.setUv(vertices[base + 2], vertices[base + 3])
						.setColor(colors[i]);
			}
		}

		@Override
		public RenderPipeline pipeline() {
			return RenderPipelines.GUI_TEXTURED;
		}

		@Override
		public TextureSetup textureSetup() {
			return texture;
		}

		@Override
		public ScreenRectangle scissorArea() {
			return null;
		}

		@Override
		public ScreenRectangle bounds() {
			return bounds;
		}
	}
}
