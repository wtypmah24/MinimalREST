package router;

import annotations.Route;
import config.ClassScanner;
import di.DIContainer;
import handler.Handler;

import java.util.List;

public class RouteRegistrar {

    @SuppressWarnings("unchecked")
    public static void registerRoutes(Router router, DIContainer container, String basePackage) throws Exception {
        List<Class<?>> classes = ClassScanner.scan(basePackage);

        for (Class<?> clazz : classes) {

            if (!clazz.isAnnotationPresent(Route.class)) continue;
            if (!Handler.class.isAssignableFrom(clazz)) continue;

            Route meta = clazz.getAnnotation(Route.class);

            Handler handler = container.getBean((Class<Handler>) clazz);

            router.addRoute(meta.method(), meta.path(), handler);

            System.out.println("Registered route: "
                    + meta.method() + " " + meta.path()
                    + " -> " + clazz.getSimpleName());
        }
    }
}


