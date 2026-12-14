package eu.algites.lib.data.smartdataobject.impl.format.xml;

import eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema;
import eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectXmlSchema;
import eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind;
import eu.algites.lib.data.smartdataobject.AIiSmartDataObject;
import eu.algites.lib.data.smartdataobject.impl.common.*;
import eu.algites.lib.text.format.AInTextFormatType;
import java.io.StringReader;
import java.io.StringWriter;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

/**
 * XML format binding provider for the independent common SmartDataObject runtime.
 * Namespaced attributes and elements are resolved exclusively from XMLDEFS
 * annotations; XML-specific markers and static nested implementation maps are
 * not required.
 *
 * @author linhart1
 */
public final class AIcXmlFormatBindingProvider implements AIiSmartDataObjectFormatBindingProvider {
    /** Stable built-in provider identifier. */
    public static final String PROVIDER_ID = "algites-xml";

    /** {@inheritDoc} */
    @Override public String getFormatId() { return AInTextFormatType.XML.code(); }
    /** {@inheritDoc} */
    @Override public String getProviderId() { return PROVIDER_ID; }

    /** {@inheritDoc} */
    @Override public Optional<? extends AIiSmartDataObjectFormatBindingMetadata> resolveMetadata(
            AIiSmartDataObjectMetadata aMetadata) {
        AIaDataObjectXmlSchema schema = null;
        Map<String, XmlField> fields = new LinkedHashMap<>();
        for (Class<?> type : AIsSmartDataObjectFormatMetadataUtils.hierarchy(aMetadata.getImplementationClass())) {
            AIaDataObjectXmlSchema declared = type.getDeclaredAnnotation(AIaDataObjectXmlSchema.class);
            if (declared != null) schema = declared;
            for (Method getter : type.getDeclaredMethods()) {
                AIaDataObjectFieldXmlSchema field = getter.getDeclaredAnnotation(AIaDataObjectFieldXmlSchema.class);
                if (field != null && getter.getParameterCount() == 0 && getter.getName().startsWith("get") && getter.getName().length() > 3)
                    fields.put(getter.getName().substring(3), new XmlField(field.namespace(),
                            field.namespaceLocalName(), field.valueKind() == AInXmlValueKind.ATTRIBUTE,
                            field.collectionItemElementName(), field.collectionItemElementNamespace()));
            }
        }
        if (schema == null && fields.isEmpty()) return Optional.empty();
        String rootName = schema == null || schema.namespaceLocalName().isEmpty()
                ? aMetadata.getImplementationClass().getSimpleName() : schema.namespaceLocalName();
        String namespace = schema == null ? "" : schema.namespace();
        return Optional.of(new XmlMetadata(namespace, rootName, Map.copyOf(fields)));
    }

    /** {@inheritDoc} */
    @Override public AIiSmartDataObjectMarshaller createMarshaller() {
        return (object, registry) -> {
            try {
                if (!(object instanceof AIcSmartDataObject sdo))
                    throw new IllegalArgumentException("Not an independent common SDO instance");
                var binding = registry.getBinding(sdo.getClass());
                Document document = builder().newDocumentBuilder().newDocument();
                Element root;
                if (sdo instanceof eu.algites.lib.data.dataobject.AIiVariantDataObject) {
                    root = document.createElementNS(VARIANT_NS, "av:variant");
                    writeVariant(root, AInSmartDataObjectWireFormat.XML.withFormat(() -> AIsSmartDataObjectDataTree.toVariantData(sdo, registry)), 0);
                } else {
                    if (binding == null) throw new IllegalArgumentException("Unregistered root SDO: " + sdo.getClass());
                    XmlMetadata xml = metadata(binding);
                    root = document.createElementNS(emptyAsNull(xml.namespace()), xml.rootName());
                    encode(sdo, root, registry, new java.util.IdentityHashMap<>(), 0);
                }
                document.appendChild(root);
                TransformerFactory factory = TransformerFactory.newInstance();
                factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
                factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
                factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_STYLESHEET, "");
                var transformer = factory.newTransformer();
                transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "yes");
                StringWriter out = new StringWriter();
                transformer.transform(new DOMSource(document), new StreamResult(out));
                return out.toString();
            } catch (IllegalArgumentException error) { throw error; }
            catch (Exception error) { throw new IllegalArgumentException("Cannot marshal XML SmartDataObject", error); }
        };
    }

    private static void encode(AIcSmartDataObject sdo, Element element,
            AIiSmartDataObjectBindingRegistry registry, java.util.IdentityHashMap<Object, Boolean> active, int depth) {
        if (depth > 128 || active.put(sdo, Boolean.TRUE) != null)
            throw new IllegalArgumentException("XML object cycle or nesting limit exceeded");
        try {
            var binding = registry.getBinding(sdo.getClass());
            if (binding == null) throw new IllegalArgumentException("Unregistered nested SDO: " + sdo.getClass());
            var xml = metadata(binding);
            Map<String,Object> raw = sdo.getRawValues();
            for (var field : binding.getMetadata().getFields()) {
                if (!raw.containsKey(field.getSemanticFieldName())) continue;
                XmlField descriptor = xml.fields().get(field.getSemanticFieldName());
                String namespace = descriptor == null ? "" : descriptor.namespace();
                String localName = descriptor == null || descriptor.localName().isEmpty()
                        ? field.getDataFieldName() : descriptor.localName();
                Object value = raw.get(field.getSemanticFieldName());
                if (field.isEmbedded(eu.algites.lib.data.smartdataobject.impl.common.AInSmartDataObjectWireFormat.XML)) {
                    if (value == null) continue;
                    if (eu.algites.lib.data.smartdataobject.impl.common.AIsSmartDataObjectChoice.choiceContract(value) != null) {
                        encodeChoice(value, element, registry, active, depth + 1); continue;
                    }
                    if (value instanceof java.util.Collection<?> locItems && locItems.stream().allMatch(aItem ->
                            eu.algites.lib.data.smartdataobject.impl.common.AIsSmartDataObjectChoice.choiceContract(aItem) != null)) {
                        for (Object locItem : locItems) encodeChoice(locItem, element, registry, active, depth + 1);
                        continue;
                    }
                }
                if (descriptor != null && descriptor.attribute()) {
                    if (value instanceof eu.algites.lib.data.dataobject.AIiVariantValue || value instanceof eu.algites.lib.common.scalar.AIiVariantScalar) throw new IllegalArgumentException("Variant scalars require XML elements");
                    if (value != null) element.setAttributeNS(emptyAsNull(namespace), localName, lexicalValue(value));
                    continue;
                }
                if (value instanceof Iterable<?> items) {
                    Element locParent = element;
                    if (descriptor != null && !field.isEmbedded(eu.algites.lib.data.smartdataobject.impl.common.AInSmartDataObjectWireFormat.XML) && !descriptor.collectionItemElementName().isEmpty()) {
                        locParent = element.getOwnerDocument().createElementNS(emptyAsNull(namespace), localName);
                        element.appendChild(locParent);
                        namespace = descriptor.collectionItemElementNamespace();
                        localName = descriptor.collectionItemElementName();
                    }
                    for (Object child : items) append(locParent, namespace, localName, child, registry, active, depth + 1);
                } else append(element, namespace, localName, value, registry, active, depth + 1);
            }
        } finally { active.remove(sdo); }
    }

    private static void append(Element owner, String namespace, String localName, Object value,
            AIiSmartDataObjectBindingRegistry registry, java.util.IdentityHashMap<Object, Boolean> active, int depth) {
        Document document = owner.getOwnerDocument();
        Element element = document.createElementNS(emptyAsNull(namespace), localName);
        owner.appendChild(element);
        if (value instanceof AIcSmartDataObject sdo && value instanceof eu.algites.lib.data.dataobject.AIiVariantDataObject)
            writeVariant(element, AInSmartDataObjectWireFormat.XML.withFormat(() -> AIsSmartDataObjectDataTree.toVariantData(sdo, registry)), depth);
        else if (value instanceof eu.algites.lib.data.dataobject.AIiVariantValue locValue)
            writeVariant(element, AInSmartDataObjectWireFormat.XML.withFormat(() -> AIsSmartDataObjectDataTree.toVariantValueData(locValue, registry)), depth);
        else if (value instanceof eu.algites.lib.common.scalar.AIiVariantScalar locScalar)
            writeVariant(element, locScalar.toWireValue(), depth);
        else if (eu.algites.lib.data.smartdataobject.impl.common.AIsSmartDataObjectChoice.choiceContract(value) != null) encodeChoice(value, element, registry, active, depth);
        else if (value instanceof AIcSmartDataObject sdo) encode(sdo, element, registry, active, depth);
        else if (value != null) element.setTextContent(lexicalValue(value));
        else element.setAttributeNS(XMLConstants.W3C_XML_SCHEMA_INSTANCE_NS_URI, "xsi:nil", "true");
    }

    private static void encodeChoice(Object aValue, Element aParent, AIiSmartDataObjectBindingRegistry aRegistry,
            java.util.IdentityHashMap<Object, Boolean> aActive, int aDepth) {
        if (aDepth > 128 || aActive.put(aValue, Boolean.TRUE) != null)
            throw new IllegalArgumentException("XML CHOICE cycle or nesting limit exceeded");
        try {
            if (eu.algites.lib.data.smartdataobject.impl.common.AInSmartDataObjectWireFormat.XML.isEmbedded(aValue.getClass())) {
                var locField = eu.algites.lib.data.smartdataobject.impl.common.AIsSmartDataObjectChoice.transparentField(aValue.getClass());
                Object locValue = eu.algites.lib.data.smartdataobject.impl.common.AIsSmartDataObjectChoice.read(locField, aValue);
                if (locValue == null) throw new IllegalArgumentException("Null XML text CHOICE");
                aParent.appendChild(aParent.getOwnerDocument().createTextNode(lexicalValue(locValue)));
                return;
            }
            for (var locField : eu.algites.lib.data.smartdataobject.impl.common.AIsSmartDataObjectChoice.fields(aValue.getClass())) {
                Object locValue = eu.algites.lib.data.smartdataobject.impl.common.AIsSmartDataObjectChoice.read(locField, aValue);
                if (locValue == null && locField.definition().presence() != eu.algites.lib.data.dataobject.AInFieldPresenceKind.REQUIRED) continue;
                var locWire = locField.getter().getAnnotation(AIaDataObjectFieldXmlSchema.class);
                if (locWire == null) throw new IllegalArgumentException("Missing XML CHOICE branch binding");
                String locName = locWire.namespaceLocalName().isEmpty() ? locField.definition().dataFieldName() : locWire.namespaceLocalName();
                if (locValue instanceof Iterable<?> locItems)
                    for (Object locItem : locItems) append(aParent, locWire.namespace(), locName, locItem, aRegistry, aActive, aDepth + 1);
                else append(aParent, locWire.namespace(), locName, locValue, aRegistry, aActive, aDepth + 1);
            }
        } finally { aActive.remove(aValue); }
    }

    /**
     * Converts one XML scalar to its stable external lexical representation.
     * Serializable enums must provide an explicit code, never the mutable Java constant name.
     *
     * @param aValue scalar field value
     * @return XML lexical representation
     * @throws IllegalArgumentException for non-serializable enum implementations
     */
    private static String lexicalValue(Object aValue) {
        if (aValue instanceof eu.algites.lib.common.enums.AIiEnumItem<?> locItem)
            return String.valueOf(locItem.code());
        if (aValue instanceof Enum<?> locEnum)
            throw new IllegalArgumentException("XML enum must implement AIiEnumItem: "
                    + locEnum.getDeclaringClass().getName());
        return String.valueOf(aValue);
    }

    /** {@inheritDoc} */
    @Override public AIiSmartDataObjectUnmarshaller createUnmarshaller() {
        return AIiSmartDataObjectUnmarshaller.withDynamicSchemaHandling((text, contract, registry) -> {
            if (text == null || text.length() > 8_000_000 || text.contains("<!DOCTYPE") || text.contains("<!ENTITY"))
                throw new IllegalArgumentException("Invalid or unsafe XML input");
            try {
                var document = builder().newDocumentBuilder().parse(new InputSource(new StringReader(text)));
                if (contract == eu.algites.lib.data.dataobject.AIiVariantDataObject.class ||
                        contract == eu.algites.lib.data.smartdataobject.AIiVariantSmartDataObject.class)
                    return decodeVariant(document.getDocumentElement(), null, registry);
                var binding = registry.resolveBinding(contract, null, null);
                XmlMetadata xml = metadata(binding);
                Element element = document.getDocumentElement();
                if (!sameName(element, xml.namespace(), xml.rootName()))
                    throw new IllegalArgumentException("Unexpected XML root QName: " + element.getTagName());
                Object sdo = eu.algites.lib.data.smartdataobject.impl.common.AInSmartDataObjectWireFormat.XML.withFormat(() -> AIsSmartDataObjectFactory.fromBindingData(binding,
                        decode(element, binding, registry, 0), registry));
                return (AIiSmartDataObject) sdo;
            } catch (IllegalArgumentException error) { throw error; }
            catch (Exception error) { throw new IllegalArgumentException("Cannot unmarshal XML SmartDataObject", error); }
        }, (text, identity, registry) -> {
            if (text == null || text.length() > 8_000_000 || text.contains("<!DOCTYPE") || text.contains("<!ENTITY"))
                throw new IllegalArgumentException("Invalid or unsafe XML input");
            try {
                var document = builder().newDocumentBuilder().parse(new InputSource(new StringReader(text)));
                return decodeVariant(document.getDocumentElement(), identity, registry);
            } catch (IllegalArgumentException error) { throw error; }
            catch (Exception error) { throw new IllegalArgumentException("Cannot unmarshal XML variant", error); }
        });
    }

    private static final String VARIANT_NS = "urn:algites:variant-sdo:1";

    @SuppressWarnings("unchecked")
    private static eu.algites.lib.data.smartdataobject.AIiVariantSmartDataObject decodeVariant(Element aRoot,
            eu.algites.lib.data.dataobject.AIcdDataObjectSchemaIdentity aIdentity, AIiSmartDataObjectBindingRegistry aRegistry) {
        if (!sameName(aRoot, VARIANT_NS, "variant") || !(readVariant(aRoot, 0) instanceof Map<?, ?> locMap))
            throw new IllegalArgumentException("Expected canonical variant XML root");
        return AInSmartDataObjectWireFormat.XML.withFormat(() -> AIsVariantSmartDataObjects.fromData(aIdentity, (Map<String, ?>) locMap, aRegistry));
    }

    private static void writeVariant(Element aElement, Object aValue, int aDepth) {
        if (aDepth > 128) throw new IllegalArgumentException("Variant XML nesting limit exceeded");
        String locKind;
        if (aValue instanceof Map<?, ?> locMap) {
            locKind = "object";
            for (var locEntry : locMap.entrySet()) {
                var locField = aElement.getOwnerDocument().createElementNS(VARIANT_NS, "av:field");
                locField.setAttribute("name", (String) locEntry.getKey());
                aElement.appendChild(locField);
                writeVariant(locField, locEntry.getValue(), aDepth + 1);
            }
        } else if (aValue instanceof List<?> locList) {
            locKind = "array";
            for (var locEntry : locList) {
                var locItem = aElement.getOwnerDocument().createElementNS(VARIANT_NS, "av:item");
                aElement.appendChild(locItem);
                writeVariant(locItem, locEntry, aDepth + 1);
            }
        } else if (aValue == null) locKind = "null";
        else {
            if (aValue instanceof String) locKind = "string";
            else if (aValue instanceof Boolean) locKind = "boolean";
            else if (aValue instanceof Float || aValue instanceof Double || aValue instanceof java.math.BigDecimal) locKind = "decimal";
            else if (aValue instanceof Number) locKind = "integer";
            else throw new IllegalArgumentException("Unsupported variant XML value");
            aElement.setTextContent(aValue.toString());
        }
        aElement.setAttributeNS(VARIANT_NS, "av:kind", locKind);
    }

    private static Object readVariant(Element aElement, int aDepth) {
        if (aDepth > 128) throw new IllegalArgumentException("Variant XML nesting limit exceeded");
        String locKind = aElement.getAttributeNS(VARIANT_NS, "kind");
        List<Element> locChildren = new ArrayList<>();
        for (int i = 0; i < aElement.getChildNodes().getLength(); i++)
            if (aElement.getChildNodes().item(i) instanceof Element locChild) locChildren.add(locChild);
        if (locKind.equals("object")) {
            Map<String,Object> locResult = new LinkedHashMap<>();
            for (Element locChild : locChildren) {
                if (!sameName(locChild, VARIANT_NS, "field") || !locChild.hasAttribute("name"))
                    throw new IllegalArgumentException("Invalid variant XML field");
                String locName = locChild.getAttribute("name");
                if (locResult.containsKey(locName)) throw new IllegalArgumentException("Duplicate variant XML field");
                locResult.put(locName, readVariant(locChild, aDepth + 1));
            }
            return locResult;
        }
        if (locKind.equals("array")) {
            List<Object> locResult = new ArrayList<>();
            for (Element locChild : locChildren) {
                if (!sameName(locChild, VARIANT_NS, "item")) throw new IllegalArgumentException("Invalid variant XML item");
                locResult.add(readVariant(locChild, aDepth + 1));
            }
            return locResult;
        }
        if (!locChildren.isEmpty()) throw new IllegalArgumentException("Variant scalar contains elements");
        String locText = aElement.getTextContent();
        return switch (locKind) {
            case "null" -> null;
            case "string" -> locText;
            case "boolean" -> {
                if (!locText.equals("true") && !locText.equals("false")) throw new IllegalArgumentException("Invalid variant XML boolean");
                yield Boolean.valueOf(locText);
            }
            case "integer" -> new java.math.BigInteger(locText);
            case "decimal" -> new java.math.BigDecimal(locText);
            default -> throw new IllegalArgumentException("Unknown variant XML kind: " + locKind);
        };
    }

    private static Map<String,Object> decode(Element element, AIiSmartDataObjectBinding binding,
            AIiSmartDataObjectBindingRegistry registry, int depth) {
        if (depth > 128) throw new IllegalArgumentException("XML nesting limit exceeded");
        XmlMetadata xml = metadata(binding);
        Map<String,Object> result = new LinkedHashMap<>();
        for (var field : binding.getMetadata().getFields()) {
            XmlField descriptor = xml.fields().get(field.getSemanticFieldName());
            String namespace = descriptor == null ? "" : descriptor.namespace();
            String name = descriptor == null || descriptor.localName().isEmpty()
                    ? field.getDataFieldName() : descriptor.localName();
            if (descriptor != null && descriptor.attribute()) {
                if (element.hasAttributeNS(emptyAsNull(namespace), name))
                    result.put(field.getDataFieldName(), element.getAttributeNS(emptyAsNull(namespace), name));
                continue;
            }
            Class<?> locChoice = nestedContract(field.getEffectiveReturnType());
            if (locChoice != null && !eu.algites.lib.data.smartdataobject.impl.common.AIsSmartDataObjectChoice.variants(locChoice).isEmpty()
                    && field.isEmbedded(eu.algites.lib.data.smartdataobject.impl.common.AInSmartDataObjectWireFormat.XML)) {
                boolean locRepeated = java.util.Collection.class.isAssignableFrom(field.getEffectiveGetter().getReturnType());
                Object locDecoded = decodeChoice(element, locChoice, locRepeated, binding, field, registry, depth);
                if (locRepeated) {
                    if (!((List<?>) locDecoded).isEmpty()) result.put(field.getDataFieldName(), locDecoded);
                } else if (locDecoded instanceof Map<?,?> locMap) {
                    for (var locEntry : locMap.entrySet()) {
                        String locKey = (String) locEntry.getKey();
                        if (result.containsKey(locKey)) throw new IllegalArgumentException("Colliding XML CHOICE field");
                        result.put(locKey, locEntry.getValue());
                    }
                } else if (locDecoded != null) throw new IllegalArgumentException("Scalar embedded XML CHOICE requires collection or wrapper");
                continue;
            }
            List<Object> values = new ArrayList<>();
            Element locWrapper = null;
            boolean locWrapped = descriptor != null && !field.isEmbedded(eu.algites.lib.data.smartdataobject.impl.common.AInSmartDataObjectWireFormat.XML) && !descriptor.collectionItemElementName().isEmpty();
            if (locWrapped) {
                NodeList locNodes = element.getChildNodes();
                for (int locIndex = 0; locIndex < locNodes.getLength(); locIndex++) {
                    if (locNodes.item(locIndex) instanceof Element locChild && sameName(locChild, namespace, name)) {
                        if (locWrapper != null) throw new IllegalArgumentException("Repeated XML collection wrapper: " + name);
                        locWrapper = locChild;
                    }
                }
                if (locWrapper == null) continue;
                String locNil = locWrapper.getAttributeNS(XMLConstants.W3C_XML_SCHEMA_INSTANCE_NS_URI, "nil");
                if ("true".equals(locNil) || "1".equals(locNil)) { result.put(field.getDataFieldName(), null); continue; }
                namespace = descriptor.collectionItemElementNamespace();
                name = descriptor.collectionItemElementName();
            }
            NodeList nodes = (locWrapped ? locWrapper : element).getChildNodes();
            for (int i = 0; i < nodes.getLength(); i++) {
                Node child = nodes.item(i);
                if (!(child instanceof Element childElement)) continue;
                if (!sameName(childElement, namespace, name)) {
                    if (locWrapped) throw new IllegalArgumentException("Unexpected XML collection item: " + childElement.getTagName());
                    continue;
                }
                String nil = childElement.getAttributeNS(XMLConstants.W3C_XML_SCHEMA_INSTANCE_NS_URI, "nil");
                if ("true".equals(nil) || "1".equals(nil)) { values.add(null); continue; }
                Class<?> childContract = nestedContract(field.getEffectiveReturnType());
                if (childContract == eu.algites.lib.data.dataobject.AIiVariantDataObject.class ||
                        childContract == eu.algites.lib.data.smartdataobject.AIiVariantSmartDataObject.class ||
                        variantScalar(field.getEffectiveReturnType())) {
                    values.add(readVariant(childElement, depth + 1));
                } else if (childContract != null && !eu.algites.lib.data.smartdataobject.impl.common.AIsSmartDataObjectChoice.variants(childContract).isEmpty()) {
                    values.add(decodeChoice(childElement, childContract, false, binding, field, registry, depth));
                } else if (childContract != null) {
                    @SuppressWarnings("unchecked")
                    Class<? extends eu.algites.lib.data.dataobject.AIiDataObject> cast =
                            (Class<? extends eu.algites.lib.data.dataobject.AIiDataObject>)childContract;
                    var nestedBinding = registry.resolveBinding(cast, binding, field.getSemanticFieldName());
                    values.add(decode(childElement, nestedBinding, registry, depth + 1));
                } else values.add(childElement.getTextContent());
            }
            if (values.isEmpty() && !locWrapped) continue;
            if (java.util.Collection.class.isAssignableFrom(field.getEffectiveGetter().getReturnType()))
                result.put(field.getDataFieldName(), values);
            else if (values.size() == 1) result.put(field.getDataFieldName(), values.get(0));
            else throw new IllegalArgumentException("Repeated XML element for scalar field: " + name);
        }
        return result;
    }

    private static Object decodeChoice(Element aParent, Class<?> aContract, boolean aRepeated,
            AIiSmartDataObjectBinding aBinding, eu.algites.lib.data.smartdataobject.impl.common.AIiSmartDataObjectFieldMetadata aField,
            AIiSmartDataObjectBindingRegistry aRegistry, int aDepth) {
        if (aDepth > 128) throw new IllegalArgumentException("XML CHOICE nesting limit exceeded");
        var locFields = new LinkedHashMap<javax.xml.namespace.QName, eu.algites.lib.data.smartdataobject.impl.common.AIsSmartDataObjectChoice.VariantField>();
        boolean locText = false;
        for (var locVariant : eu.algites.lib.data.smartdataobject.impl.common.AIsSmartDataObjectChoice.variants(aContract)) {
            if (eu.algites.lib.data.smartdataobject.impl.common.AInSmartDataObjectWireFormat.XML.isEmbedded(locVariant)) {
                eu.algites.lib.data.smartdataobject.impl.common.AIsSmartDataObjectChoice.transparentField(locVariant);
                if (locText) throw new IllegalArgumentException("Ambiguous XML text CHOICE");
                locText = true; continue;
            }
            for (var locField : eu.algites.lib.data.smartdataobject.impl.common.AIsSmartDataObjectChoice.fields(locVariant)) {
                var locWire = locField.getter().getAnnotation(AIaDataObjectFieldXmlSchema.class);
                if (locWire == null) continue;
                var locQName = new javax.xml.namespace.QName(locWire.namespace(), locWire.namespaceLocalName().isEmpty() ? locField.definition().dataFieldName() : locWire.namespaceLocalName());
                var locBefore = locFields.putIfAbsent(locQName, locField);
                if (locBefore != null && (!locBefore.definition().dataFieldName().equals(locField.definition().dataFieldName())
                        || !locBefore.getter().getGenericReturnType().equals(locField.getter().getGenericReturnType())))
                    throw new IllegalArgumentException("Ambiguous XML CHOICE QName: " + locQName);
            }
        }
        List<Object> locItems = new ArrayList<>();
        for (int i = 0; i < aParent.getChildNodes().getLength(); i++) {
            Node locNode = aParent.getChildNodes().item(i);
            if (locNode instanceof Element locElement) {
                var locField = locFields.get(new javax.xml.namespace.QName(locElement.getNamespaceURI() == null ? "" : locElement.getNamespaceURI(),
                        locElement.getLocalName() == null ? locElement.getNodeName() : locElement.getLocalName()));
                if (locField == null) continue;
                var locType = nestedContract(locField.getter().getGenericReturnType());
                Object locValue;
                String locNil = locElement.getAttributeNS(XMLConstants.W3C_XML_SCHEMA_INSTANCE_NS_URI, "nil");
                if ("true".equals(locNil) || "1".equals(locNil)) locValue = null;
                else if (locType != null) {
                    var locNested = aRegistry.resolveBinding(locType.asSubclass(eu.algites.lib.data.dataobject.AIiDataObject.class), aBinding, aField.getSemanticFieldName());
                    locValue = decode(locElement, locNested, aRegistry, aDepth + 1);
                } else locValue = locElement.getTextContent();
                var locMap = new LinkedHashMap<String,Object>();
                locMap.put(locField.definition().dataFieldName(), java.util.Collection.class.isAssignableFrom(locField.getter().getReturnType())
                        ? new ArrayList<>(java.util.Collections.singletonList(locValue)) : locValue);
                locItems.add(locMap);
            } else if (locText && (locNode.getNodeType() == Node.TEXT_NODE || locNode.getNodeType() == Node.CDATA_SECTION_NODE)
                    && !locNode.getNodeValue().isEmpty()) locItems.add(locNode.getNodeValue());
        }
        if (aRepeated) return locItems;
        if (locItems.isEmpty()) return null;
        if (locItems.size() == 1) return locItems.get(0);
        Map<String,Object> locResult = new LinkedHashMap<>();
        for (Object locItem : locItems) {
            if (!(locItem instanceof Map<?,?> locMap)) throw new IllegalArgumentException("Multiple non-repeated XML CHOICE particles");
            for (var locEntry : locMap.entrySet()) {
                String locName = (String) locEntry.getKey();
                if (locResult.containsKey(locName)) {
                    if (!(locResult.get(locName) instanceof List<?> locOld) || !(locEntry.getValue() instanceof List<?> locNew))
                        throw new IllegalArgumentException("Repeated XML CHOICE field");
                    List<Object> locMerged = new ArrayList<>(locOld);
                    locMerged.addAll(locNew); locResult.put(locName, locMerged);
                } else locResult.put(locName, locEntry.getValue());
            }
        }
        return locResult;
    }

    private static boolean variantScalar(java.lang.reflect.Type aType) {
        if (aType == eu.algites.lib.data.dataobject.AIiVariantValue.class || aType == eu.algites.lib.common.scalar.AIiVariantScalar.class) return true;
        if (aType instanceof java.lang.reflect.ParameterizedType locType)
            return java.util.Arrays.stream(locType.getActualTypeArguments()).anyMatch(AIcXmlFormatBindingProvider::variantScalar);
        if (aType instanceof java.lang.reflect.WildcardType locType)
            return java.util.Arrays.stream(locType.getUpperBounds()).anyMatch(AIcXmlFormatBindingProvider::variantScalar);
        return false;
    }

    private static Class<?> nestedContract(java.lang.reflect.Type type) {
        if (type instanceof Class<?> cls)
            return eu.algites.lib.data.dataobject.AIiDataObject.class.isAssignableFrom(cls) ? cls : null;
        if (type instanceof java.lang.reflect.ParameterizedType parameterized) {
            for (var arg : parameterized.getActualTypeArguments()) {
                Class<?> result = nestedContract(arg);
                if (result != null) return result;
            }
        }
        if (type instanceof java.lang.reflect.WildcardType wildcard) {
            for (var bound : wildcard.getUpperBounds()) {
                Class<?> result = nestedContract(bound);
                if (result != null) return result;
            }
        }
        return null;
    }

    private static boolean sameName(Element element, String namespace, String localName) {
        return (element.getNamespaceURI() == null ? "" : element.getNamespaceURI()).equals(namespace)
                && (element.getLocalName() == null ? element.getNodeName() : element.getLocalName()).equals(localName);
    }
    private static String emptyAsNull(String namespace) { return namespace.isEmpty() ? null : namespace; }

    private static DocumentBuilderFactory builder() throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        return factory;
    }

    private static XmlMetadata metadata(AIiSmartDataObjectBinding binding) {
        return binding.getMetadata().getFormatBinding(AInTextFormatType.XML.code(), PROVIDER_ID)
                .map(XmlMetadata.class::cast).orElseThrow(() ->
                    new IllegalArgumentException("Missing XML binding metadata for " + binding.getImplementationClass()));
    }

    /** Immutable XML field QName and node-kind metadata. */
    public record XmlField(String namespace, String localName, boolean attribute, String collectionItemElementName, String collectionItemElementNamespace) { }

    /** Immutable XML class and field binding metadata. */
    public record XmlMetadata(String namespace, String rootName, Map<String, XmlField> fields)
            implements AIiSmartDataObjectFormatBindingMetadata {
        /** {@inheritDoc} */
        @Override public String getFormatId() { return AInTextFormatType.XML.code(); }
        /** {@inheritDoc} */
        @Override public String getProviderId() { return PROVIDER_ID; }
    }
}
