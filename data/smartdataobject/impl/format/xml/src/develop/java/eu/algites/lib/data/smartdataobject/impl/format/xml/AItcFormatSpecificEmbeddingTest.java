package eu.algites.lib.data.smartdataobject.impl.format.xml;

import eu.algites.lib.common.list.AIiBoundedList;
import eu.algites.lib.data.dataobject.*;
import eu.algites.lib.data.dataobject.jsondefs.AIaDataObjectFieldJsonSchema;
import eu.algites.lib.data.dataobject.yamldefs.AIaDataObjectFieldYamlSchema;
import eu.algites.lib.data.dataobject.xmldefs.*;
import eu.algites.lib.data.smartdataobject.impl.common.*;
import eu.algites.lib.data.smartdataobject.impl.format.json.AIcJsonFormatBindingProvider;
import eu.algites.lib.data.smartdataobject.impl.format.yaml.AIcYamlFormatBindingProvider;
import org.testng.annotations.Test;
import org.testng.Assert;
import java.util.List;
import java.util.Map;

/** Format-specific wrappers must not change logical data names or CHOICE ordering. */
public final class AItcFormatSpecificEmbeddingTest {
    sealed interface Content extends AIiDataObject permits Text, Name { }
    @AIaDataObjectFieldXmlSchema(embedded=true)
    @AIaDataObjectFieldJsonSchema(embedded=true)
    @AIaDataObjectFieldYamlSchema(embedded=true)
    record Text(String value) implements Content {
        @AIaDataObjectField(dataFieldName="Text", order=0, presence=AInFieldPresenceKind.REQUIRED, allowsNull=false)
        public String getText() { return value; }
    }
    record Name(String value) implements Content {
        @AIaDataObjectFieldXmlSchema(namespaceLocalName="Name")
        @AIaDataObjectField(dataFieldName="Name", order=0, presence=AInFieldPresenceKind.REQUIRED, allowsNull=false)
        public String getName() { return value; }
    }
    @AIaDataObjectXmlSchema(namespaceLocalName="Message")
    interface Message extends AIiDataObject {
        @AIaDataObjectField(dataFieldName="Language")
        @AIaDataObjectFieldXmlSchema(namespaceLocalName="Language", valueKind=AInXmlValueKind.ATTRIBUTE)
        String getLanguage();
        @AIaDataObjectField(dataFieldName="Content")
        @AIaDataObjectFieldXmlSchema(embedded=true)
        AIiBoundedList<Content> getContent();
    }
    @AIaSmartDataObjectImplementationBinding(readContracts={Message.class})
    public static class MessageSDO extends AIcTypedSmartDataObject implements Message {
        public String getLanguage() { return (String)get_RawField("Language"); }
        @SuppressWarnings("unchecked")
        public AIiBoundedList<Content> getContent() { return (AIiBoundedList<Content>)get_RawField("Content"); }
    }
    interface Selection extends AIiDataObject {
        @AIaDataObjectField(dataFieldName="SelectedContent")
        @AIaDataObjectFieldJsonSchema(embedded=true)
        Content getSelection();
    }
    @AIaSmartDataObjectImplementationBinding(readContracts={Selection.class})
    public static class SelectionSDO extends AIcTypedSmartDataObject implements Selection {
        public Content getSelection() { return (Content)get_RawField("Selection"); }
    }

    @Test public void mixedContentRoundtrip() {
        var locRegistry = AIcSmartDataObjectBindingRegistry.builder().register(MessageSDO.class).build();
        var locXml = new AIcXmlFormatBindingProvider();
        var locJson = new AIcJsonFormatBindingProvider();
        var locYaml = new AIcYamlFormatBindingProvider();
        String locText = "<Message Language=\"en\">Hello <Name>John</Name>.</Message>";
        var locMessage = (Message)locXml.createUnmarshaller().unmarshal(locText, Message.class, locRegistry);
        Assert.assertEquals(locMessage.getContent(), List.of(new Text("Hello "), new Name("John"), new Text(".")));
        Assert.assertEquals(locXml.createMarshaller().marshal((MessageSDO)locMessage, locRegistry), locText);
        for (var locProvider : List.of(locJson, locYaml)) {
            var locWire = locProvider.createMarshaller().marshal((MessageSDO)locMessage, locRegistry);
            var locRestored = (Message)locProvider.createUnmarshaller().unmarshal(locWire, Message.class, locRegistry);
            Assert.assertEquals(locRestored.getContent(), locMessage.getContent());
        }
    }

    @Test public void independentJsonAndYamlPlacement() {
        var locRegistry = AIcSmartDataObjectBindingRegistry.builder().register(SelectionSDO.class).build();
        var locValue = (SelectionSDO)AIsSmartDataObjectFactory.fromData(Selection.class, Map.of("Name", "John"), locRegistry);
        Assert.assertEquals(locValue.getSelection(), new Name("John"));
        Assert.assertEquals(AIsSmartDataObjectDataTree.toData(locValue, locRegistry), Map.of("Name", "John"));
        Assert.assertEquals(AInSmartDataObjectWireFormat.YAML.withFormat(() ->
                AIsSmartDataObjectDataTree.toData(locValue, locRegistry)), Map.of("SelectedContent", Map.of("Name", "John")));
    }
}
