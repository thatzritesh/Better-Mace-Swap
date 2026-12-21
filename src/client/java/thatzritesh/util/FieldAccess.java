package thatzritesh.util;

import java.lang.reflect.Field;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Name-tolerant field access. Used instead of @Accessor mixins for fields whose names have shifted between
 * Minecraft versions: a missing field degrades that one tweak instead of crashing the game at startup.
 */
public final class FieldAccess {
    private static final Field MISSING;
    static {
        try {
            MISSING = FieldAccess.class.getDeclaredField("MISSING");
        } catch (NoSuchFieldException e) {
            throw new ExceptionInInitializerError(e);
        }
    }
    private static final ConcurrentHashMap<String, Field> CACHE = new ConcurrentHashMap<>();

    private FieldAccess() {}

    private static Field find(Class<?> type, String... names) {
        String key = type.getName() + "#" + String.join("|", names);
        Field f = CACHE.computeIfAbsent(key, k -> {
            for (Class<?> c = type; c != null; c = c.getSuperclass()) {
                for (String n : names) {
                    try {
                        Field cand = c.getDeclaredField(n);
                        cand.setAccessible(true);
                        return cand;
                    } catch (ReflectiveOperationException | RuntimeException ignored) {
                    }
                }
            }
            return MISSING;
        });
        return f == MISSING ? null : f;
    }

    public static int getInt(Object target, int fallback, String... names) {
        Field f = find(target.getClass(), names);
        if (f == null) return fallback;
        try {
            return ((Number) f.get(target)).intValue();
        } catch (ReflectiveOperationException | RuntimeException e) {
            return fallback;
        }
    }

    public static void set(Object target, Object value, String... names) {
        Field f = find(target.getClass(), names);
        if (f == null) return;
        try {
            f.set(target, value);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
        }
    }
}
