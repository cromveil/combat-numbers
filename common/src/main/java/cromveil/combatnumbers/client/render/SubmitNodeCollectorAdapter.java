package cromveil.combatnumbers.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.util.ARGB;
import org.joml.Matrix4fc;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Bridges 26.2 / 1.21.11's {@code SubmitNodeCollector} to the
 * version-agnostic {@link IGeometrySubmitter}.
 * <p>
 * Geometry is captured into flat per-render-type batches as it is emitted and
 * submitted as one custom geometry node per render type when the frame is
 * flushed. Renderers stay synchronous and unchanged, but no per-glyph submit
 * node, pose copy or callback survives the submission call.
 */
public final class SubmitNodeCollectorAdapter implements IGeometrySubmitter {

	private final SubmitNodeCollector collector;
	private final Map<RenderType, GeometryBatch> batches = new LinkedHashMap<>();

	public SubmitNodeCollectorAdapter(SubmitNodeCollector collector) {
		this.collector = collector;
	}

	@Override
	public void submitGeometry(PoseStack poseStack, RenderType renderType,
			ICustomGeometryRenderer renderer) {
		GeometryBatch batch = batches.computeIfAbsent(renderType, GeometryBatch::new);
		renderer.render(poseStack.last(), batch);
	}

	@Override
	public void flush() {
		if (batches.isEmpty()) {
			return;
		}
		PoseStack identityPose = new PoseStack();
		for (GeometryBatch batch : batches.values()) {
			if (batch.vertexCount == 0) {
				continue;
			}
			collector.submitCustomGeometry(identityPose, batch.renderType, batch);
		}
		batches.clear();
	}

	/**
	 * Immediate {@link VertexConsumer} that transforms and stores vertices in
	 * flat arrays. Only the attributes used by text render types are kept
	 * (position, colour, UV0 and lightmap).
	 */
	private static final class GeometryBatch
			implements VertexConsumer, SubmitNodeCollector.CustomGeometryRenderer {

		private final RenderType renderType;
		private float[] positions = new float[128 * 3];
		private float[] uvs = new float[128 * 2];
		private int[] colors = new int[128];
		private int[] lights = new int[128];
		private int vertexCount;

		private GeometryBatch(RenderType renderType) {
			this.renderType = renderType;
		}

		@Override
		public VertexConsumer addVertex(float x, float y, float z) {
			if (vertexCount == colors.length) {
				int capacity = colors.length * 2;
				positions = Arrays.copyOf(positions, capacity * 3);
				uvs = Arrays.copyOf(uvs, capacity * 2);
				colors = Arrays.copyOf(colors, capacity);
				lights = Arrays.copyOf(lights, capacity);
			}
			int base = vertexCount * 3;
			positions[base] = x;
			positions[base + 1] = y;
			positions[base + 2] = z;
			vertexCount++;
			return this;
		}

		@Override
		public VertexConsumer addVertex(Matrix4fc pose, float x, float y, float z) {
			float tx = pose.m00() * x + pose.m10() * y + pose.m20() * z + pose.m30();
			float ty = pose.m01() * x + pose.m11() * y + pose.m21() * z + pose.m31();
			float tz = pose.m02() * x + pose.m12() * y + pose.m22() * z + pose.m32();
			return addVertex(tx, ty, tz);
		}

		@Override
		public VertexConsumer setColor(int r, int g, int b, int a) {
			return setColor(ARGB.color(a, r, g, b));
		}

		@Override
		public VertexConsumer setColor(int color) {
			colors[vertexCount - 1] = color;
			return this;
		}

		@Override
		public VertexConsumer setUv(float u, float v) {
			int base = (vertexCount - 1) * 2;
			uvs[base] = u;
			uvs[base + 1] = v;
			return this;
		}

		@Override
		public VertexConsumer setUv1(int u, int v) {
			return this;
		}

		@Override
		public VertexConsumer setUv2(int u, int v) {
			lights[vertexCount - 1] = (u & 0xFFFF) | ((v & 0xFFFF) << 16);
			return this;
		}

		@Override
		public VertexConsumer setUv3(float u, float v) {
			return this;
		}

		@Override
		public VertexConsumer setNormal(float x, float y, float z) {
			return this;
		}

		@Override
		public VertexConsumer setLineWidth(float width) {
			return this;
		}

		@Override
		public void render(PoseStack.Pose pose, VertexConsumer consumer) {
			for (int i = 0; i < vertexCount; i++) {
				int p = i * 3;
				int t = i * 2;
				consumer.addVertex(positions[p], positions[p + 1], positions[p + 2])
						.setColor(colors[i])
						.setUv(uvs[t], uvs[t + 1])
						.setLight(lights[i]);
			}
		}
	}
}
