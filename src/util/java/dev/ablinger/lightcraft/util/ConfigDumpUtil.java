package dev.ablinger.lightcraft.util;

import dev.ablinger.lightcraft.Config;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Developer utility that prints the mod's configuration settings as a table.
 *
 * <p>It inspects {@link Config} reflectively, so it reports every registered setting without
 * loading the mod or the game. Defaults shown are the values the mod ships with; the live
 * config may differ.
 *
 * <p>Usage (via the {@code runUtil} Gradle task):
 * <pre>
 *   ./gradlew runUtil --args="ConfigDumpUtil"                                   # markdown to stdout (default)
 *   ./gradlew runUtil --args="ConfigDumpUtil --format html"                     # html to stdout
 *   ./gradlew runUtil --args="ConfigDumpUtil --output"                          # markdown to build/config-report.md
 *   ./gradlew runUtil --args="ConfigDumpUtil --output build/config-report.md"   # markdown to a given file
 *   ./gradlew runUtil --args="ConfigDumpUtil --format html --output build/c.html"
 * </pre>
 */
public class ConfigDumpUtil {

  private static final String DEFAULT_FORMAT = "markdown";

  public static void main(String[] args) {
    String format = DEFAULT_FORMAT;
    Path output = null;
    boolean useDefaultOutput = false;

    for (int i = 0; i < args.length; i++) {
      String arg = args[i];
      switch (arg) {
        case "--format" -> format = requireValue(args, ++i);
        case "--output" -> {
          if (i + 1 < args.length && !args[i + 1].startsWith("--")) {
            output = Paths.get(args[++i]);
          } else {
            useDefaultOutput = true;
          }
        }
        case "--help" -> {
          printUsage();
          return;
        }
        default -> throw new IllegalArgumentException("Unknown argument: " + arg);
      }
    }

    if (!format.equals("markdown") && !format.equals("html")) {
      throw new IllegalArgumentException(
          "Unsupported format '" + format + "'. Use 'markdown' or 'html'.");
    }

    if (useDefaultOutput) {
      output = defaultOutputFile(format);
    }

    String table = buildTable(format);
    if (output == null) {
      System.out.print(table);
    } else {
      try {
        if (output.getParent() != null) {
          Files.createDirectories(output.getParent());
        }
        Files.writeString(output, table);
        System.out.println("Results found in " + output.toAbsolutePath());
      } catch (IOException e) {
        throw new UncheckedIOException("Failed to write config report to " + output, e);
      }
    }
  }

  private static String requireValue(String[] args, int i) {
    if (i >= args.length) {
      throw new IllegalArgumentException("Missing value for option " + args[i - 1]);
    }
    return args[i];
  }

  private static Path defaultOutputFile(String format) {
    String extension = format.equals("html") ? "html" : "md";
    return Paths.get("build", "config-report." + extension);
  }

  private static void printUsage() {
    System.out.println("""
        Usage: ConfigDump [--format markdown|html] [--output [<file>]]
        Defaults: format=markdown, output=stdout
        Omitting <file> writes to build/config-report.<format>
        """);
  }

  private static String buildTable(String format) {
    List<Row> rows = new ArrayList<>();
    for (var field : Config.class.getDeclaredFields()) {
      if (!java.lang.reflect.Modifier.isPublic(field.getModifiers())
          || !java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
        continue;
      }
      if (!ModConfigSpec.ConfigValue.class.isAssignableFrom(field.getType())) {
        continue;
      }
      try {
        @SuppressWarnings("unchecked")
        var value = (ModConfigSpec.ConfigValue<?>) field.get(null);
        var spec = value.getSpec();
        var range = spec.getRange();
        var defaultValue = spec.getDefault();
        rows.add(new Row(
            String.join(".", value.getPath()),
            typeName(defaultValue == null ? null : defaultValue.getClass()),
            String.valueOf(defaultValue),
            range == null ? "any" : range.toString(),
            spec.getComment() == null ? "-" : spec.getComment()));
      } catch (IllegalAccessException e) {
        throw new IllegalStateException("Cannot read config field " + field.getName(), e);
      }
    }
    rows.sort(Comparator.comparing(Row::key));

    return switch (format) {
      case "html" -> htmlTable(rows);
      default -> markdownTable(rows);
    };
  }

  private static String typeName(Class<?> clazz) {
    if (clazz == null) {
      return "any";
    }
    return switch (clazz.getSimpleName()) {
      case "Boolean" -> "boolean";
      case "Integer" -> "int";
      case "Long" -> "long";
      case "Double" -> "double";
      case "Float" -> "float";
      case "String" -> "string";
      default -> clazz.getSimpleName();
    };
  }

  private static String markdownTable(List<Row> rows) {
    String[] headers = {"Key", "Type", "Default", "Range", "Description"};
    int[] widths = new int[headers.length];
    for (int i = 0; i < headers.length; i++) {
      widths[i] = headers[i].length();
    }
    // Sanitize cells first so multiline values (e.g. comments with newlines) render as <br>
    // inside the cell instead of breaking the line-based markdown table structure.
    String[][] sanitized = new String[rows.size()][headers.length];
    for (int r = 0; r < rows.size(); r++) {
      var row = rows.get(r);
      String[] cells = {row.key(), row.type(), row.defaultValue(), row.range(), row.description()};
      for (int i = 0; i < cells.length; i++) {
        sanitized[r][i] = markdownCell(cells[i]);
        widths[i] = Math.max(widths[i], sanitized[r][i].length());
      }
    }

    StringBuilder out = new StringBuilder();
    out.append("# LightCraft Configuration Reference\n\n");
    out.append("Defaults shown are the values the mod ships with; the live config may differ.\n\n");
    out.append(formatRow(headers, widths)).append("\n");
    out.append(formatSeparator(widths)).append("\n");
    for (int r = 0; r < rows.size(); r++) {
      out.append(formatRow(sanitized[r], widths)).append("\n");
    }
    return out.toString();
  }

  /**
   * Escapes a value for safe inclusion in a markdown table cell. Newlines are replaced with {@code
   * <br>} so they render as a line break within the cell instead of breaking the line-based table
   * structure.
   */
  private static String markdownCell(String s) {
    if (s == null) {
      return "";
    }
    return s.replace("\r\n", "<br>").replace("\n", "<br>").replace("\r", "<br>");
  }

  private static String formatRow(String[] cells, int[] widths) {
    StringBuilder out = new StringBuilder("| ");
    for (int i = 0; i < cells.length; i++) {
      out.append(padRight(cells[i], widths[i])).append(" | ");
    }
    return out.toString();
  }

  private static String formatSeparator(int[] widths) {
    StringBuilder out = new StringBuilder("|");
    for (int w : widths) {
      out.append(" ").append("-".repeat(w)).append(" |");
    }
    return out.toString();
  }

  private static String padRight(String s, int w) {
    return s + " ".repeat(Math.max(0, w - s.length()));
  }

  private static String htmlTable(List<Row> rows) {
    StringBuilder out = new StringBuilder();
    out.append("<!DOCTYPE html>\n<html>\n<head><meta charset=\"utf-8\">");
    out.append("<title>LightCraft Configuration</title></head>\n<body>\n");
    out.append("<h1>LightCraft Configuration Reference</h1>\n");
    out.append("<p>Defaults shown are the values the mod ships with; the live config may differ.</p>\n");
    out.append("<table border=\"1\" cellspacing=\"0\" cellpadding=\"4\">\n");
    out.append("<thead><tr><th>Key</th><th>Type</th><th>Default</th><th>Range</th>");
    out.append("<th>Description</th></tr></thead>\n");
    out.append("<tbody>\n");
    for (var row : rows) {
      out.append("<tr><td>").append(escapeHtml(row.key())).append("</td>");
      out.append("<td>").append(escapeHtml(row.type())).append("</td>");
      out.append("<td>").append(escapeHtml(row.defaultValue())).append("</td>");
      out.append("<td>").append(escapeHtml(row.range())).append("</td>");
      out.append("<td>").append(escapeHtml(row.description())).append("</td></tr>\n");
    }
    out.append("</tbody>\n</table>\n</body>\n</html>\n");
    return out.toString();
  }

  private static String escapeHtml(String s) {
    return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        .replace("\"", "&quot;").replace("'", "&#39;");
  }

  private record Row(String key, String type, String defaultValue, String range,
      String description) {}
}
