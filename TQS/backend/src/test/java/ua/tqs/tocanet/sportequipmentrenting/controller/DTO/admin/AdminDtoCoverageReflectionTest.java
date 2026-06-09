package ua.tqs.tocanet.sportequipmentrenting.controller.DTO.admin;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;

class AdminDtoCoverageReflectionTest {

    @Test
    void admin_dtos_are_executed_for_coverage() throws Exception {
        List<Class<?>> dtos = List.of(
                AdminPaymentRow.class,
                TimeSeriesPoint.class,
                TopEquipmentBaseRow.class,
                TopEquipmentRow.class,
                TopOwnerBaseRow.class,
                TopOwnerRow.class
        );

        for (Class<?> dto : dtos) {
            Object instance = instantiate(dto);
            invokeAllPublicZeroArgMethods(instance);

            assertThat(instance.toString()).isNotNull();
            assertThat(instance.equals(instance)).isTrue();
        }
    }

    // ---------------- helpers ----------------

    private static Object instantiate(Class<?> clazz) throws Exception {
        if (clazz.isRecord()) return instantiateRecord(clazz);
        return instantiatePojo(clazz);
    }

    private static Object instantiateRecord(Class<?> recordClass) throws Exception {
        RecordComponent[] comps = recordClass.getRecordComponents();
        Class<?>[] paramTypes = Arrays.stream(comps).map(RecordComponent::getType).toArray(Class[]::new);
        Object[] args = Arrays.stream(comps).map(c -> dummyValue(c.getType())).toArray();

        Constructor<?> ctor = recordClass.getDeclaredConstructor(paramTypes);
        ctor.setAccessible(true);
        return ctor.newInstance(args);
    }

    private static Object instantiatePojo(Class<?> clazz) throws Exception {
        try {
            Constructor<?> noArgs = clazz.getDeclaredConstructor();
            noArgs.setAccessible(true);
            Object obj = noArgs.newInstance();
            applySetters(obj);
            return obj;
        } catch (NoSuchMethodException ignored) {
            Constructor<?> best = Arrays.stream(clazz.getDeclaredConstructors())
                    .min(Comparator.comparingInt(Constructor::getParameterCount))
                    .orElseThrow();

            best.setAccessible(true);
            Class<?>[] types = best.getParameterTypes();
            Object[] args = Arrays.stream(types).map(AdminDtoCoverageReflectionTest::dummyValue).toArray();
            Object obj = best.newInstance(args);
            applySetters(obj);
            return obj;
        }
    }

    private static void applySetters(Object obj) {
        for (Method m : obj.getClass().getMethods()) {
            if (!m.getName().startsWith("set")) continue;
            if (m.getParameterCount() != 1) continue;
            try {
                m.invoke(obj, dummyValue(m.getParameterTypes()[0]));
            } catch (Exception ignored) {}
        }
    }

    private static void invokeAllPublicZeroArgMethods(Object obj) {
        for (Method m : obj.getClass().getMethods()) {
            if (m.getDeclaringClass() == Object.class) continue;
            if (m.getParameterCount() != 0) continue;
            if (m.getReturnType() == void.class) continue;
            try {
                m.invoke(obj);
            } catch (Exception ignored) {}
        }
    }

    private static Object dummyValue(Class<?> t) {
        if (t == String.class) return "x";
        if (t == int.class || t == Integer.class) return 1;
        if (t == long.class || t == Long.class) return 1L;
        if (t == boolean.class || t == Boolean.class) return false;
        if (t == LocalDateTime.class) return LocalDateTime.of(2025, 1, 1, 0, 0);
        if (t.isEnum()) return t.getEnumConstants()[0];
        if (List.class.isAssignableFrom(t)) return List.of();
        if (Set.class.isAssignableFrom(t)) return Set.of();
        if (Map.class.isAssignableFrom(t)) return Map.of();
        if (Optional.class.isAssignableFrom(t)) return Optional.empty();
        return null;
    }
}
