import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

/**
 * Draws the transport node family: the crystal surface sampled by the block entity renderer
 * and the item icon.
 *
 * <p>The crystal surface is a single seamless lux facet centred on the tile, with one small
 * lux core in the middle and deepening bands outward; the renderer maps one full tile onto each
 * face, so every face shows one bright central spot. The item icon is the same elongated crystal
 * silhouette on a transparent background.
 *
 * <p>Run from the repository root:
 * <pre>
 * javac -d build/texture-gen \
 *   .agents/skills/lightcraft-texture-style/generators/TransportNodeTextures.java \
 *   .agents/skills/lightcraft-texture-style/scripts/TextureLib.java
 * java -cp build/texture-gen TransportNodeTextures \
 *   .agents/skills/lightcraft-texture-style/palette.txt \
 *   src/main/resources/assets/lightcraft/textures
 * </pre>
 */
public final class TransportNodeTextures {

  private static final int SIZE = 16;

  private TransportNodeTextures() {
  }

  public static void main(String[] args) throws IOException {
    if (args.length != 2) {
      throw new IllegalArgumentException("Usage: TransportNodeTextures <palette> <textures-root>");
    }
    TextureLib palette = new TextureLib(Path.of(args[0]));
    Path textures = Path.of(args[1]);

    TextureLib.save(blockTexture(palette), textures.resolve("block/transport_node.png"));
    TextureLib.save(itemIcon(palette), textures.resolve("item/transport_node.png"));
  }

  /**
   * A single seamless 16x16 lux facet centred on the tile: one small lux core in the middle and
   * deepening bands outward. Pixel centres sit at half-pixel offsets, so the diamond is
   * mirror-symmetric across both axes and tiles without a seam.
   */
  private static BufferedImage blockTexture(TextureLib palette) {
    BufferedImage image = TextureLib.canvas(SIZE, SIZE);
    double centre = SIZE / 2.0;
    for (int y = 0; y < SIZE; y++) {
      for (int x = 0; x < SIZE; x++) {
        double dx = x + 0.5 - centre;
        double dy = y + 0.5 - centre;
        int distance = (int) Math.floor(Math.abs(dx) + Math.abs(dy));

        String color;
        if (distance <= 1) {
          color = "lux.specular";
        } else if (distance <= 4) {
          color = dx < 0 && dy < 0 ? "lux.highlight" : "lux.light";
        } else {
          color = "lux.mid";
        }
        palette.set(image, x, y, color);
      }
    }
    return image;
  }

  /** The elongated crystal silhouette, lit from the top-left and outlined in deep navy. */
  private static BufferedImage itemIcon(TextureLib palette) {
    BufferedImage image = TextureLib.canvas(SIZE, SIZE);
    for (int y = 1; y <= 14; y++) {
      int halfWidth = spanHalfWidth(y);
      int left = 8 - halfWidth;
      int right = 8 + halfWidth;
      for (int x = left; x <= right; x++) {
        String color;
        if (y == 1 || y == 14 || x == left || x == right) {
          color = "outline.deep";
        } else if (x == 7 && (y == 6 || y == 7)) {
          color = "lux.specular";
        } else if (y <= 7) {
          color = x <= 7 ? "lux.highlight" : "lux.light";
        } else {
          color = x <= 7 ? "lux.mid" : "lux.light";
        }
        palette.set(image, x, y, color);
      }
    }
    return image;
  }

  /**
   * Half-width of the crystal at a row: a narrow apex, a wide central body and a symmetric
   * lower point, so the icon reads as an elongated bipyramid rather than a round gem.
   */
  private static int spanHalfWidth(int y) {
    return switch (y) {
      case 1, 14 -> 0;
      case 2, 13 -> 1;
      case 3, 12 -> 2;
      case 4, 11 -> 3;
      default -> 4;
    };
  }
}
