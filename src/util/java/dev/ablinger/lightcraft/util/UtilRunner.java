package dev.ablinger.lightcraft.util;

import java.util.Arrays;

/**
 * Fixed entry point for the {@code runUtil} Gradle task.
 *
 * <p>It resolves the utility class named as the first argument (a simple name in
 * {@code dev.ablinger.lightcraft.util} or a fully qualified class name) and reflectively invokes
 * its {@code public static void main(String[])} with the remaining arguments.
 *
 * <p>Usage (via the {@code runUtil} Gradle task):
 * <pre>
 *   ./gradlew runUtil --args="ConfigDumpUtil"                                     # markdown to stdout (default)
 *   ./gradlew runUtil --args="ConfigDumpUtil --format html"                       # html to stdout
 *   ./gradlew runUtil --args="ConfigDumpUtil --output build/config-report.md"     # markdown to a file
 *   ./gradlew runUtil --args="ConfigDumpUtil --format html --output build/c.html"
 * </pre>
 *
 * <p>A fixed main class is used so the task works with Gradle's configuration cache; the utility
 * name and its arguments are ordinary program arguments passed through {@code --args}.
 */
public class UtilRunner {

  private static final String UTILITY_PACKAGE = "dev.ablinger.lightcraft.util";

  public static void main(String[] args) {
    if (args.length == 0) {
      System.err.println("Missing utility name.");
      System.err.println("Usage: runUtil --args=\"<UtilityName> [arguments...]\"");
      System.exit(1);
      return;
    }

    String rawName = args[0].replaceFirst("\\.java$", "");
    String className = rawName.contains(".") ? rawName : UTILITY_PACKAGE + "." + rawName;
    String[] utilArgs = Arrays.copyOfRange(args, 1, args.length);

    try {
      Class<?> clazz = Class.forName(className);
      var main = clazz.getMethod("main", String[].class);
      try {
        main.invoke(null, (Object) utilArgs);
      } catch (java.lang.reflect.InvocationTargetException e) {
        Throwable cause = e.getCause();
        if (cause != null) {
          throw new IllegalStateException("Utility " + className + " failed", cause);
        }
        throw new IllegalStateException("Utility " + className + " failed", e);
      }
    } catch (ClassNotFoundException e) {
      System.err.println("Utility not found: " + className);
      System.exit(1);
    } catch (NoSuchMethodException e) {
      System.err.println("Utility " + className + " has no public static void main(String[]): " + e.getMessage());
      System.exit(1);
    } catch (IllegalAccessException e) {
      throw new IllegalStateException("Cannot invoke main of " + className, e);
    }
  }
}
