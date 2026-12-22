package eu.algites.lib.naming.convention;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import java.io.StringReader;
import java.nio.file.Path;

public class AItcChoiceResolutionSchemaTest {
    private static Path schemaPath(String aKind, String aExtension) {
        return Path.of("src", "product", aKind, "eu", "algites", "lib", "naming",
                "convention", "common-naming-conventions_1." + aExtension);
    }

    @DataProvider
    public Object[][] definitionKinds() {
        return new Object[][]{{"jsondefs", "jsondef.schema.json"},
                {"yamldefs", "yamldef.schema.json"}};
    }

    @Test(dataProvider = "definitionKinds")
    public void testChoiceResolutionKindOnlyWithChoice(String aKind, String aExtension) throws Exception {
        var locMapper = new ObjectMapper();
        var locSchema = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012)
                .getSchema(locMapper.readTree(schemaPath(aKind, aExtension).toFile()));
        var locChoice = "\"Choice\":[{\"Ref\":\"a\"},{\"Ref\":\"b\"}]";
        var locSegments = "\"Segments\":[{\"NameFragmentsSegmentReference\":{\"Ref\":\"a\"}}]";
        for (String locContent : new String[]{locChoice, locSegments}) {
            Assert.assertTrue(locSchema.validate(locMapper.readTree(jsonDocument(locContent))).isEmpty());
        }
        for (String locPolicy : new String[]{"unique_match", "first_match"}) {
            var locField = "\"ChoiceResolutionKind\":\"" + locPolicy + "\",";
            Assert.assertTrue(locSchema.validate(locMapper.readTree(jsonDocument(locField + locChoice))).isEmpty());
            Assert.assertFalse(locSchema.validate(locMapper.readTree(jsonDocument(locField + locSegments))).isEmpty());
        }
        Assert.assertFalse(locSchema.validate(locMapper.readTree(jsonDocument(
                "\"ChoiceResolutionKind\":\"unknown\"," + locChoice))).isEmpty());
        Assert.assertFalse(locSchema.validate(locMapper.readTree(jsonDocument(locChoice + "," + locSegments))).isEmpty());
        for (String locInvalid : new String[]{
                locChoice + "," + locSegments + ",\"ChoiceResolutionKind\":\"first_match\"",
                locChoice + ",\"Segments\":[]",
                "\"Choice\":[{\"Ref\":\"a\"}]", "\"Segments\":[]",
                "\"ChoiceResolutionKind\":\"first_match\"", "\"Choice\":{" + locChoice + "}",
                locChoice + ",\"Unexpected\":true", ""}) {
            Assert.assertFalse(locSchema.validate(locMapper.readTree(jsonDocument(locInvalid))).isEmpty());
        }
    }

    private static String jsonDocument(String aContent) {
        return "{\"NameCompositions\":{\"NameComposition\":[{\"NameCompositionId\":\"root\""
                + (aContent.isEmpty() ? "" : "," + aContent) + "}]}}";
    }

    @Test
    public void testXsdChoiceResolutionKindOnlyWithChoice() throws Exception {
        var locDocumentFactory = DocumentBuilderFactory.newInstance();
        locDocumentFactory.setNamespaceAware(true);
        locDocumentFactory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        var locDocument = locDocumentFactory.newDocumentBuilder()
                .parse(schemaPath("xmldefs", "xsd").toFile());
        var locRoot = locDocument.getDocumentElement();
        var locNamespace = locRoot.getAttribute("targetNamespace");
        var locElement = locDocument.createElementNS(XMLConstants.W3C_XML_SCHEMA_NS_URI, "xs:element");
        locElement.setAttribute("name", "TestComposition");
        locElement.setAttribute("type", "tns:NameComposition");
        locRoot.appendChild(locElement);
        var locFactory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
        locFactory.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        locFactory.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        var locSchema = locFactory.newSchema(new DOMSource(locDocument));
        var locChoice = "<Choice><Ref>a</Ref></Choice><Choice><Ref>b</Ref></Choice>";
        var locSegments = "<Segments><NameFragmentsSegmentReference><Ref>a</Ref></NameFragmentsSegmentReference></Segments>";
        Assert.assertTrue(validXml(locSchema, locNamespace, locChoice));
        Assert.assertTrue(validXml(locSchema, locNamespace, locSegments));
        for (String locPolicy : new String[]{"unique_match", "first_match"}) {
            var locField = "<ChoiceResolutionKind>" + locPolicy + "</ChoiceResolutionKind>";
            Assert.assertTrue(validXml(locSchema, locNamespace, locField + locChoice));
            Assert.assertFalse(validXml(locSchema, locNamespace, locField + locSegments));
        }
        Assert.assertFalse(validXml(locSchema, locNamespace, "<ChoiceResolutionKind>unknown</ChoiceResolutionKind>" + locChoice));
        Assert.assertFalse(validXml(locSchema, locNamespace, locSegments + locChoice));
        for (String locInvalid : new String[]{
                locSegments + "<ChoiceResolutionKind>first_match</ChoiceResolutionKind>" + locChoice,
                "<Choice><Ref>a</Ref></Choice>", "<ChoiceResolutionKind>first_match</ChoiceResolutionKind>",
                "<Choice>" + locChoice + "</Choice>", locChoice + "<Unexpected/>", ""}) {
            Assert.assertFalse(validXml(locSchema, locNamespace, locInvalid));
        }
    }

    private static boolean validXml(Schema aSchema, String aNamespace, String aContent) throws Exception {
        var locXml = "<t:TestComposition xmlns:t=\"" + aNamespace + "\" NameCompositionId=\"root\">"
                + aContent + "</t:TestComposition>";
        try {
            aSchema.newValidator().validate(new StreamSource(new StringReader(locXml)));
            return true;
        } catch (SAXException aException) {
            return false;
        }
    }
}
