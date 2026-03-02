package dev.snowdrop.launcher;

import dev.snowdrop.RewriteCommand;

/**
 * Contract for a "launcher" class that is loaded and executed inside an isolated
 * {@link java.net.URLClassLoader}.
 *
 * <p>Implementations of this interface are <strong>not</strong> loaded by the host
 * application's classloader. Instead, {@link RewriteCommand}
 * builds a fresh {@link java.net.URLClassLoader} from the JARs supplied on the
 * command line, loads the concrete implementation class from that loader, and
 * invokes {@link #apply(String)} via reflection.
 *
 * <p>This means all transitive dependencies of the implementation (e.g. OpenRewrite
 * classes, recipe JARs, etc.) are resolved exclusively from the isolated loader and
 * never pollute the host application's classpath.
 *
 * <h2>Implementation requirements</h2>
 * <ul>
 *   <li>Must have a public no-arg constructor.</li>
 *   <li>Must be packaged in one of the JARs passed via {@code --jar}.</li>
 *   <li>Must implement this interface <em>or</em> simply expose a public
 *       {@code apply(String)} method (duck-typing via reflection also works).</li>
 * </ul>
 *
 * <h2>Example skeleton</h2>
 * <pre>{@code
 * package dev.snowdrop.launcher;
 *
 * public class OpenRewriteLauncher implements Launcher {
 *
 *     @Override
 *     public void apply(String projectDir) {
 *         // All OpenRewrite API calls happen here, inside the isolated loader.
 *         System.out.println("Running OpenRewrite on: " + projectDir);
 *     }
 * }
 * }</pre>
 */
public interface Launcher {

    /**
     * Performs all the work inside the isolated classloader.
     *
     * @param projectDir absolute or relative path to the project directory that
     *                   should be processed (e.g. the root of a Maven project to
     *                   be transformed by OpenRewrite).
     */
    void apply(String projectDir);
}
