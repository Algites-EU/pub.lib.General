package eu.algites.lib.data.smartdataobject.impl.format.json;

import eu.algites.lib.data.dataobject.AIiDataObject;
import eu.algites.lib.data.smartdataobject.AIiSmartDataObject;
import eu.algites.lib.data.dataobject.jsondefs.AIaDataObjectJsonSchema;
import eu.algites.lib.data.smartdataobject.impl.common.*;
import eu.algites.lib.text.format.AInTextFormatType;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Service-discovered JSON format binding for the new common SDO runtime.
 * The provider does not depend on the deprecated JSON SDO marker classes.
 *
 * @author linhart1
 */
public final class AIcJsonFormatBindingProvider implements AIiSmartDataObjectFormatBindingProvider {
    /** Stable built-in provider identifier. */
    public static final String PROVIDER_ID = "algites-json";

    /** {@inheritDoc} */
    @Override public String getFormatId() { return AInTextFormatType.JSON.code(); }
    /** {@inheritDoc} */
    @Override public String getProviderId() { return PROVIDER_ID; }

    /** {@inheritDoc} */
    @Override public Optional<? extends AIiSmartDataObjectFormatBindingMetadata> resolveMetadata(
            AIiSmartDataObjectMetadata aMetadata) {
        AIaDataObjectJsonSchema schema = null;
        for (Class<?> type : AIsSmartDataObjectFormatMetadataUtils.hierarchy(aMetadata.getImplementationClass())) {
            AIaDataObjectJsonSchema declared = type.getDeclaredAnnotation(AIaDataObjectJsonSchema.class);
            if (declared != null) schema = declared;
        }
        AIaDataObjectJsonSchema captured = schema;
        return schema == null ? Optional.empty() : Optional.of(new JsonMetadata(captured));
    }

    /** {@inheritDoc} */
    @Override public AIiSmartDataObjectMarshaller createMarshaller() {
        return (object, registry) -> AIsJsonSyntax.write(eu.algites.lib.data.smartdataobject.impl.common.AInSmartDataObjectWireFormat.JSON.withFormat(() -> AIsSmartDataObjectDataTree.toVariantData(object, registry)));
    }

    /** {@inheritDoc} */
    @Override public AIiSmartDataObjectUnmarshaller createUnmarshaller() {
        return AIiSmartDataObjectUnmarshaller.withDynamicSchemaHandling(
                (aText, aContract, aRegistry) -> (AIiSmartDataObject) eu.algites.lib.data.smartdataobject.impl.common.AInSmartDataObjectWireFormat.JSON.withFormat(() -> AIsSmartDataObjectFactory.fromData(
                        aContract, parseObject(aText), aRegistry)),
                (aText, aIdentity, aRegistry) -> eu.algites.lib.data.smartdataobject.impl.common.AInSmartDataObjectWireFormat.JSON.withFormat(() -> AIsVariantSmartDataObjects.fromData(
                        aIdentity, parseObject(aText), aRegistry)));
    }

    private static Map<String, Object> parseObject(String aText) {
        Object decoded = AIsJsonSyntax.parse(aText);
        if (!(decoded instanceof Map<?, ?> map))
            throw new IllegalArgumentException("JSON root SDO must be an object");
        Map<String, Object> result = new LinkedHashMap<>();
        for (var entry : map.entrySet()) result.put((String) entry.getKey(), entry.getValue());
        return result;
    }

    /** Immutable JSON Schema identity contributed to a class's metadata. */
    public record JsonMetadata(AIaDataObjectJsonSchema schema)
            implements AIiSmartDataObjectFormatBindingMetadata {
        /** @return external JSON code */
        @Override public String getFormatId() { return AInTextFormatType.JSON.code(); }
        /** @return built-in JSON provider ID */
        @Override public String getProviderId() { return PROVIDER_ID; }
        /** @return schema identifier (possibly empty) */
        public String getSchemaId() { return schema.schemaId(); }
        /** @return schema version or -1 */
        public int getSchemaVersion() { return schema.schemaVersion(); }
        /** @return schema URL, possibly empty */
        public String getSchemaUrl() { return schema.schemaUrl(); }
    }
}
