package eu.algites.lib.data.smartdataobject.impl.common;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Session-scoped routing of --PREFIX:semantic.path=value arguments to mutable SDOs. */
public final class AIcSdoCommandLineBinder {
    private final Map<String, Class<? extends AIcSmartDataObject>> types;
    private final Map<String, AIcSmartDataObject<?, ?>> objects = new LinkedHashMap<>();
    private final AIiSdoPropertyPathValueAssigner assigner;
    private final AIiSmartDataObjectBindingRegistry registry;

    public AIcSdoCommandLineBinder(Map<String, Class<? extends AIcSmartDataObject>> aTypes,
            AIiSmartDataObjectBindingRegistry aRegistry) {
        types = Map.copyOf(aTypes);
        registry = Objects.requireNonNull(aRegistry).snapshot();
        assigner = new AIcSdoPropertyPathValueAssigner(registry);
        types.forEach((prefix, type) -> {
            if (!prefix.matches("[A-Za-z0-9_-]+") || registry.getBinding(type) == null)
                throw new IllegalArgumentException("Invalid or unregistered CLI prefix: " + prefix);
        });
    }

    /** Supply a previously loaded instance before its first argument. */
    public void bind(String aPrefix, AIcSmartDataObject<?, ?> aObject) {
        if (!requireType(aPrefix).isInstance(aObject) || registry.getBinding(aObject.getClass()) == null)
            throw new IllegalArgumentException("Incompatible SDO for prefix: " + aPrefix);
        if (objects.putIfAbsent(aPrefix, aObject) != null)
            throw new IllegalArgumentException("Prefix already bound: " + aPrefix);
    }

    private Class<? extends AIcSmartDataObject> requireType(String prefix) {
        var type = types.get(prefix);
        if (type == null) throw new IllegalArgumentException("Unknown SDO CLI prefix: " + prefix);
        return type;
    }

    /** Process one argument; split only its first equals sign (the value may contain others). */
    public void accept(String aArgument) {
        int colon = aArgument.indexOf(':', 2);
        int equals = aArgument.indexOf('=');
        if (!aArgument.startsWith("--") || colon <= 2 || equals <= colon + 1)
            throw new IllegalArgumentException("Expected --PREFIX:path=value");
        String prefix = aArgument.substring(2, colon);
        var type = requireType(prefix);
        String path = aArgument.substring(colon + 1, equals);
        var object = objects.get(prefix);
        if (object == null) object = AIsSmartDataObjectFactory.create(type);
        assigner.assign(path, new AIcSdoPropertyPathAssignment(object, aArgument.substring(equals + 1)));
        objects.putIfAbsent(prefix, object);
    }

    /** Process arguments in order. Other program options must be handled by the caller. */
    public void acceptAll(Iterable<String> aArguments) { aArguments.forEach(this::accept); }

    /** Null for a known prefix that has not been used or bound yet. */
    public AIcSmartDataObject<?, ?> get(String aPrefix) {
        requireType(aPrefix);
        return objects.get(aPrefix);
    }

    public Map<String, AIcSmartDataObject<?, ?>> getObjects() { return Map.copyOf(objects); }
}
