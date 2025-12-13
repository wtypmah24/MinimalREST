package config;

import java.io.File;
import java.net.URL;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Objects;

public class ClassScanner {

    public static List<Class<?>> scan(String basePackage) throws Exception {
        List<Class<?>> classes = new ArrayList<>();

        String path = basePackage.replace('.', '/');
        Enumeration<URL> resources =
                Thread.currentThread().getContextClassLoader().getResources(path);

        while (resources.hasMoreElements()) {
            File dir = new File(resources.nextElement().toURI());
            findClasses(dir, basePackage, classes);
        }
        return classes;
    }

    private static void findClasses(File dir, String pkg, List<Class<?>> list) throws Exception {
        for (File f : Objects.requireNonNull(dir.listFiles())) {
            if (f.isDirectory()) {
                findClasses(f, pkg + "." + f.getName(), list);
            } else if (f.getName().endsWith(".class")) {
                String className = f.getName().substring(0, f.getName().length() - 6);

                String fullClassName = pkg.isEmpty() ? className : pkg + "." + className;

                list.add(Class.forName(fullClassName));
            }
        }
    }
}

