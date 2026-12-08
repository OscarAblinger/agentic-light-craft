package dev.ablinger.lightcraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.ablinger.lightcraft.LightCraft;
import dev.ablinger.lightcraft.radiance.TransportNodeBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;

/**
 * Draws the transport node as a floating, lightly see-through crystal: an elongated hexagonal
 * prism capped by two hexagonal pyramids - the crystal shape of a Draconic Evolution energy
 * conduit, coloured with LightCraft's lux palette.
 *
 * <p>The block entity has no ticker; the crystal is drawn static but slowly rotated in place
 * so its facets catch the light differently as you circle it.
 *
 * <p>The geometry is one continuous surface: a central hexagonal prism capped by two hexagonal
 * pyramids, sharing the same top/bottom rings. Each side face maps the whole crystal texture, whose
 * single central lux core becomes the one bright spot in the middle of that face; the caps sample a
 * mid-lux texel so both read as the same deeper stone.
 */
public final class TransportNodeRenderer implements BlockEntityRenderer<TransportNodeBlockEntity, BlockEntityRenderState> {

  private static final Identifier TEXTURE =
      Identifier.fromNamespaceAndPath(LightCraft.MOD_ID, "textures/block/transport_node.png");
  private static final RenderType RENDER_TYPE = RenderTypes.entityTranslucent(TEXTURE);

  /** Half the width of the crystal's equator, in block units. */
  private static final float RADIUS = 0.1707F;
  private static final float PRISM_BOTTOM_Y = 0.35F;
  private static final float PRISM_TOP_Y = 0.65F;
  private static final float TOP_Y = 0.80F;
  private static final float BOTTOM_Y = 0.20F;

  /** Mid-lux texel used by both pyramid caps, so top and bottom read as the same deeper stone. */
  private static final float TEXEL_U = 0.46875F;
  private static final float TEXEL_V = 0.21875F;

  /** The six prism-bottom ring vertices, starting at the east point and going counter-clockwise. */
  private static final float[][] PRISM_BOTTOM_RING = new float[6][3];

  /** The six prism-top ring vertices (same X/Z as bottom ring, at PRISM_TOP_Y). */
  private static final float[][] PRISM_TOP_RING = new float[6][3];

  static {
    for (int index = 0; index < PRISM_BOTTOM_RING.length; index++) {
      double angle = Math.toRadians(60.0 * index);
      float x = 0.5F + (float) (Math.cos(angle) * RADIUS);
      float z = 0.5F + (float) (Math.sin(angle) * RADIUS);
      PRISM_BOTTOM_RING[index] = new float[] {x, PRISM_BOTTOM_Y, z};
      PRISM_TOP_RING[index] = new float[] {x, PRISM_TOP_Y, z};
    }
  }

  private static final float[] TOP = {0.5F, TOP_Y, 0.5F};
  private static final float[] BOTTOM = {0.5F, BOTTOM_Y, 0.5F};

  /** Direction the facet shading comes from: top-left, like the rest of the mod's art. */
  private static final float LIGHT_X = -0.48F;
  private static final float LIGHT_Y = 0.78F;
  private static final float LIGHT_Z = 0.4F;

  /**
   * The texture supplies the crystal's blue, so the face colour stays neutral and only scales its
   * brightness. A white base avoids double-darkening the already-deep texels.
   */
  private static final int[] CRYSTAL_COLOUR = {0xFF, 0xFF, 0xFF};

  /** Ambient floor and diffuse range for face shading; kept narrow so cap contrast stays low. */
  private static final float AMBIENT = 0.45F;
  private static final float DIFFUSE_RANGE = 0.27F;

  /** Alpha for the lightly see-through crystal. */
  private static final int ALPHA = 170;

  public TransportNodeRenderer(BlockEntityRendererProvider.Context context) {}

  @Override
  public BlockEntityRenderState createRenderState() {
    return new BlockEntityRenderState();
  }

  @Override
  public void submit(
      BlockEntityRenderState state,
      PoseStack poseStack,
      SubmitNodeCollector collector,
      CameraRenderState camera) {
    BlockPos pos = state.blockPos;
    // A slow rotation around Y, centred on the block's centre so the crystal spins in place.
    float angle = (pos.getX() * 0.31F + pos.getZ() * 0.19F) * (float) Math.PI / 180.0F;
    var mc = Minecraft.getInstance();
    if (mc.level != null) {
      angle += (float) mc.level.getGameTime() * 0.03F;
    }
    Matrix4f rotation = new Matrix4f().rotateY(angle);

    poseStack.pushPose();
    try {
      // Rotate about the crystal centre (0.5, 0.5, 0.5), not the block corner.
      poseStack.translate(0.5F, 0.5F, 0.5F);
      poseStack.mulPose(rotation);
      poseStack.translate(-0.5F, -0.5F, -0.5F);
      collector.submitCustomGeometry(poseStack, RENDER_TYPE, (pose, buffer) -> {
        // Prism side bands: bottom ring -> top ring (one continuous side face per edge).
        for (int index = 0; index < PRISM_BOTTOM_RING.length; index++) {
          float[] bottomLeft = PRISM_BOTTOM_RING[index];
          float[] bottomRight = PRISM_BOTTOM_RING[(index + 1) % PRISM_BOTTOM_RING.length];
          float[] topLeft = PRISM_TOP_RING[index];
          float[] topRight = PRISM_TOP_RING[(index + 1) % PRISM_TOP_RING.length];
          side(
              buffer, pose, state.lightCoords,
              bottomLeft, bottomRight, topRight, topLeft, CRYSTAL_COLOUR);
        }
        // Top pyramid cap: apex -> each top-ring edge.
        for (int index = 0; index < PRISM_TOP_RING.length; index++) {
          float[] baseA = PRISM_TOP_RING[index];
          float[] baseB = PRISM_TOP_RING[(index + 1) % PRISM_TOP_RING.length];
          triangle(buffer, pose, state.lightCoords, TOP, baseA, baseB, CRYSTAL_COLOUR);
        }
        // Bottom pyramid cap: each bottom-ring edge -> apex.
        for (int index = 0; index < PRISM_BOTTOM_RING.length; index++) {
          float[] baseA = PRISM_BOTTOM_RING[index];
          float[] baseB = PRISM_BOTTOM_RING[(index + 1) % PRISM_BOTTOM_RING.length];
          triangle(buffer, pose, state.lightCoords, BOTTOM, baseB, baseA, CRYSTAL_COLOUR);
        }
      });
    } finally {
      poseStack.popPose();
    }
  }

  /** Draws one shaded, textured quad side of the prism between four corners. */
  private static void side(
      VertexConsumer buffer,
      PoseStack.Pose pose,
      int lightCoords,
      float[] bottomLeft,
      float[] bottomRight,
      float[] topRight,
      float[] topLeft,
      int[] baseColour) {
    int brightness = brightness(bottomLeft, bottomRight, topRight);
    int color = shadedColour(baseColour, brightness);
    float[] normal = normal(bottomLeft, bottomRight, topRight);
    vertex(buffer, pose, lightCoords, bottomLeft, normal, color, 0.0f, 1.0f);
    vertex(buffer, pose, lightCoords, bottomRight, normal, color, 1.0f, 1.0f);
    vertex(buffer, pose, lightCoords, topRight, normal, color, 1.0f, 0.0f);
    vertex(buffer, pose, lightCoords, topLeft, normal, color, 0.0f, 0.0f);
  }

  /** Draws one shaded, textured triangle of the crystal. */
  private static void triangle(
      VertexConsumer buffer,
      PoseStack.Pose pose,
      int lightCoords,
      float[] a,
      float[] b,
      float[] c,
      int[] baseColour) {
    triangle(buffer, pose, lightCoords, a, b, c, baseColour, TEXEL_U, TEXEL_V, TEXEL_U, TEXEL_V, TEXEL_U, TEXEL_V);
  }

  /** Draws one shaded, textured triangle of the crystal with explicit UVs. */
  private static void triangle(
      VertexConsumer buffer,
      PoseStack.Pose pose,
      int lightCoords,
      float[] a,
      float[] b,
      float[] c,
      int[] baseColour,
      float ua,
      float va,
      float ub,
      float vb,
      float uc,
      float vc) {
    int brightness = brightness(a, b, c);
    int color = shadedColour(baseColour, brightness);
    float[] normal = normal(a, b, c);
    vertex(buffer, pose, lightCoords, a, normal, color, ua, va);
    vertex(buffer, pose, lightCoords, b, normal, color, ub, vb);
    vertex(buffer, pose, lightCoords, c, normal, color, uc, vc);
    // last one duplicated, since RenderTypes.entityTranslucent uses QUADs not triangles
    vertex(buffer, pose, lightCoords, c, normal, color, uc, vc);
  }

  /** Per-face brightness from the top-left light direction, in 0-255. */
  private static int brightness(float[] a, float[] b, float[] c) {
    float[] normal = normal(a, b, c);
    float diffuse = Math.max(0.0F, normal[0] * LIGHT_X + normal[1] * LIGHT_Y + normal[2] * LIGHT_Z);
    return clamp((int) ((AMBIENT + DIFFUSE_RANGE * diffuse) * 255.0F));
  }

  /** A face colour scaled by a face brightness, with the crystal's see-through alpha. */
  private static int shadedColour(int[] baseColour, int brightness) {
    int red = clamp((int) (baseColour[0] * brightness / 255.0F));
    int green = clamp((int) (baseColour[1] * brightness / 255.0F));
    int blue = clamp((int) (baseColour[2] * brightness / 255.0F));
    return ALPHA << 24 | red << 16 | green << 8 | blue;
  }

  private static void vertex(
      VertexConsumer buffer,
      PoseStack.Pose pose,
      int lightCoords,
      float[] position,
      float[] normal,
      int color,
      float u,
      float v) {
    buffer.addVertex(pose, position[0], position[1], position[2])
        .setColor(color)
        .setUv(u, v)
        .setOverlay(OverlayTexture.NO_OVERLAY)
        .setLight(lightCoords)
        .setNormal(pose, normal[0], normal[1], normal[2]);
  }

  /** The outward normal of the triangle {@code (a, b, c)}, following its winding. */
  private static float[] normal(float[] a, float[] b, float[] c) {
    float ux = b[0] - a[0];
    float uy = b[1] - a[1];
    float uz = b[2] - a[2];
    float vx = c[0] - a[0];
    float vy = c[1] - a[1];
    float vz = c[2] - a[2];
    float nx = uy * vz - uz * vy;
    float ny = uz * vx - ux * vz;
    float nz = ux * vy - uy * vx;
    float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
    if (length > 0.0F) {
      nx /= length;
      ny /= length;
      nz /= length;
    }
    return new float[] {nx, ny, nz};
  }

  private static int clamp(int value) {
    return Math.max(0, Math.min(255, value));
  }
}
