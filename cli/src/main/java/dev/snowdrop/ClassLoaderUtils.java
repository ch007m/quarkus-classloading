package dev.snowdrop;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

public class ClassLoaderUtils {

    /**
     * Lists all resources from the given classloader as a tree.
     *
     * @param loader The classloader to inspect
     */
    public static void listResources(ClassLoader loader) {
        System.out.println("ClassLoader: " + loader.getClass().getName());

        if (!(loader instanceof URLClassLoader urlLoader)) {
            Package[] sortedPackages = loader.getDefinedPackages();
            Arrays.sort(sortedPackages, Comparator.comparing(Package::getName));
            for (Package p : sortedPackages) {
                System.out.println("    ├── " + p.getName());
            }
        } else {
            for (URL url : urlLoader.getURLs()) {
                System.out.println("└── " + url.getPath());
                try (JarFile jar = new JarFile(url.getPath())) {
                    Enumeration<JarEntry> entries = jar.entries();
                    while (entries.hasMoreElements()) {
                        JarEntry entry = entries.nextElement();
                        if (!entry.isDirectory()) {
                            System.out.println("    ├── " + entry.getName());
                        }
                    }
                } catch (IOException e) {
                    System.err.println("    Error reading JAR: " + e.getMessage());
                }
            }
        }
    }
}
