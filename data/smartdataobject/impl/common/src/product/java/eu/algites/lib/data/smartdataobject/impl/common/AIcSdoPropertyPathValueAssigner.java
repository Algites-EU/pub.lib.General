package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.common.list.AIiBoundedList;
import eu.algites.lib.common.list.AIiMultiMappedList;
import eu.algites.lib.common.set.AIiBoundedSet;
import eu.algites.lib.common.set.AIiMultiMappedSet;
import eu.algites.lib.data.dataobject.AIiDataObject;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Objects;

/** Metadata-driven incremental writes to typed SDOs using their normal mutation APIs. */
public final class AIcSdoPropertyPathValueAssigner implements AIiSdoPropertyPathValueAssigner {
    private final AIiSmartDataObjectBindingRegistry registry;

    public AIcSdoPropertyPathValueAssigner(AIiSmartDataObjectBindingRegistry aRegistry) {
        registry = Objects.requireNonNull(aRegistry).snapshot();
    }

    @Override public void assign(String aPath, AIiSdoPropertyPathAssignment aAssignment) {
        try {
            write(aAssignment.getTarget(), AIcSdoPropertyPathParser.parse(aPath), 0,
                    Objects.requireNonNull(aAssignment.getValue()));
        } catch (RuntimeException error) {
            throw new IllegalArgumentException("Cannot assign SDO path " + aPath + ": " + error.getMessage(), error);
        }
    }

    private AIiSmartDataObjectBinding binding(AIcSmartDataObject<?, ?> target) {
        var result = registry.getBinding(target.getClass());
        if (result == null) throw new IllegalArgumentException("Unregistered SDO: " + target.getClass());
        return result;
    }

    private static AIiSmartDataObjectFieldMetadata field(AIiSmartDataObjectBinding owner, String name) {
        var field = owner.getMetadata().getField(name);
        if (field == null) throw new IllegalArgumentException("Unknown semantic field: " + name);
        return field;
    }

    private static Type unwrap(Type type) {
        while (type instanceof WildcardType wildcard) type = wildcard.getUpperBounds()[0];
        return type;
    }

    private AIiSmartDataObjectBinding nested(Type type, AIiSmartDataObjectBinding owner, String name) {
        if (!(unwrap(type) instanceof Class<?> contract) || !AIiDataObject.class.isAssignableFrom(contract))
            throw new IllegalArgumentException("Not a nested SDO field: " + name);
        return registry.resolveBinding(contract.asSubclass(AIiDataObject.class), owner, name);
    }

    private Object scalar(String text, Type type, AIiSmartDataObjectBinding owner, String name) {
        Object result = AIsSmartDataObjectFactory.convert(text, unwrap(type), owner, name, registry,
                new IdentityHashMap<>());
        if (result instanceof Double d && !Double.isFinite(d) || result instanceof Float f && !Float.isFinite(f))
            throw new IllegalArgumentException("Non-finite number: " + name);
        return result;
    }

    private static AIcSmartDataObject<?, ?> mutable(Object value) {
        if (!(value instanceof AIcSmartDataObject<?, ?> object))
            throw new IllegalArgumentException("Path does not refer to a mutable SDO");
        return object;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private void write(AIcSmartDataObject<?, ?> object, List<AIcSdoPropertyPathParser.Segment> path,
            int offset, String value) {
        var step = path.get(offset);
        var owner = binding(object);
        var field = field(owner, step.field());
        String name = step.field();
        Type type = field.getEffectiveReturnType();
        boolean terminal = offset == path.size() - 1;
        Class<?> raw = field.getValueClass();
        boolean list = AIiBoundedList.class.isAssignableFrom(raw);
        boolean set = AIiBoundedSet.class.isAssignableFrom(raw);
        if (step.selector() == null) {
            if (terminal) {
                if (list || set) throw new IllegalArgumentException("Collection needs a selector");
                object.set_RawField(name, scalar(value, type, owner, name));
            } else if (object.isRawFieldPresent(name)) {
                write(mutable(object.getRawValue(name)), path, offset + 1, value);
            } else {
                var child = AIsSmartDataObjectFactory.create(nested(type, owner, name).getImplementationClass());
                write(child, path, offset + 1, value);
                object.set_RawField(name, child);
            }
            return;
        }
        if (!(list || set) || !(type instanceof ParameterizedType generic))
            throw new IllegalArgumentException("Selector requires a typed bounded collection: " + name);
        Type itemType = unwrap(generic.getActualTypeArguments()[0]);
        boolean indexed = AIiMultiMappedList.class.isAssignableFrom(raw) || AIiMultiMappedSet.class.isAssignableFrom(raw);
        Object storage = object.get_OrCreateCollectionField(name, indexed);
        if (!(storage instanceof Collection items))
            throw new IllegalArgumentException("Collection is explicitly empty/null: " + name);
        if (indexed) {
            if (terminal) throw new IllegalArgumentException("Indexed item requires a child field");
            var keys = field.getKeyDefinitions().stream().filter(k -> k.selector().isEmpty()).toList();
            if (keys.size() != 1 || keys.get(0).fields().length != 1)
                throw new IllegalArgumentException("Selector requires exactly one single-field schema key: " + name);
            var key = keys.get(0);
            var itemBinding = nested(itemType, owner, name);
            var keyPath = AIcSdoPropertyPathParser.parse(key.fields()[0]);
            var keyOwner = itemBinding;
            for (int i = 0; i < keyPath.size() - 1; i++) {
                var part = keyPath.get(i).field();
                keyOwner = nested(field(keyOwner, part).getEffectiveReturnType(), keyOwner, part);
            }
            String keyName = keyPath.get(keyPath.size() - 1).field();
            Object typedKey = scalar(step.selector(), field(keyOwner, keyName).getEffectiveReturnType(), keyOwner, keyName);
            if (path.subList(offset + 1, path.size()).equals(keyPath)
                    && !Objects.equals(typedKey, scalar(value, field(keyOwner, keyName).getEffectiveReturnType(), keyOwner, keyName)))
                throw new IllegalArgumentException("Assignment changes the selected key: " + name);
            List matches = storage instanceof AIiMultiMappedList mapped
                    ? (List) mapped.mapByKeyId(key.name()).get(typedKey)
                    : (List) ((AIiMultiMappedSet) storage).mapByKeyId(key.name()).get(typedKey);
            if (matches != null && !matches.isEmpty()) {
                if (matches.size() != 1) throw new IllegalArgumentException("Ambiguous collection key: " + name);
                write(mutable(matches.get(0)), path, offset + 1, value);
            } else {
                var child = AIsSmartDataObjectFactory.create(itemBinding.getImplementationClass());
                write(child, keyPath, 0, step.selector());
                write(child, path, offset + 1, value);
                // The selected key must still match after the requested write.
                var definition = new AIcSdoResolvedKeyDefinition(key.name(), key.fields(), key.required());
                if (!Objects.equals(typedKey, definition.extractKey(child)))
                    throw new IllegalArgumentException("Assignment changes the new item's selected key: " + name);
                if (!items.add(child)) throw new IllegalArgumentException("Collection rejected new item: " + name);
            }
            return;
        }
        if (!list) throw new IllegalArgumentException("Unindexed sets do not have positions: " + name);
        if (!step.selector().matches("[0-9]+")) throw new IllegalArgumentException("Expected nonnegative list index");
        int index = Integer.parseInt(step.selector());
        List values = (List) storage;
        if (index > values.size()) throw new IllegalArgumentException("List index would leave a gap: " + index);
        if (terminal) {
            Object converted = scalar(value, itemType, owner, name);
            if (index == values.size()) values.add(converted);
            else values.set(index, converted);
        } else if (index < values.size()) {
            write(mutable(values.get(index)), path, offset + 1, value);
        } else {
            var child = AIsSmartDataObjectFactory.create(nested(itemType, owner, name).getImplementationClass());
            write(child, path, offset + 1, value);
            values.add(child);
        }
    }
}
