package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.common.scalar.AIiVariantScalar;
import eu.algites.lib.data.dataobject.AIiVariantValue;
import java.util.List;
import eu.algites.lib.common.object.merging.AIngListMergeStrategy_1;
import eu.algites.lib.common.object.merging.AIngValueMergeStrategy_1;
import eu.algites.lib.data.smartdataobject.AIiSdoMergePolicy;
import org.testng.Assert;
import org.testng.annotations.Test;

public class AItcVariantValueTest {
    @Test public void testRecursiveValue() {
        var locChild = new AIcVariantSmartDataObject();
        locChild.setField("name", "original");
        var locValue = new AIiVariantValue.ListValue(List.of(
            new AIiVariantValue.ScalarValue(AIiVariantScalar.fromValue(null)),
            new AIiVariantValue.ObjectValue(locChild)));
        var locRoot = new AIcVariantSmartDataObject();
        locRoot.setField("value", locValue);
        var locClone = locRoot.deepClone();
        Assert.assertEquals(locClone, locRoot);
        var locList = (AIiVariantValue.ListValue) locClone.getRawValue("value");
        var locClonedChild = (AIcVariantSmartDataObject) ((AIiVariantValue.ObjectValue) locList.value().get(1)).value();
        locClonedChild.setField("name", "changed");
        Assert.assertEquals(locChild.getRawValue("name"), "original");
        Assert.assertNotEquals(locClone, locRoot);
    }

    @Test public void testPresenceMetadataAndOperations() {
        var locSource = new AIcVariantSmartDataObject();
        var locTarget = new AIcVariantSmartDataObject();
        var locMetadata = locSource._getMetadata();
        var locChild = new AIcVariantSmartDataObject();
        locChild.setField("name", "original");
        locSource.setField("value", new AIiVariantValue.ListValue(List.of(
                new AIiVariantValue.ScalarValue(AIiVariantScalar.fromValue(null)),
                new AIiVariantValue.ObjectValue(locChild))));
        locSource.setField("null", null);
        Assert.assertTrue(locSource.isRawFieldPresent("null"));
        Assert.assertFalse(locSource.isRawFieldPresent("missing"));
        Assert.assertEquals(locSource.getFieldNames(), java.util.Set.of("value", "null"));
        Assert.assertTrue(locTarget.getFieldNames().isEmpty());
        locTarget.assignFromDeepCloneOf(locSource);
        Assert.assertEquals(locTarget, locSource);
        Assert.assertEquals(locTarget.hashCode(), locSource.hashCode());
        var locList = (AIiVariantValue.ListValue) locTarget.getRawValue("value");
        ((AIcVariantSmartDataObject) ((AIiVariantValue.ObjectValue) locList.value().get(1)).value())
                .setField("name", "changed");
        Assert.assertEquals(locChild.getRawValue("name"), "original");
        locTarget.mergeFromDeepCloneOf(locSource, eu.algites.lib.data.smartdataobject.AIiSdoMergePolicy.standard());
        var locMerged = (AIiVariantValue.ListValue) locTarget.getRawValue("value");
        Assert.assertEquals(locMerged.value().size(), 3);
        Assert.assertEquals(locMerged.value().get(0), locList.value().get(0));
        Assert.assertEquals(((AIiVariantValue.ObjectValue) locMerged.value().get(1)).value().getRawValue("name"), "changed");
        var locAdded = ((AIiVariantValue.ObjectValue) locMerged.value().get(2)).value();
        Assert.assertEquals(locAdded.getRawValue("name"), "original");
        Assert.assertNotSame(locAdded, locChild);
        var locReadOnly = (AIiVariantValue.ListValue) locSource.getReadOnlyProxy().getRawValue("value");
        Assert.assertFalse(((AIiVariantValue.ObjectValue) locReadOnly.value().get(1)).value()
                instanceof eu.algites.lib.data.smartdataobject.AIiVariantSmartDataObject);
        Assert.assertTrue(locSource.get_DeeplyRawValuesValidationIssues().isEmpty());
        locSource.unsetField("null");
        Assert.assertFalse(locSource.isRawFieldPresent("null"));
        Assert.assertEquals(locMetadata.getFields().stream().map(f -> f.getSemanticFieldName())
                .collect(java.util.stream.Collectors.toSet()), java.util.Set.of("value"));
    }
    @Test public void testImmutableContainersAndLiveObjects() {
        var locChild = new AIcVariantSmartDataObject();
        var locItems = new java.util.ArrayList<AIiVariantValue>();
        locItems.add(new AIiVariantValue.ObjectValue(locChild));
        var locValue = new AIiVariantValue.ListValue(locItems);
        locItems.clear();
        Assert.assertEquals(locValue.value().size(), 1);
        Assert.assertTrue(new AIiVariantValue.ListValue(List.of()).value().isEmpty());
        Assert.assertTrue(locChild.getFieldNames().isEmpty());
        Assert.expectThrows(UnsupportedOperationException.class, () -> locValue.value().clear());
        locChild.setField("enabled", new AIiVariantValue.ScalarValue(AIiVariantScalar.fromValue(true)));
        Assert.assertEquals(((AIiVariantValue.ObjectValue) locValue.value().get(0)).value().getRawValue("enabled"),
                new AIiVariantValue.ScalarValue(AIiVariantScalar.fromValue(true)));
    }

    @Test public void testDynamicMetadataConcurrentResolution() throws Exception {
        var locExecutor = java.util.concurrent.Executors.newFixedThreadPool(8);
        try {
            var locTasks = new java.util.ArrayList<java.util.concurrent.Callable<Void>>();
            for (int locIndex = 0; locIndex < 32; locIndex++) {
                var locName = "field" + locIndex;
                locTasks.add(() -> {
                    var locObject = new AIcVariantSmartDataObject();
                    var locMetadata = locObject._getMetadata();
                    var locField = locMetadata.getField(locName);
                    var locValues = List.of(true, 42, new AIiVariantValue.ListValue(List.of()),
                            new AIiVariantValue.ScalarValue(AIiVariantScalar.fromValue(null)));
                    var locKinds = List.of(AIiSdoValueMetadata.Kind.SCALAR, AIiSdoValueMetadata.Kind.SCALAR,
                            AIiSdoValueMetadata.Kind.COLLECTION, AIiSdoValueMetadata.Kind.NULL);
                    for (int locItem = 0; locItem < locValues.size(); locItem++) {
                        locObject.setField(locName, locValues.get(locItem));
                        var locSpecific = locField.getSpecificValueMetadata(locObject.getRawValue(locName));
                        Assert.assertEquals(locSpecific.getKind(), locKinds.get(locItem));
                        if (locSpecific.getKind() == AIiSdoValueMetadata.Kind.NULL)
                            Assert.assertSame(locSpecific, AIsSdoValueMetadata.NULL_TYPE);
                        Assert.assertEquals(locMetadata.getFields().stream().map(f -> f.getSemanticFieldName()).toList(), List.of(locName));
                    }
                    locObject.unsetField(locName);
                    Assert.assertTrue(locMetadata.getFields().isEmpty());
                    return null;
                });
            }
            for (var locFuture : locExecutor.invokeAll(locTasks)) locFuture.get();
        } finally { locExecutor.shutdownNow(); }
    }

    private static AIcVariantSmartDataObject object(String aField, String aValue) {
        var locObject = new AIcVariantSmartDataObject();
        locObject.setField(aField, aValue);
        return locObject;
    }

    private static AIcVariantSmartDataObject root(AIiVariantValue aValue) {
        var locRoot = new AIcVariantSmartDataObject();
        locRoot.setField("value", aValue);
        return locRoot;
    }

    @Test public void testMergeVariantObjectsWithSameField() {
        var locChild = object("name", "changed");
        var locSource = root(new AIiVariantValue.ObjectValue(object("name", "original")));
        var locTarget = root(new AIiVariantValue.ObjectValue(locChild));
        locTarget.mergeFromDeepCloneOf(locSource, AIiSdoMergePolicy.standard());
        Assert.assertSame(((AIiVariantValue.ObjectValue) locTarget.getRawValue("value")).value(), locChild);
        Assert.assertEquals(locChild.getRawValues(), java.util.Map.of("name", "original"));
    }

    @Test public void testMergeVariantObjectsWithDifferentFields() {
        var locChild = object("left", "existing");
        var locSource = root(new AIiVariantValue.ObjectValue(object("right", "incoming")));
        var locTarget = root(new AIiVariantValue.ObjectValue(locChild));
        locTarget.mergeFromDeepCloneOf(locSource, AIiSdoMergePolicy.standard());
        Assert.assertSame(((AIiVariantValue.ObjectValue) locTarget.getRawValue("value")).value(), locChild);
        Assert.assertEquals(locChild.getRawValues(), java.util.Map.of("left", "existing", "right", "incoming"));
    }

    @Test public void testMergeVariantListAppendDistinctItems() {
        var locExisting = new AIiVariantValue.ObjectValue(object("name", "existing"));
        var locIncoming = new AIiVariantValue.ObjectValue(object("name", "incoming"));
        var locTarget = root(new AIiVariantValue.ListValue(List.of(locExisting)));
        var locSource = root(new AIiVariantValue.ListValue(List.of(
                new AIiVariantValue.ObjectValue(object("name", "existing")), locIncoming)));
        locTarget.mergeFromDeepCloneOf(locSource, new AIiSdoMergePolicy() {
            @Override public AIngListMergeStrategy_1 listStrategy(String aPath, boolean aMapped) {
                return AIngListMergeStrategy_1.APPEND_DISTINCT_ITEMS;
            }
        });
        var locItems = ((AIiVariantValue.ListValue) locTarget.getRawValue("value")).value();
        Assert.assertEquals(locItems, List.of(locExisting, locIncoming));
        Assert.assertSame(((AIiVariantValue.ObjectValue) locItems.get(0)).value(), locExisting.value());
        Assert.assertNotSame(((AIiVariantValue.ObjectValue) locItems.get(1)).value(), locIncoming.value());
    }

    @Test public void testMergeVariantListReplaceValue() {
        var locIncoming = new AIiVariantValue.ObjectValue(object("name", "incoming"));
        var locSource = root(new AIiVariantValue.ListValue(List.of(locIncoming)));
        var locTarget = root(new AIiVariantValue.ListValue(List.of(
                new AIiVariantValue.ObjectValue(object("name", "existing")))));
        locTarget.mergeFromDeepCloneOf(locSource, new AIiSdoMergePolicy() {
            @Override public AIngValueMergeStrategy_1 valueStrategy(String aPath) {
                return AIngValueMergeStrategy_1.REPLACE_VALUE;
            }
        });
        Assert.assertEquals(locTarget, locSource);
        var locItems = ((AIiVariantValue.ListValue) locTarget.getRawValue("value")).value();
        Assert.assertEquals(locItems, List.of(locIncoming));
        Assert.assertNotSame(((AIiVariantValue.ObjectValue) locItems.get(0)).value(), locIncoming.value());
    }
}
