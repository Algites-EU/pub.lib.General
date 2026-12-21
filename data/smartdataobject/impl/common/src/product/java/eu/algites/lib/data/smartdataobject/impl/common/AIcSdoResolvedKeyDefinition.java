package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.common.list.AIiKeyDefinition;
import eu.algites.lib.data.smartdataobject.AIcdSdoChangePath;
import eu.algites.lib.data.smartdataobject.AIiSdoChangeEvent;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Schema key with parsed paths and cached getter lookup. The same paths are
 * used for ordinary extraction and prospective before-change validation.
 * Instances are immutable and can be reused by many indexed SDO lists.
 */
public final class AIcSdoResolvedKeyDefinition implements AIiKeyDefinition<Object, Object> {
    private static final class Step {
        final String name;
        final ConcurrentHashMap<Class<?>, Method> accessors = new ConcurrentHashMap<>();
        Step(String aName) {
            if (aName.isBlank()) throw new IllegalArgumentException("Empty indexed getter component");
            name = aName;
        }
        Object read(Object aValue) {
            if (aValue == null) return null;
            Object planned = AIcSdoChangePlanContext.prospective(aValue, name);
            if (AIcSdoChangePlanContext.hasPlannedValue(planned)) return planned;
            try {
                Object owner = AIsSdoSyntheticMapAccess.backing(aValue);
                Method accessor = accessors.computeIfAbsent(owner.getClass(), type -> {
                    try { return type.getMethod("get" + name); }
                    catch (NoSuchMethodException error) {
                        if (name.equals("Key")) {
                            Method synthetic = AIsSdoSyntheticMapAccess.find(type, AIaSdoSyntheticMapAccessor.Role.KEY);
                            if (synthetic != null) return synthetic;
                        }
                        throw new IllegalArgumentException("Unresolvable SDO index field: " + name, error);
                    }
                });
                return accessor.invoke(owner);
            } catch (ReflectiveOperationException error) {
                throw new IllegalArgumentException("Cannot evaluate SDO index getter: " + name, error);
            }
        }
    }

    private final String id;
    private final boolean required;
    private final List<List<Step>> paths;

    /** Prepares all dot-separated getter paths exactly once. */
    public AIcSdoResolvedKeyDefinition(String aId, String[] aPaths, boolean aRequired) {
        id = Objects.requireNonNull(aId, "id");
        if (id.isBlank() || aPaths.length == 0)
            throw new IllegalArgumentException("Index ID and paths must be present");
        required = aRequired;
        List<List<Step>> prepared = new ArrayList<>();
        for (String path : aPaths) {
            prepared.add(Arrays.stream(path.split("\\.", -1)).map(Step::new).toList());
        }
        paths = List.copyOf(prepared);
    }

    @Override public String getId() { return id; }
    @Override public boolean isUnique() { return true; }
    @Override public boolean isRequired() { return required; }
    @Override public Object extractKey(Object aValue) { return evaluate(aValue, null); }

    /** Computes the prospective scalar or composite key without modifying its source. */
    public Object prospectiveKey(Object aValue, AIiSdoChangeEvent aChange) {
        return evaluate(aValue, Objects.requireNonNull(aChange, "change"));
    }

    private Object evaluate(Object aValue, AIiSdoChangeEvent aChange) {
        List<Object> parts = new ArrayList<>(paths.size());
        for (List<Step> path : paths) {
            Object current = aValue;
            AIcdSdoChangePath eventPath = aChange == null ? null : aChange.getPath();
            boolean matches = eventPath != null;
            for (Step step : path) {
                if (matches && eventPath != null && !step.name.equals(eventPath.getSegment()))
                    matches = false;
                if (matches && eventPath != null && eventPath.getTail() == null) {
                    current = aChange.willBePresent() ? aChange.getNewValue() : null;
                } else {
                    current = step.read(current);
                }
                if (matches && eventPath != null) eventPath = eventPath.getTail();
                if (current == null) break;
            }
            if (current == null) return null;
            parts.add(current);
        }
        return parts.size() == 1 ? parts.get(0) : List.copyOf(parts);
    }
}
