package eu.algites.lib.data.smartdataobject.impl.common;

import java.lang.reflect.Method;

/** Resolves generated map-entry roles without depending on getter spelling. */
final class AIsSdoSyntheticMapAccess {
    private AIsSdoSyntheticMapAccess() { }
    static Method find(Class<?> type, AIaSdoSyntheticMapAccessor.Role role) {
        Method result = null;
        for (Method method : type.getMethods()) {
            var marker = method.getAnnotation(AIaSdoSyntheticMapAccessor.class);
            if (marker == null || marker.value() != role || method.isBridge()) continue;
            if (result != null) throw new IllegalArgumentException("Ambiguous synthetic map accessor: " + type);
            result = method;
        }
        return result;
    }
    static Object backing(Object value) {
        return value instanceof AIcSmartDataObjectProxy<?> proxy ? proxy.sdoBackingObject() : value;
    }
    static Object read(Method method, Object value) {
        try { return method.invoke(backing(value)); }
        catch (ReflectiveOperationException error) { throw new IllegalArgumentException("Cannot read synthetic map accessor", error); }
    }
}
