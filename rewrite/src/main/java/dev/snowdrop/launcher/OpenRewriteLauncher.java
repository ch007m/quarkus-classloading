package dev.snowdrop.launcher;

import dev.snowdrop.RewriteCommand;
import org.openrewrite.ExecutionContext;
import org.openrewrite.InMemoryExecutionContext;
import org.openrewrite.LargeSourceSet;
import org.openrewrite.Recipe;
import org.openrewrite.RecipeRun;
import org.openrewrite.internal.InMemoryLargeSourceSet;

import java.util.logging.Logger;

/**
 * Concrete launcher that runs an OpenRewrite {@link Recipe} against a project directory.
 *
 * <p>This class is loaded at runtime by the CLI module via an augmented
 * {@link java.net.URLClassLoader} whose parent is the running Quarkus application's
 * classloader.  That means:
 * <ul>
 *   <li>All Quarkus / application classes are visible through the parent delegation.</li>
 *   <li>OpenRewrite classes (and any extra recipe JARs) are visible through the
 *       URLs added to the augmented loader.</li>
 * </ul>
 *
 * <p>The entry-point called by {@link RewriteCommand} is
 * {@link #apply(String)}.  Inside that method the full OpenRewrite API is available,
 * including {@code Recipe.run(LargeSourceSet before, ExecutionContext ctx)}.
 *
 * <h2>Extending this class</h2>
 * Override {@link #buildRecipe()} to supply the actual {@link Recipe} you want to run,
 * and override {@link #buildSourceSet(String)} to produce the {@link LargeSourceSet}
 * from the project directory.
 */
public class OpenRewriteLauncher implements Launcher {

    private static final Logger log = Logger.getLogger(OpenRewriteLauncher.class.getName());

    public OpenRewriteLauncher() {}

    /**
     * Entry-point invoked by {@code RewriteGreetingCommand} via reflection.
     *
     * @param projectDir absolute or relative path to the project root to be processed.
     */
    @Override
    public void apply(String projectDir) {
        log.info("OpenRewriteLauncher.apply() – projectDir: " + projectDir);
        log.info("Classloader: " + getClass().getClassLoader());

        // ------------------------------------------------------------------
        // 1. Build the ExecutionContext
        //    InMemoryExecutionContext logs errors to stderr by default.
        // ------------------------------------------------------------------
        ExecutionContext ctx = new InMemoryExecutionContext(
                t -> log.severe("OpenRewrite error: " + t.getMessage())
        );

        // ------------------------------------------------------------------
        // 2. Build the Recipe to run
        // ------------------------------------------------------------------
        Recipe recipe = buildRecipe();
        log.info("Recipe: " + recipe.getDisplayName());

        // ------------------------------------------------------------------
        // 3. Build the LargeSourceSet from the project directory
        // ------------------------------------------------------------------
        LargeSourceSet sourceSet = buildSourceSet(projectDir);

        // ------------------------------------------------------------------
        // 4. Run the recipe
        //    Recipe.run(LargeSourceSet before, ExecutionContext ctx) is the
        //    primary API entry-point for OpenRewrite 8.x.
        // ------------------------------------------------------------------
        log.info("Running recipe...");
        RecipeRun result = recipe.run(sourceSet, ctx);

        log.info("Recipe finished. Results: " + result.getChangeset().getAllResults().size());
        result.getChangeset().getAllResults().forEach(r -> {
                    assert r.getBefore() != null;
                    assert r.getAfter() != null;
                    log.info("  changed: " + r.getBefore().getSourcePath()
                            + " -> " + r.getAfter().getSourcePath());
                }
        );
    }

    // ------------------------------------------------------------------
    // Extension points
    // ------------------------------------------------------------------

    /**
     * Returns the {@link Recipe} to execute.
     *
     * <p>Override this method to supply a real recipe.  The default
     * implementation returns a no-op recipe so the launcher can be tested
     * without any recipe JARs on the classpath.
     */
    protected Recipe buildRecipe() {
        return Recipe.noop();
    }

    /**
     * Builds a {@link LargeSourceSet} from the given project directory.
     *
     * <p>Override this method to parse the project sources (e.g. using
     * {@code rewrite-java}, {@code rewrite-maven}, etc.).  The default
     * implementation returns an empty source set.
     *
     * @param projectDir the project root directory
     */
    protected LargeSourceSet buildSourceSet(String projectDir) {
        // Return an empty in-memory source set as a sensible default.
        return new InMemoryLargeSourceSet(java.util.Collections.emptyList());
    }
}
