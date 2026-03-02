package dev.snowdrop;

import io.quarkus.picocli.runtime.annotations.TopCommand;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.io.File;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.List;

/**
 * A greeting command that runs an OpenRewrite recipe via an Merged classloader.
 *
 * <p>Instead of creating a fully-isolated classloader, this command:
 * <ol>
 *   <li>Captures the running Quarkus application's classloader
 *       ({@link Thread#getContextClassLoader()}) as the parent.</li>
 *   <li>Builds a new {@link URLClassLoader} that <em>extends</em> the application
 *       classloader with the user-supplied JARs (e.g. OpenRewrite recipe JARs).</li>
 *   <li>Loads a "Launcher" class from that Merged classloader via reflection.</li>
 *   <li>Calls {@code apply()} on it so that the launcher can invoke
 *       {@code org.openrewrite.Recipe.run(LargeSourceSet, ExecutionContext)}
 *       with full visibility of both the application classes and the extra JARs.</li>
 * </ol>
 *
 * <p>Usage example:
 * <pre>
 *   hello-rewrite \
 *     --jar path/to/rewrite-recipe.jar \
 *     --jar path/to/model.jar \
 *     --launcher-class dev.snowdrop.launcher.OpenRewriteLauncher \
 *     --project-dir /path/to/project
 * </pre>
 */
@TopCommand
@Command(
        name = "hello-rewrite",
        mixinStandardHelpOptions = true,
        description = "Runs a Launcher class inside an isolated classloader (e.g. for OpenRewrite).")
public class RewriteCommand implements Runnable {

    @Option(
            names = {"--jar"},
            description = "Path to a JAR to include in the isolated classloader. Repeat for multiple JARs.",
            required = true)
    List<String> jarPaths;

    @Option(
            names = {"--launcher-class"},
            description = "Fully-qualified name of the Launcher class to load and invoke.",
            defaultValue = "dev.snowdrop.launcher.OpenRewriteLauncher")
    String launcherClassName;

    @Option(
            names = {"--project-dir"},
            description = "Project directory passed to the Launcher's apply() method.",
            defaultValue = ".")
    String projectDir;

    @Override
    public void run() {
        System.out.println("=== RewriteGreetingCommand ===");
        System.out.printf("Building isolated classloader with %d JAR(s)...%n", jarPaths.size());

        try {
            // ----------------------------------------------------------------
            // 1. Collect URLs for every JAR the caller supplied
            // ----------------------------------------------------------------
            List<URL> urls = new ArrayList<>();
            for (String path : jarPaths) {
                File jar = new File(path);
                if (!jar.exists()) {
                    System.err.printf("JAR not found, skipping: %s%n", path);
                    continue;
                }
                urls.add(jar.toURI().toURL());
                System.out.printf("  + %s%n", jar.getAbsolutePath());
            }

            if (urls.isEmpty()) {
                System.err.println("No valid JARs found. Aborting.");
                return;
            }

            // ----------------------------------------------------------------
            // 2. Merge the App classloader with JARs loaded
            // ----------------------------------------------------------------
            ClassLoader appClassLoader = getClass().getClassLoader();
            URLClassLoader mergedLoader = new URLClassLoader(
                    urls.toArray(new URL[0]),
                    appClassLoader   // add the running app's classloader
            );

            System.out.printf("%nMerged classloader created: %s (parent: %s)%n",
                    mergedLoader, appClassLoader);

            // ----------------------------------------------------------------
            // 3. Load the Launcher class from the merged classloader
            // ----------------------------------------------------------------
            System.out.printf("Loading launcher class: %s%n", launcherClassName);
            Class<?> launcherClass = mergedLoader.loadClass(launcherClassName);
            System.out.printf("Launcher loaded via: %s%n", launcherClass.getClassLoader());

            // ----------------------------------------------------------------
            // 4. Instantiate the Launcher
            // ----------------------------------------------------------------
            Object launcherInstance = launcherClass.getDeclaredConstructor().newInstance();

            // ----------------------------------------------------------------
            // 5. Call apply(String projectDir) on the launcher instance.
            // ----------------------------------------------------------------
            System.out.printf("%nInvoking apply(\"%s\") on %s...%n", projectDir, launcherClassName);
            Method applyMethod = launcherClass.getMethod("apply", String.class);
            applyMethod.invoke(launcherInstance, projectDir);

            System.out.println("Launcher finished successfully.");

            // ----------------------------------------------------------------
            // 6. Close the classloader when done
            // ----------------------------------------------------------------
            mergedLoader.close();
            System.out.println("Merged classloader closed.");

        } catch (ClassNotFoundException e) {
            System.err.printf("Launcher class not found in the provided JARs: %s%n", e.getMessage());
            System.err.println("Make sure the JAR containing the launcher class is listed via --jar.");
        } catch (NoSuchMethodException e) {
            System.err.printf("Launcher class does not expose apply(String): %s%n", e.getMessage());
        } catch (Exception e) {
            System.err.printf("Error during isolated execution: %s%n", e.getMessage());
            e.printStackTrace(System.err);
        }
    }
}
