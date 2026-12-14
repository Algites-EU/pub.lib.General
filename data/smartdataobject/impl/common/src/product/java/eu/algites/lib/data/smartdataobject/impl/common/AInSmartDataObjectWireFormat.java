package eu.algites.lib.data.smartdataobject.impl.common;

import java.lang.reflect.AnnotatedElement;
import java.util.function.Supplier;
import eu.algites.lib.data.dataobject.jsondefs.AIaDataObjectFieldJsonSchema;
import eu.algites.lib.data.dataobject.yamldefs.AIaDataObjectFieldYamlSchema;
import eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema;

/** Operation-local wire projection. The ordinary canonical tree uses JSON names. */
public enum AInSmartDataObjectWireFormat {
    JSON, YAML, XML;

    private static final ThreadLocal<AInSmartDataObjectWireFormat> CURRENT =
            ThreadLocal.withInitial(() -> JSON);

    public static AInSmartDataObjectWireFormat current() { return CURRENT.get(); }

    /** Scope recursive graph conversion, restoring the caller's projection on failure too. */
    public <T> T withFormat(Supplier<T> aAction) {
        var locPrevious = CURRENT.get();
        CURRENT.set(this);
        try { return aAction.get(); }
        finally { CURRENT.set(locPrevious); }
    }

    public Boolean declaredEmbedding(AnnotatedElement aElement) {
        return switch (this) {
            case JSON -> { var a = aElement.getDeclaredAnnotation(AIaDataObjectFieldJsonSchema.class); yield a == null ? null : a.embedded(); }
            case YAML -> { var a = aElement.getDeclaredAnnotation(AIaDataObjectFieldYamlSchema.class); yield a == null ? null : a.embedded(); }
            case XML -> { var a = aElement.getDeclaredAnnotation(AIaDataObjectFieldXmlSchema.class); yield a == null ? null : a.embedded(); }
        };
    }

    public boolean isEmbedded(AnnotatedElement aElement) {
        return Boolean.TRUE.equals(declaredEmbedding(aElement));
    }
}
