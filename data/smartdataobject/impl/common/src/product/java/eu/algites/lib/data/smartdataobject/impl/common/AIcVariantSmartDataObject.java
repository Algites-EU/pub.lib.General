package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.data.dataobject.*;
import eu.algites.lib.data.smartdataobject.*;
import eu.algites.lib.common.object.cloning.AIiDeepCloneContext;
import eu.algites.lib.common.object.cloning.AIsDeepCloneUtils;
import java.util.*;

/** Open semantic storage or a live adapter over a typed SDO, with optional logical identity. */
public class AIcVariantSmartDataObject extends
        AIcSmartDataObject<AIcVariantSmartDataObject, AIcVariantSmartDataObject.ReadOnlyProxy>
        implements AIiVariantSmartDataObject {
    private AIcdDataObjectSchemaIdentity identity;
    private AIcTypedSmartDataObject<?, ?> delegate;
    private final ReadOnlyProxy proxy = new ReadOnlyProxy(this);

    public AIcVariantSmartDataObject() { }
    public AIcVariantSmartDataObject(AIcdDataObjectSchemaIdentity aIdentity) { identity = aIdentity; }
    public AIcVariantSmartDataObject(AIiTypedSmartDataObject aDelegate) {
        attach(aDelegate);
    }
    public AIcVariantSmartDataObject(AIcdDataObjectSchemaIdentity aIdentity, AIiTypedSmartDataObject aDelegate) {
        attach(aDelegate, aIdentity);
    }
    private void attach(AIiTypedSmartDataObject aDelegate) { attach(aDelegate, null); }
    private void attach(AIiTypedSmartDataObject aDelegate, AIcdDataObjectSchemaIdentity aIdentity) {
        if (!(aDelegate instanceof AIcTypedSmartDataObject<?, ?> locTyped))
            throw new IllegalArgumentException("Variant delegate must use the common typed SDO runtime");
        delegate = locTyped;
        shareRawStateWith(delegate);
        var locIdentities = AIsSmartDataObjectSchemaBindings.identities(delegate.getClass());
        if (aIdentity != null) {
            if (locIdentities.stream().noneMatch(i -> AIsSmartDataObjectSchemaBindings.sameIdentity(i, aIdentity)))
                throw new IllegalArgumentException("Explicit identity does not match typed delegate");
            identity = aIdentity;
        } else if (!locIdentities.isEmpty()) {
            identity = locIdentities.get(0);
            for (var locIdentity : locIdentities)
                if (!AIsSmartDataObjectSchemaBindings.sameIdentity(identity, locIdentity))
                    throw new IllegalArgumentException("Conflicting logical schema identities on typed delegate");
        }
    }

    @Override protected AIcSmartDataObject<?, ?> storageOwner() { return delegate == null ? this : delegate; }
    @Override public AIcdDataObjectSchemaIdentity getSchemaIdentity() { return identity; }
    @Override public boolean isTyped() { return delegate != null; }
    @Override public AIiTypedSmartDataObject getTypedObject() { return delegate; }
    @Override public AIiDataObject getTypedReadOnlyObject() { return delegate == null ? null : delegate.getReadOnlyProxy(); }
    @Override public Set<String> getFieldNames() {
        var locNames = new LinkedHashSet<String>();
        for (var locField : _getMetadata().getFields()) locNames.add(locField.getSemanticFieldName());
        return Collections.unmodifiableSet(locNames);
    }
    @Override public Object getEffectiveValue(String aName) { return get_EffectiveField(aName); }
    @Override public void setField(String aName, Object aValue) { set_RawField(aName, aValue); }
    @Override public void unsetField(String aName) { unset_Field(aName); }
    @Override protected void validateRawAssignment(String aName, Object aValue) {
        if (delegate == null) validateOpenValue(aValue, new IdentityHashMap<>());
        super.validateRawAssignment(aName, aValue);
    }
    private static void validateOpenValue(Object aValue, IdentityHashMap<Object, Boolean> aSeen) {
        if (aValue == null || aSeen.put(aValue, Boolean.TRUE) != null) return;
        AIsSdoValueMetadata.resolve(aValue);
        if (aValue instanceof Map<?, ?> locMap) {
            for (var locEntry : locMap.entrySet()) {
                if (!(locEntry.getKey() instanceof String)) throw new IllegalArgumentException("Non-string variant map key");
                validateOpenValue(locEntry.getValue(), aSeen);
            }
        } else if (aValue instanceof Collection<?> locItems) {
            for (var locItem : locItems) validateOpenValue(locItem, aSeen);
        } else if (aValue.getClass().isArray()) {
            for (int locIndex = 0; locIndex < java.lang.reflect.Array.getLength(aValue); locIndex++)
                validateOpenValue(java.lang.reflect.Array.get(aValue, locIndex), aSeen);
        }
    }

    @Override public AIiSmartDataObjectMetadata _getMetadata() {
        return delegate == null ? new DynamicMetadata(this) : delegate._getMetadata();
    }
    @Override protected List<eu.algites.lib.common.list.AIiKeyDefinition<Object, ?>> indexDefinitions(
            AIiSmartDataObjectFieldMetadata aField) {
        return delegate == null ? List.of() : delegate.indexDefinitions(aField);
    }
    @Override public ReadOnlyProxy getReadOnlyProxy() { return proxy; }
    @Override protected AIcVariantSmartDataObject createEmptyClone() {
        try {
            var locConstructor = getClass().getDeclaredConstructor();
            return locConstructor.newInstance();
        } catch (ReflectiveOperationException aError) {
            throw new IllegalStateException("Variant clone requires an accessible no-argument constructor", aError);
        }
    }
    @Override public AIcVariantSmartDataObject clone() {
        if (delegate == null) return super.clone();
        var locClone = createEmptyClone();
        locClone.attach((AIiTypedSmartDataObject) delegate.clone(), identity);
        copyAdditionalCloneStateTo(locClone, null);
        return locClone;
    }
    @Override public AIcVariantSmartDataObject deepCloneWithContext(AIiDeepCloneContext aContext) {
        if (delegate == null) return super.deepCloneWithContext(aContext);
        var locExisting = AIsDeepCloneUtils.findClone(this, aContext);
        if (locExisting != null) return (AIcVariantSmartDataObject) locExisting;
        var locClone = createEmptyClone();
        AIsDeepCloneUtils.registerClone(this, locClone, aContext);
        locClone.attach((AIiTypedSmartDataObject) delegate.deepCloneWithContext(aContext), identity);
        copyAdditionalCloneStateTo(locClone, aContext);
        return locClone;
    }
    @Override protected void copyAdditionalCloneStateTo(AIcSmartDataObject<?, ?> aClone, AIiDeepCloneContext aContext) {
        ((AIcVariantSmartDataObject) aClone).identity = identity;
    }

    public static final class ReadOnlyProxy extends AIcSmartDataObjectProxy<AIcVariantSmartDataObject>
            implements AIiVariantDataObject {
        private ReadOnlyProxy(AIcVariantSmartDataObject aObject) { super(aObject); }
        @Override public AIcdDataObjectSchemaIdentity getSchemaIdentity() { return getProxiedObject().getSchemaIdentity(); }
        @Override public boolean isTyped() { return getProxiedObject().isTyped(); }
        @Override public Set<String> getFieldNames() { return getProxiedObject().getFieldNames(); }
        @Override public boolean isRawFieldPresent(String aName) { return isReadOnlyFieldPresent(aName); }
        @Override public Object getRawValue(String aName) { return getReadOnlyRawField(aName); }
        @Override public Object getEffectiveValue(String aName) { return getReadOnlyEffectiveField(aName); }
        @Override public AIiDataObject getTypedReadOnlyObject() { return getProxiedObject().getTypedReadOnlyObject(); }
    }

    private record DynamicMetadata(AIcVariantSmartDataObject object) implements AIiSmartDataObjectMetadata {
        @Override public Class<? extends AIcSmartDataObject> getImplementationClass() { return object.getClass(); }
        @Override public Collection<? extends AIiSmartDataObjectFieldMetadata> getFields() {
            return object.getRawValues().keySet().stream().map(this::getField).toList();
        }
        @Override public AIiSmartDataObjectFieldMetadata getField(String aName) {
            if (aName == null || aName.isEmpty()) throw new IllegalArgumentException("Empty variant field name");
            return new DynamicField(aName);
        }
        @Override public Collection<? extends AIiSmartDataObjectFormatBindingMetadata> getFormatBindings() { return List.of(); }
        @Override public Optional<? extends AIiSmartDataObjectFormatBindingMetadata> getFormatBinding(String aFormat, String aProvider) { return Optional.empty(); }
    }
    private record DynamicField(String getSemanticFieldName) implements AIiVariantFieldMetadata {
        @AIaDataObjectField private static void openFieldPolicy() { }
        private static final AIaDataObjectField POLICY;
        static {
            try { POLICY = DynamicField.class.getDeclaredMethod("openFieldPolicy").getAnnotation(AIaDataObjectField.class); }
            catch (ReflectiveOperationException aError) { throw new ExceptionInInitializerError(aError); }
        }
        @Override public String getDataFieldName() { return getSemanticFieldName; }
        @Override public java.lang.reflect.Method getEffectiveGetter() { return null; }
        @Override public Class<?> getValueClass() { return Object.class; }
        @Override public java.lang.reflect.Type getEffectiveReturnType() { return Object.class; }
        @Override public AIaDataObjectField getDefinition() { return POLICY; }
        @Override public AIiSmartDataObjectFieldDefaultMetadata getDefault() { return null; }
        @Override public AIaDataObjectFieldStringConstraints getStringConstraints() { return null; }
        @Override public AIaDataObjectFieldNumericConstraints getNumericConstraints() { return null; }
        @Override public AIaDataObjectFieldListConstraints getListConstraints() { return null; }
        @Override public AIaDataObjectFieldObjectConstraints getObjectConstraints() { return null; }
        @Override public List<AIaDataObjectListKeyDefinition> getKeyDefinitions() { return List.of(); }
    }
}
