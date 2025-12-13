package di;

import annotations.Component;
import annotations.Inject;
import annotations.MiddlewareComponent;
import config.ClassScanner;

import java.lang.reflect.Constructor;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DIContainer {

    private final Map<Class<?>, Object> singletons = new HashMap<>();

    public DIContainer(String basePackage) throws Exception {
        init(basePackage);
    }

    private void init(String basePackage) throws Exception {
        List<Class<?>> classes = ClassScanner.scan(basePackage);

        for (Class<?> clazz : classes) {
            if (clazz.isAnnotationPresent(Component.class) || clazz.isAnnotationPresent(MiddlewareComponent.class)) {
                getBean(clazz);
            }
        }
    }

    @SuppressWarnings("unchecked")
    public <T> T getBean(Class<T> type) throws Exception {
        if (singletons.containsKey(type)) {
            return (T) singletons.get(type);
        }

        T instance = createInstance(type);
        singletons.put(type, instance);
        return instance;
    }

    @SuppressWarnings("unchecked")
    private <T> T createInstance(Class<T> type) throws Exception {

        for (Constructor<?> ctor : type.getDeclaredConstructors()) {
            if (ctor.isAnnotationPresent(Inject.class)) {

                Class<?>[] paramTypes = ctor.getParameterTypes();
                Object[] deps = new Object[paramTypes.length];

                for (int i = 0; i < paramTypes.length; i++) {
                    deps[i] = getBean(paramTypes[i]);
                }

                ctor.setAccessible(true);
                return (T) ctor.newInstance(deps);
            }
        }

        Constructor<T> defaultCtor = type.getDeclaredConstructor();
        defaultCtor.setAccessible(true);
        return defaultCtor.newInstance();
    }
}
