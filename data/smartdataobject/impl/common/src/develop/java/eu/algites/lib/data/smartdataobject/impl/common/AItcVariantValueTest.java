package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.common.scalar.AIiVariantScalar;
import eu.algites.lib.data.dataobject.AIiVariantValue;
import java.util.List;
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
        Assert.assertEquals(locTarget, locSource);
        var locReadOnly = (AIiVariantValue.ListValue) locSource.getReadOnlyProxy().getRawValue("value");
        Assert.assertFalse(((AIiVariantValue.ObjectValue) locReadOnly.value().get(1)).value()
                instanceof eu.algites.lib.data.smartdataobject.AIiVariantSmartDataObject);
        Assert.assertTrue(locSource.get_DeeplyRawValuesValidationIssues().isEmpty());
        locSource.unsetField("null");
        Assert.assertFalse(locSource.isRawFieldPresent("null"));
        Assert.assertEquals(locMetadata.getFields().stream().map(f -> f.getSemanticFieldName())
                .collect(java.util.stream.Collectors.toSet()), java.util.Set.of("value"));
    }
}
