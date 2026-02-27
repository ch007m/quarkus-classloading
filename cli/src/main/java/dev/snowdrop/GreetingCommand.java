package dev.snowdrop;

import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;

import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.Locale;
import java.util.ResourceBundle;

@Command(name = "hello", mixinStandardHelpOptions = true,
        description = "Greets a user using external i18n resources.")
public class GreetingCommand implements Runnable {

    @Parameters(index = "0", description = "The name to greet.")
    String name;

    @CommandLine.Option(names = {"-l", "--lang"}, description = "Language code (fr, en, etc.)", defaultValue = "en")
    String lang;

    @CommandLine.Option(names = "--jar-path", description = "Path to the external i18n JAR", required = true)
    String jarPath;

    @Override
    public void run() {
        try {
            File jarFile = new File(jarPath);
            URL[] urls = {jarFile.toURI().toURL()};

            // Create a composite classloader that delegates to both:
            // 1. The external JAR (for i18n resources)
            // 2. The Quarkus TCCL (for runtime classes)
            ClassLoader quarkusTCCL = Thread.currentThread().getContextClassLoader();
            URLClassLoader externalJarLoader = new URLClassLoader(urls, null); // No parent, we'll delegate manually
            
            // Create a composite classloader that tries external JAR first, then Quarkus TCCL
            ClassLoader mergedLoader = new ClassLoader(quarkusTCCL) {
                @Override
                protected Class<?> findClass(String name) throws ClassNotFoundException {
                    try {
                        // Try loading from external JAR first
                        return externalJarLoader.loadClass(name);
                    } catch (ClassNotFoundException e) {
                        // Fall back to Quarkus TCCL (parent)
                        return super.findClass(name);
                    }
                }
                
                @Override
                public URL getResource(String name) {
                    // Try external JAR first
                    URL resource = externalJarLoader.getResource(name);
                    if (resource != null) {
                        return resource;
                    }
                    // Fall back to Quarkus TCCL (parent)
                    return super.getResource(name);
                }
            };

            Thread.currentThread().setContextClassLoader(mergedLoader);
            /*
            System.out.println("List resources of the merged classloader");
            ClassLoaderUtils.listResources(mergedLoader);
            System.out.println("=============================");

            System.out.println("List resources of the extended classloader");
            ClassLoaderUtils.listResources(mergedLoader);
             */

            Locale locale = Locale.of("fr");
            ResourceBundle bundle = ResourceBundle.getBundle("messages", locale, mergedLoader);

            System.out.println("=============================");
            String template = bundle.getString("hello");
            System.out.printf(template + "%n", name);
            System.out.println("=============================");

            System.out.println("=============================");
            Class<?> newClass = mergedLoader.loadClass("dev.snowdrop.model.Message");
            Object instance = newClass.getDeclaredConstructor().newInstance();
            newClass.getMethod("setName", String.class).invoke(instance, name);
            String messageName = (String) newClass.getMethod("getName").invoke(instance);

            System.out.printf(String.format("%s class loaded via: %s.%n",instance.getClass().getName(),newClass.getClassLoader()));
            System.out.println("=============================");
            System.out.printf("We have a message to: %s%n", messageName);
            System.out.println("=============================");

        } catch (Exception e) {
            System.err.println("Error loading resources: " + e.getMessage());
        }
    }
}