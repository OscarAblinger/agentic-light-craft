import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

/**
 * Draws three transport node look suggestions: two lux variants and one golden variant.
 * Each suggestion gets an entity texture (block/transport_node.png) and an item icon
 * (item/transport_node.png).
 *
 * <p>Run from the repository root:
 * <pre>
 * javac -d build/texture-gen \
 *   .agents/skills/lightcraft-texture-style/generators/TransportNodeSuggestions.java \
 *   .agents/skills/lightcraft-texture-style/scripts/TextureLib.java
 * java -cp build/texture-gen TransportNodeSuggestions \
 *   .agents/skills/lightcraft-texture-style/palette.txt \
 *   build/transport_node_suggestions
 * </pre>
 */
public final class TransportNodeSuggestions {

  private static final int SIZE = 16;

  private TransportNodeSuggestions() {
  }

  /** One look variant: colours for the core, the top-left side, the other side and the far band. */
  private static final class Variant {
    final String name;
    final String core;
    final String sideA;
    final String sideB;
    final String far;

    Variant(String name, String core, String sideA, String sideB, String far) {
      this.name = name;
      this.core = core;
      this.sideA = sideA;
      this.sideB = sideB;
      this.far = far;
    }
  }

  private static final Variant LUX_A = new Variant(
      "lux_a", "lux.specular", "lux.highlight", "lux.light", "lux.mid");
  private static final Variant LUX_B = new Variant(
      "lux_b", "lux.specular", "lux.light", "lux.light", "lux.mid");
  private static final Variant GOLD = new Variant(
      "gold", "gold.specular", "gold.highlight", "gold.highlight", "gold.mid");

  public static void main(String[] args) throws IOException {
    if (args.length != 2) {
      throw new IllegalArgumentException("Usage: TransportNodeSuggestions <palette> <output-root>");
    }
    TextureLib palette = new TextureLib(Path.of(args[0]));
    Path out = Path.of(args[1]);
    for (Variant variant : new Variant[] {LUX_A, LUX_B, GOLD}) {
      Path dir = out.resolve(variant.name);
      Path blockDir = dir.resolve("block");
      Path itemDir = dir.resolve("item");
      java.nio.file.Files.createDirectories(blockDir);
      java.nio.file.Files.createDirectories(itemDir);
      TextureLib.save(blockTexture(palette, variant), blockDir.resolve("transport_node.png"));
      TextureLib.save(itemIcon(palette, variant), itemDir.resolve("transport_node.png"));
    }
  }

  /** A single seamless 16x16 facet tile, centred on the tile, in the variant's ramp. */
  private static BufferedImage blockTexture(TextureLib palette, Variant variant) {
    BufferedImage image = TextureLib.canvas(SIZE, SIZE);
    for (int y = 0; y < SIZE; y++) {
      for (int x = 0; x < SIZE; x++) {
        double dx = x + 0.5 - SIZE / 2.0;
        double dy = y + 0.5 - SIZE / 2.0;
        int distance = (int) Math.floor(Math.abs(dx) + Math.abs(dy));
        String color;
        if (distance <= 1) {
          color = variant.core;
        } else if (distance <= 4) {
          color = dx < 0 && dy < 0 ? variant.sideA : variant.sideB;
        } else {
          color = variant.far;
        }
        palette.set(image, x, y, color);
      }
    }
    return image;
  }

  /** The elongated crystal silhouette, outlined in outline.deep, filled with the variant's ramp. */
  private static BufferedImage itemIcon(TextureLib palette, Variant variant) {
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
          color = variant.core;
        } else if (y <= 7) {
          color = x <= 7 ? variant.sideA : variant.sideB;
        } else {
          color = x <= 7 ? variant.far : variant.sideB;
        }
        palette.set(image, x, y, color);
      }
    }
    return image;
  }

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
