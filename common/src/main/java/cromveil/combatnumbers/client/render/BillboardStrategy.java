package cromveil.combatnumbers.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector4f;

/**
 * Shared base for strategies related to world space rendered text.
 * 
 * Both {@link WorldStrategy} and {@link ScreenStrategy} cull against the view
 * frustum and emit glyphs with an identical face-camera / offset / rotate /
 * scale transform; they differ only in how the glyph anchor is placed and which
 * depth drives the GUI-pixel-to-world scale.
 */
public abstract sealed class BillboardStrategy implements IStrategy
		permits WorldStrategy, ScreenStrategy {

	private static final float FIXED_GUI_PIXEL_SCALE_EPSILON = 1.0e-6f;

	protected final PoseStack ps;
	protected final IGeometrySubmitter geom;
	protected final RenderCamera cam;
	protected final Vec3 camPos;
	private final Matrix4f inverseViewRotation;
	private final Quaternionf scratchRotation = new Quaternionf();
	private final Vector4f scratch = new Vector4f();
	private final float fontReferenceHeight;
	private final float guiWorldScale;

	protected BillboardStrategy(PoseStack ps, IGeometrySubmitter geom, RenderCamera cam) {
		this.ps = ps;
		this.geom = geom;
		this.cam = cam;
		this.camPos = cam.position();
		this.inverseViewRotation = new Matrix4f(cam.viewRotation()).invertAffine();
		this.fontReferenceHeight = BillboardHelper.fontReferenceHeight();
		int guiScaledHeight = Minecraft.getInstance().getWindow().getGuiScaledHeight();
		float focalLength = Math.abs(cam.projection().m11());
		this.guiWorldScale = (focalLength < FIXED_GUI_PIXEL_SCALE_EPSILON || guiScaledHeight <= 0)
				? 0f
				: 2.0f / (focalLength * guiScaledHeight);
	}

	public static BillboardStrategy create(RenderOption option, PoseStack ps,
			IGeometrySubmitter geom, RenderCamera cam) {
		return option == RenderOption.SCREEN
				? new ScreenStrategy(ps, geom, cam)
				: new WorldStrategy(ps, geom, cam);
	}

	@Override
	public Vec3 camPos() {
		return camPos;
	}

	/** GUI pixels per world unit at the given forward depth. */
	protected float guiPixelsToWorld(float depth) {
		return depth * guiWorldScale;
	}

	/** Forward depth of a world position with the scratch vector reused. */
	protected float forwardDepth(Vec3 worldPos) {
		return BillboardHelper.forwardDepth(cam, worldPos, scratch);
	}

	@Override
	public boolean cull(FloatingText text) {
		return !BillboardHelper.isOnScreen(cam, text.worldPos, scratch);
	}

	@Override
	public void draw(FloatingText text, int charIndex, boolean perChar, GlyphPlacement placement) {
		ps.pushPose();
		float guiPixelToWorld = anchor(text.worldPos);
		ps.mulPose(inverseViewRotation);
		float offsetScale = guiPixelToWorld * placement.perceivedScale();
		ps.translate(placement.offX() * offsetScale, placement.offY() * offsetScale, 0f);
		if (placement.rotation() != 0f) {
			scratchRotation.rotationZ((float) Math.toRadians(placement.rotation()));
			ps.rotateAround(scratchRotation, 0f, 0f, 0f);
		}
		float guiPixelHeight = placement.scale() * placement.perceivedScale() / fontReferenceHeight;
		float ws = guiPixelHeight * guiPixelToWorld;
		ps.scale(ws, -ws, ws);
		if (perChar) {
			text.visual.renderChar3d(charIndex, ps, geom, placement.alpha(), LightTexture.FULL_BRIGHT);
		} else {
			text.visual.render3d(ps, geom, placement.alpha(), LightTexture.FULL_BRIGHT);
		}
		ps.popPose();
	}

	@Override
	public void flush() {
		geom.flush();
	}

	/**
	 * Translate the pose to this text's anchor and return the GUI-pixel-to-world
	 * factor used for the subsequent offset and scale steps.
	 */
	protected abstract float anchor(Vec3 worldPos);
}
