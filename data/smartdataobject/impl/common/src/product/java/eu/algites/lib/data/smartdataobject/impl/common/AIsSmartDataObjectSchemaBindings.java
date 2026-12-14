package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.data.dataobject.AIcdDataObjectSchemaIdentity;
import eu.algites.lib.data.dataobject.jsondefs.AIaDataObjectJsonSchema;
import eu.algites.lib.data.dataobject.yamldefs.AIaDataObjectYamlSchema;
import java.util.List;
import java.util.ArrayList;

/** Format-independent logical identity extraction from declared schema annotations. */
public final class AIsSmartDataObjectSchemaBindings {
    private AIsSmartDataObjectSchemaBindings() { }
    public static boolean sameIdentity(AIcdDataObjectSchemaIdentity aLeft, AIcdDataObjectSchemaIdentity aRight) {
        return aLeft == null ? aRight == null : aRight != null &&
                aLeft.schemaId().equals(aRight.schemaId()) && aLeft.schemaVersion() == aRight.schemaVersion();
    }
    public static List<AIcdDataObjectSchemaIdentity> identities(Class<?> aClass) {
        AIaDataObjectJsonSchema locJson = null;
        AIaDataObjectYamlSchema locYaml = null;
        for (var locType : AIsSmartDataObjectMetadataRegistry.hierarchy(aClass)) {
            var locJ = locType.getDeclaredAnnotation(AIaDataObjectJsonSchema.class);
            var locY = locType.getDeclaredAnnotation(AIaDataObjectYamlSchema.class);
            if (locJ != null) locJson = locJ;
            if (locY != null) locYaml = locY;
        }
        var locResult = new ArrayList<AIcdDataObjectSchemaIdentity>();
        if (locJson != null && !locJson.schemaId().isBlank() && locJson.schemaVersion() > 0)
            locResult.add(new AIcdDataObjectSchemaIdentity(locJson.schemaId(), locJson.schemaVersion(), locJson.schemaUrl()));
        if (locYaml != null && !locYaml.schemaId().isBlank() && locYaml.schemaVersion() > 0)
            locResult.add(new AIcdDataObjectSchemaIdentity(locYaml.schemaId(), locYaml.schemaVersion(), locYaml.schemaUrl()));
        return List.copyOf(locResult);
    }
}
