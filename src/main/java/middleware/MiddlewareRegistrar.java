package middleware;

import annotations.MiddlewareComponent;
import config.ClassScanner;
import di.DIContainer;

import java.util.Comparator;
import java.util.List;

public class MiddlewareRegistrar {

    public static List<Middleware> loadMiddlewares(DIContainer container, String basePackage)
            throws Exception {

        List<Class<?>> classes = ClassScanner.scan(basePackage);
        return classes.stream()
                .filter(Middleware.class::isAssignableFrom)
                .filter(c -> c.isAnnotationPresent(MiddlewareComponent.class))
                .sorted(Comparator.comparingInt(
                        c -> c.getAnnotation(MiddlewareComponent.class).order()
                ))
                .map(c -> {
                    try {
                        Middleware mw = (Middleware) container.getBean(c);
                        System.out.println("[MiddlewareRegistrar] Registered middleware: "
                                + c.getSimpleName() + " with order="
                                + c.getAnnotation(MiddlewareComponent.class).order());
                        return mw;
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                })
                .toList();
    }
}


