package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.common.enums.AIiEnumItem;
import eu.algites.lib.common.list.AIiBoundedList;
import eu.algites.lib.data.dataobject.AIaDataObjectField;
import eu.algites.lib.data.dataobject.AIiDataObject;
import eu.algites.lib.data.dataobject.AInFieldPresenceKind;
import java.util.List;
import java.util.Map;
import org.testng.annotations.Test;

/** Roundtrip of a typed immutable CHOICE, including transparent embedding. */
public final class AItcSmartDataObjectEmbeddedChoiceTest {
    enum TechnologyKind implements AIiEnumItem<String> {
        JAVA("java"), PYTHON("python");
        private final String code;
        TechnologyKind(String aCode) { code = aCode; }
        @Override public String code() { return code; }
    }
    interface Full extends AIiDataObject {
        @AIaDataObjectField(dataFieldName="Items") AIiBoundedList<? extends TechnologyKind> getItems();
    }
    @AIaSmartDataObjectImplementationBinding(readContracts={Full.class})
    public static class FullSDO extends AIcTypedSmartDataObject implements Full {
        @SuppressWarnings("unchecked")
        public AIiBoundedList<? extends TechnologyKind> getItems() { return (AIiBoundedList<? extends TechnologyKind>) get_RawField("Items"); }
    }
    sealed interface Choice extends AIiDataObject permits Ids, Complex { }
    record Ids(AIiBoundedList<? extends TechnologyKind> field1) implements Choice {
        @AIaDataObjectField(dataFieldName="TechnologyKindIds", order=0, presence=AInFieldPresenceKind.REQUIRED, allowsNull=false)
        public AIiBoundedList<? extends TechnologyKind> getTechnologyKindIds() { return field1; }
    }
    record Complex(Full field1) implements Choice {
        @AIaDataObjectField(dataFieldName="TechnologyKinds", order=0, presence=AInFieldPresenceKind.REQUIRED, allowsNull=false)
        public Full getTechnologyKinds() { return field1; }
    }
    interface Artifact extends AIiDataObject {
        @AIaDataObjectField(dataFieldName="Version") String getVersion();
        @eu.algites.lib.data.dataobject.jsondefs.AIaDataObjectFieldJsonSchema(embedded=true)
        @eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema(embedded=true)
        @AIaDataObjectField Choice getSelection();
    }
    @AIaSmartDataObjectImplementationBinding(readContracts={Artifact.class})
    public static class ArtifactSDO extends AIcTypedSmartDataObject implements Artifact {
        public String getVersion() { return (String) get_RawField("Version"); }
        public Choice getSelection() { return (Choice) get_RawField("Selection"); }
    }
    interface Wrapped extends AIiDataObject {
        @AIaDataObjectField(dataFieldName="Selection") Choice getSelection();
    }
    @AIaSmartDataObjectImplementationBinding(readContracts={Wrapped.class})
    public static class WrappedSDO extends AIcTypedSmartDataObject implements Wrapped {
        public Choice getSelection() { return (Choice) get_RawField("Selection"); }
    }
    private static AIiSmartDataObjectBindingRegistry registry() {
        return AIcSmartDataObjectBindingRegistry.builder().register(FullSDO.class)
                .register(ArtifactSDO.class).register(WrappedSDO.class).build();
    }
    @Test public void testEmbeddedIds() {
        var locRegistry = registry();
        Map<String,Object> locData = Map.of("Version", "1", "TechnologyKindIds", List.of("java", "python"));
        var locRestored = AIsSmartDataObjectFactory.fromData(Artifact.class, locData, locRegistry);
        if (!(locRestored.getSelection() instanceof Ids locIds) || !locIds.field1().isReadOnly()
                || !locIds.field1().equals(List.of(TechnologyKind.JAVA, TechnologyKind.PYTHON)))
            throw new AssertionError("Expected the typed read-only ID alternative");
        if (!locData.equals(AIsSmartDataObjectDataTree.toData((ArtifactSDO) locRestored, locRegistry)))
            throw new AssertionError("The logical CHOICE wrapper must not appear in the data tree");
    }
    @Test public void testEmbeddedComplex() {
        var locRegistry = registry();
        Map<String,Object> locData = Map.of("TechnologyKinds", Map.of("Items", List.of("java")));
        var locRestored = AIsSmartDataObjectFactory.fromData(Artifact.class, locData, locRegistry);
        if (!(locRestored.getSelection() instanceof Complex locComplex)
                || locComplex.field1().getItems().get(0) != TechnologyKind.JAVA)
            throw new AssertionError("Expected the typed complex alternative");
        if (!locData.equals(AIsSmartDataObjectDataTree.toData((ArtifactSDO) locRestored, locRegistry)))
            throw new AssertionError("Complex CHOICE roundtrip failed");
    }
    @Test public void testAbsentAndEmpty() {
        var locRegistry = registry();
        var locAbsent = AIsSmartDataObjectFactory.fromData(Artifact.class, Map.of(), locRegistry);
        if (locAbsent.getSelection() != null || !AIsSmartDataObjectDataTree.toData((ArtifactSDO) locAbsent, locRegistry).isEmpty())
            throw new AssertionError("Absent CHOICE must stay absent");
        Map<String,Object> locEmpty = Map.of("TechnologyKindIds", List.of());
        var locSelected = AIsSmartDataObjectFactory.fromData(Artifact.class, locEmpty, locRegistry);
        if (!(locSelected.getSelection() instanceof Ids) || !locEmpty.equals(AIsSmartDataObjectDataTree.toData((ArtifactSDO) locSelected, locRegistry)))
            throw new AssertionError("Explicit empty collection must retain the selected alternative");
    }
    @Test public void testWrapped() {
        var locRegistry = registry();
        Map<String,Object> locData = Map.of("Selection", Map.of("TechnologyKindIds", List.of("python")));
        var locRestored = AIsSmartDataObjectFactory.fromData(Wrapped.class, locData, locRegistry);
        if (!(locRestored.getSelection() instanceof Ids) || !locData.equals(AIsSmartDataObjectDataTree.toData((WrappedSDO) locRestored, locRegistry)))
            throw new AssertionError("Wrapped CHOICE roundtrip failed");
    }
    @Test public void testInvalid() {
        var locRegistry = registry();
        for (Map<String,?> locData : List.<Map<String,?>>of(
                Map.of("TechnologyKindIds", List.of("java"), "TechnologyKinds", Map.of("Items", List.of("java"))),
                Map.of("TechnologyKindIds", List.of("unknown")),
                Map.of("Selection", Map.of("TechnologyKindIds", List.of("java"))),
                Map.of("Unexpected", true))) {
            try {
                AIsSmartDataObjectFactory.fromData(Artifact.class, locData, locRegistry);
            } catch (IllegalArgumentException aExpected) { continue; }
            throw new AssertionError("Invalid CHOICE accepted: " + locData);
        }
    }
    sealed interface Revision extends AIiDataObject permits IntegerRevision, StringRevision { }
    record IntegerRevision(Integer value) implements Revision {
        @AIaDataObjectField(dataFieldName="IntegerValue", order=0, presence=AInFieldPresenceKind.REQUIRED, allowsNull=true)
        public Integer getIntegerValue() { return value; }
    }
    record StringRevision(String value) implements Revision {
        @AIaDataObjectField(dataFieldName="StringValue", order=0, presence=AInFieldPresenceKind.REQUIRED, allowsNull=false)
        public String getStringValue() { return value; }
    }
    interface Revisions extends AIiDataObject {
        @AIaDataObjectField(dataFieldName="Choice1", minItemCount=2, maxItemCount=5)
        AIiBoundedList<? extends Revision> getChoice1List();
    }
    @AIaSmartDataObjectImplementationBinding(readContracts={Revisions.class})
    public static class RevisionsSDO extends AIcTypedSmartDataObject implements Revisions {
        @SuppressWarnings("unchecked")
        public AIiBoundedList<? extends Revision> getChoice1List() {
            return (AIiBoundedList<? extends Revision>) get_RawField("Choice1List");
        }
    }
    @Test public void testNullableAndRepeatedChoices() {
        var registry = AIcSmartDataObjectBindingRegistry.builder().register(RevisionsSDO.class).build();
        var nullable = new java.util.LinkedHashMap<String,Object>();
        nullable.put("IntegerValue", null);
        Map<String,Object> data = Map.of("Choice1", List.of(nullable, Map.of("StringValue", "abc"),
                Map.of("IntegerValue", 5)));
        var result = AIsSmartDataObjectFactory.fromData(Revisions.class, data, registry);
        org.testng.Assert.assertEquals(AIsSmartDataObjectDataTree.toData((RevisionsSDO) result, registry), data);
        org.testng.Assert.assertEquals(result.getChoice1List().getMinSize(), Integer.valueOf(2));
        org.testng.Assert.assertEquals(result.getChoice1List().getMaxSize(), Integer.valueOf(5));
        org.testng.Assert.expectThrows(IllegalArgumentException.class, () ->
                AIsSmartDataObjectFactory.fromData(Revisions.class,
                        Map.of("Choice1", List.of(Map.of("IntegerValue", 1))), registry));
    }
}
