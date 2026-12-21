package eu.algites.lib.common.techbase;

import java.lang.reflect.*;
import java.util.*;
import java.util.function.Predicate;

/** Resolves Java reflection types without dependencies on data-object infrastructure. */
public final class AIsGenericTypeUtils {
    private AIsGenericTypeUtils() { }

    /** Resolves a member type in the context of a subtype of its declaring class.
     * Unbound variables remain variables, rather than being replaced by their bounds.
     */
    public static Type resolve(Type aType, Class<?> aDeclaring, Type aContext) {
        Map<TypeVariable<?>, Type> bindings = project(aContext, aDeclaring);
        if (bindings == null) throw new IllegalArgumentException("Unrelated type context: " + aContext);
        return substitute(aType, bindings, new HashSet<>());
    }

    private static Map<TypeVariable<?>, Type> project(Type context, Class<?> target) {
        Class<?> raw = context instanceof ParameterizedType p ? (Class<?>) p.getRawType()
                : context instanceof Class<?> c ? c : null;
        if (raw == null || !target.isAssignableFrom(raw)) return null;
        Map<TypeVariable<?>, Type> bindings = new HashMap<>();
        bind(context, bindings);
        if (raw == target) return bindings;
        List<Type> parents = new ArrayList<>(Arrays.asList(raw.getGenericInterfaces()));
        if (raw.getGenericSuperclass() != null) parents.add(raw.getGenericSuperclass());
        for (Type parent : parents) {
            var result = project(substitute(parent, bindings, new HashSet<>()), target);
            if (result != null) return result;
        }
        return null;
    }

    private static void bind(Type context, Map<TypeVariable<?>, Type> bindings) {
        if (!(context instanceof ParameterizedType p)) return;
        bind(p.getOwnerType(), bindings);
        TypeVariable<?>[] variables = ((Class<?>) p.getRawType()).getTypeParameters();
        Type[] arguments = p.getActualTypeArguments();
        for (int i = 0; i < variables.length; i++) bindings.put(variables[i], arguments[i]);
    }

    private static Type substitute(Type type, Map<TypeVariable<?>, Type> bindings, Set<TypeVariable<?>> active) {
        if (type instanceof TypeVariable<?> v) {
            Type replacement = bindings.get(v);
            if (replacement == null || !active.add(v)) return v;
            try { return substitute(replacement, bindings, active); }
            finally { active.remove(v); }
        }
        if (type instanceof ParameterizedType p) {
            Type owner = substitute(p.getOwnerType(), bindings, active);
            Type[] args = substituteAll(p.getActualTypeArguments(), bindings, active);
            return new Parameterized(p.getRawType(), owner, args);
        }
        if (type instanceof WildcardType w)
            return new Wildcard(substituteAll(w.getUpperBounds(), bindings, active),
                    substituteAll(w.getLowerBounds(), bindings, active));
        if (type instanceof GenericArrayType a) {
            Type item = substitute(a.getGenericComponentType(), bindings, active);
            return item instanceof Class<?> c ? Array.newInstance(c, 0).getClass() : new GenericArray(item);
        }
        return type;
    }

    private static Type[] substituteAll(Type[] types, Map<TypeVariable<?>, Type> bindings, Set<TypeVariable<?>> active) {
        return Arrays.stream(types).map(t -> substitute(t, bindings, active)).toArray(Type[]::new);
    }

    /** Finds the first matching class in a type or its arguments/upper bounds.
     * Bounds are only a fallback; lower bounds do not establish a readable type.
     */
    public static Class<?> findClass(Type aType, Predicate<Class<?>> aPredicate) {
        return find(aType, aPredicate, new HashSet<>());
    }

    private static Class<?> find(Type type, Predicate<Class<?>> predicate, Set<Type> active) {
        if (type == null || !active.add(type)) return null;
        try {
            if (type instanceof Class<?> c) return predicate.test(c) ? c : null;
            Type[] children;
            if (type instanceof ParameterizedType p) {
                Class<?> raw = find(p.getRawType(), predicate, active);
                if (raw != null) return raw;
                children = p.getActualTypeArguments();
            } else if (type instanceof TypeVariable<?> v) children = v.getBounds();
            else if (type instanceof WildcardType w) children = w.getUpperBounds();
            else if (type instanceof GenericArrayType a) children = new Type[]{a.getGenericComponentType()};
            else return null;
            for (Type child : children) {
                Class<?> result = find(child, predicate, active);
                if (result != null) return result;
            }
            return null;
        } finally { active.remove(type); }
    }

    private record Parameterized(Type raw, Type owner, Type[] args) implements ParameterizedType {
        public Type getRawType() { return raw; }
        public Type getOwnerType() { return owner; }
        public Type[] getActualTypeArguments() { return args.clone(); }
        @Override public boolean equals(Object o) { return o instanceof ParameterizedType p
                && Objects.equals(raw, p.getRawType()) && Objects.equals(owner, p.getOwnerType())
                && Arrays.equals(args, p.getActualTypeArguments()); }
        @Override public int hashCode() { return Arrays.hashCode(args) ^ Objects.hashCode(owner) ^ Objects.hashCode(raw); }
        @Override public String getTypeName() { return raw.getTypeName() + "<" + String.join(", ", Arrays.stream(args).map(Type::getTypeName).toList()) + ">"; }
        @Override public String toString() { return getTypeName(); }
    }
    private record Wildcard(Type[] upper, Type[] lower) implements WildcardType {
        public Type[] getUpperBounds() { return upper.clone(); }
        public Type[] getLowerBounds() { return lower.clone(); }
        @Override public boolean equals(Object o) { return o instanceof WildcardType w
                && Arrays.equals(upper, w.getUpperBounds()) && Arrays.equals(lower, w.getLowerBounds()); }
        @Override public int hashCode() { return Arrays.hashCode(upper) ^ Arrays.hashCode(lower); }
        @Override public String getTypeName() { return lower.length > 0 ? "? super " + lower[0].getTypeName()
                : upper.length == 0 || upper[0] == Object.class ? "?" : "? extends " + upper[0].getTypeName(); }
        @Override public String toString() { return getTypeName(); }
    }
    private record GenericArray(Type item) implements GenericArrayType {
        public Type getGenericComponentType() { return item; }
        @Override public boolean equals(Object o) { return o instanceof GenericArrayType a && item.equals(a.getGenericComponentType()); }
        @Override public int hashCode() { return item.hashCode(); }
        @Override public String getTypeName() { return item.getTypeName() + "[]"; }
        @Override public String toString() { return getTypeName(); }
    }
}
