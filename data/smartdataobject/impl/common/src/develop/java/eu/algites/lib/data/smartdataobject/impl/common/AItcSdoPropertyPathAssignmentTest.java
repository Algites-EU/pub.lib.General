package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.common.enums.AIiEnumItem;
import eu.algites.lib.common.list.AIiBoundedList;
import eu.algites.lib.common.list.AIiMultiMappedList;
import eu.algites.lib.common.set.AIiMultiMappedSet;
import eu.algites.lib.data.dataobject.AIaDataObjectField;
import eu.algites.lib.data.dataobject.AIaDataObjectListKeyDefinition;
import eu.algites.lib.data.dataobject.AIiDataObject;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.testng.Assert;
import org.testng.annotations.Test;

/** Regression for incremental SDO configuration independent of generator schemas. */
public final class AItcSdoPropertyPathAssignmentTest {
    public enum Tech implements AIiEnumItem<String> {
        JVM("java"), PY("python");
        private final String code;
        Tech(String aCode) { code = aCode; }
        @Override public String code() { return code; }
    }

    public interface Directory extends AIiDataObject {
        @AIaDataObjectField(dataFieldName="path") String getPath();
        @AIaDataObjectField Integer getMaxDepth();
        @AIaDataObjectField Boolean getRequired();
    }
    @AIaSmartDataObjectImplementationBinding(readContracts={Directory.class})
    public static class DirectorySdo extends AIcTypedSmartDataObject implements Directory {
        @Override public String getPath() { return (String) get_RawField("Path"); }
        @Override public Integer getMaxDepth() { return (Integer) get_RawField("MaxDepth"); }
        @Override public Boolean getRequired() { return (Boolean) get_RawField("Required"); }
    }

    public interface Technology extends AIiDataObject {
        @AIaDataObjectField Tech getTechnologyKind();
        @AIaDataObjectField AIiBoundedList<Directory> getBootstrapInputDirectories();
    }
    @AIaSmartDataObjectImplementationBinding(readContracts={Technology.class})
    public static class TechnologySdo extends AIcTypedSmartDataObject implements Technology {
        @Override public Tech getTechnologyKind() { return (Tech) get_RawField("TechnologyKind"); }
        @Override @SuppressWarnings("unchecked")
        public AIiBoundedList<Directory> getBootstrapInputDirectories() {
            return (AIiBoundedList<Directory>) get_OrCreateCollectionField("BootstrapInputDirectories", false);
        }
    }

    public interface Configuration extends AIiDataObject {
        @AIaDataObjectField @AIaDataObjectListKeyDefinition(name="by-kind", fields={"TechnologyKind"})
        AIiMultiMappedSet<Technology> getTechnologyConfigurations();
        @AIaDataObjectField @AIaDataObjectListKeyDefinition(name="by-kind", fields={"TechnologyKind"})
        AIiMultiMappedList<Technology> getTechnologyList();
        @AIaDataObjectField Directory getCommonDirectory();
        @AIaDataObjectField AIiBoundedList<String> getIncludes();
    }
    @AIaSmartDataObjectImplementationBinding(readContracts={Configuration.class})
    public static class ConfigurationSdo extends AIcTypedSmartDataObject implements Configuration {
        @Override @SuppressWarnings("unchecked")
        public AIiMultiMappedSet<Technology> getTechnologyConfigurations() {
            return (AIiMultiMappedSet<Technology>) get_OrCreateCollectionField("TechnologyConfigurations", true);
        }
        @Override @SuppressWarnings("unchecked")
        public AIiMultiMappedList<Technology> getTechnologyList() {
            return (AIiMultiMappedList<Technology>) get_OrCreateCollectionField("TechnologyList", true);
        }
        @Override public Directory getCommonDirectory() { return (Directory) get_RawField("CommonDirectory"); }
        @Override @SuppressWarnings("unchecked")
        public AIiBoundedList<String> getIncludes() {
            return (AIiBoundedList<String>) get_OrCreateCollectionField("Includes", false);
        }
    }

    private AIiSmartDataObjectBindingRegistry registry() {
        return AIcSmartDataObjectBindingRegistry.builder().register(ConfigurationSdo.class)
                .register(TechnologySdo.class).register(DirectorySdo.class).build();
    }

    @Test public void cliReusesPrefixObjectsAndTypedKeys() {
        var binder = new AIcSdoCommandLineBinder(Map.of("V1", ConfigurationSdo.class,
                "V2", ConfigurationSdo.class), registry());
        var root = new ConfigurationSdo();
        binder.bind("V1", root);
        String prefix = "--V1:TechnologyConfigurations[java].BootstrapInputDirectories[0].";
        binder.acceptAll(List.of(prefix + "Path=src/product/java.gen.boot", prefix + "MaxDepth=2",
                prefix + "Required=true", prefix + "Path=path=with=equals",
                "--V1:TechnologyConfigurations[python].BootstrapInputDirectories[0].Path=py",
                "--V2:CommonDirectory.Path=true"));
        Assert.assertSame(binder.get("V1"), root);
        Assert.assertNotSame(binder.get("V2"), root);
        Assert.assertEquals(((ConfigurationSdo) binder.get("V2")).getCommonDirectory().getPath(), "true");
        var items = root.getTechnologyConfigurations();
        Assert.assertEquals(items.size(), 2);
        var java = items.mapByKeyId("by-kind").get(Tech.JVM).get(0);
        var directory = java.getBootstrapInputDirectories().get(0);
        Assert.assertEquals(java.getBootstrapInputDirectories().size(), 1);
        Assert.assertEquals(directory.getPath(), "path=with=equals");
        Assert.assertEquals(directory.getMaxDepth(), Integer.valueOf(2));
        Assert.assertEquals(directory.getRequired(), Boolean.TRUE);
    }

    @Test public void directMapAndFailures() {
        var root = new ConfigurationSdo();
        var assigner = new AIcSdoPropertyPathValueAssigner(registry());
        Map<String, AIiSdoPropertyPathAssignment> commands = new LinkedHashMap<>();
        commands.put("CommonDirectory.Path", new AIcSdoPropertyPathAssignment(root, "a"));
        commands.put("TechnologyList[java].BootstrapInputDirectories[0].Path", new AIcSdoPropertyPathAssignment(root, "b"));
        commands.put("Includes[0]", new AIcSdoPropertyPathAssignment(root, "*.xml"));
        assigner.assign(commands);
        assigner.assign("Includes[0]", new AIcSdoPropertyPathAssignment(root, "*.json"));
        Assert.assertEquals(root.getIncludes(), List.of("*.json"));
        Assert.assertEquals(root.getTechnologyList().get(0).getTechnologyKind(), Tech.JVM);
        for (var entry : Map.of(
                "Includes[2]", "x", "CommonDirectory.path", "x", "CommonDirectory.MaxDepth", "1.5",
                "CommonDirectory.Required", "maybe", "TechnologyConfigurations[JVM].BootstrapInputDirectories[0].Path", "x",
                "TechnologyConfigurations[python].BootstrapInputDirectories[1].Path", "x",
                "TechnologyList[java].TechnologyKind", "python",
                "CommonDirectory..Path", "x", "Includes[-1]", "x").entrySet()) {
            Assert.expectThrows(IllegalArgumentException.class,
                    () -> assigner.assign(entry.getKey(), new AIcSdoPropertyPathAssignment(root, entry.getValue())));
        }
        Assert.assertFalse(root.isRawFieldPresent("TechnologyConfigurations"));
        Assert.assertEquals(root.getTechnologyList().get(0).getTechnologyKind(), Tech.JVM);
        var binder = new AIcSdoCommandLineBinder(Map.of("V1", ConfigurationSdo.class), registry());
        for (String arg : List.of("--V3:Includes[0]=x", "--V1:Includes[2]=x", "--V1:Includes[0]"))
            Assert.expectThrows(IllegalArgumentException.class, () -> binder.accept(arg));
        Assert.assertNull(binder.get("V1"));
    }
}
