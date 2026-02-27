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

            // Parent is the current TCCL (Quarkus RunnerClassLoader)
            ClassLoader parentLoader = getClass().getClassLoader(); //Thread.currentThread().getContextClassLoader();
            URLClassLoader extendedLoader = new URLClassLoader(urls, parentLoader);

            Locale locale = Locale.of("fr");
            ResourceBundle bundle = ResourceBundle.getBundle("messages", locale, extendedLoader);

            System.out.println("=============================");
            String template = bundle.getString("hello");
            System.out.printf(template + "%n", name);
            System.out.println("=============================");

            // List all resources loaded by both classloaders
            System.out.println("List resources of the parent classloader");
            ClassLoaderUtils.listResources(parentLoader);
            System.out.println("=============================");

            System.out.println("List resources of the extended classloader");
            ClassLoaderUtils.listResources(extendedLoader);

            System.out.println("=============================");
            Class<?> newClass = extendedLoader.loadClass("dev.snowdrop.model.Message");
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