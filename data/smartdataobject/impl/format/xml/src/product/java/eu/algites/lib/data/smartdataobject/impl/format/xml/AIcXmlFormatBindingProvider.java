package eu.algites.lib.data.smartdataobject.impl.format.xml;

import eu.algites.lib.common.techbase.AIsGenericTypeUtils;
import eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema;
import eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectXmlSchema;
import eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind;
import eu.algites.lib.data.dataobject.xmldefs.AInXmlObjectDefinitionKind;
import eu.algites.lib.data.smartdataobject.AIiTypedSmartDataObject;
import eu.algites.lib.data.smartdataobject.AIiVariantSmartDataObject;
import javax.xml.namespace.QName;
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
        QName locNamedType = null;
        Map<String, XmlField> fields = new LinkedHashMap<>();
        for (Class<?> type : AIsSmartDataObjectFormatMetadataUtils.hierarchy(aMetadata.getImplementationClass())) {
            AIaDataObjectXmlSchema declared = type.getDeclaredAnnotation(AIaDataObjectXmlSchema.class);
            if (declared != null) {
                schema = declared;
                if (declared.definitionKind() == AInXmlObjectDefinitionKind.TYPE
                        && !declared.namespaceLocalName().isEmpty())
                    locNamedType = new QName(declared.namespace(), declared.namespaceLocalName());
            }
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
        return Optional.of(new XmlMetadata(namespace, rootName, Map.copyOf(fields),
                schema != null && schema.definitionKind() == AInXmlObjectDefinitionKind.TYPE
                        && !schema.namespaceLocalName().isEmpty() ? new QName(namespace, rootName) : null, locNamedType));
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
                    writeVariant(root, variantWireData(sdo, registry, false), 0, false, registry, new java.util.IdentityHashMap<>());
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
            writeVariant(element, variantWireData(sdo, registry, true), depth, true, registry, active);
        else if (value instanceof eu.algites.lib.data.dataobject.AIiVariantValue locValue)
            writeVariant(element, variantWireData(locValue, registry, false), depth, false, registry, active);
        else if (value instanceof eu.algites.lib.common.scalar.AIiVariantScalar locScalar)
            writeVariant(element, locScalar.toWireValue(), depth, false, registry, active);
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

    private static final String VARIANT_NS = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/data/smartdataobject/impl/format/xml/variant-value_1.xsd";
    private static final String XSI = XMLConstants.W3C_XML_SCHEMA_INSTANCE_NS_URI;
    private static final String XS = XMLConstants.W3C_XML_SCHEMA_NS_URI;

    @SuppressWarnings("unchecked")
    private static eu.algites.lib.data.smartdataobject.AIiVariantSmartDataObject decodeVariant(Element aRoot,
            eu.algites.lib.data.dataobject.AIcdDataObjectSchemaIdentity aIdentity, AIiSmartDataObjectBindingRegistry aRegistry) {
        if (!sameName(aRoot, VARIANT_NS, "variant"))
            throw new IllegalArgumentException("Expected canonical variant XML root");
        Object locValue = AInSmartDataObjectWireFormat.XML.withFormat(() ->
                readVariant(aRoot, 0, variantType(aRoot) == null, aRegistry));
        if (locValue instanceof AIiVariantSmartDataObject locTyped) {
            if (aIdentity != null && (locTyped.getSchemaIdentity() == null ||
                    !AIsSmartDataObjectSchemaBindings.sameIdentity(aIdentity, locTyped.getSchemaIdentity())))
                throw new IllegalArgumentException("Conflicting variant schema identities");
            return locTyped;
        }
        if (!(locValue instanceof Map<?, ?> locMap)) throw new IllegalArgumentException("Expected canonical variant XML root");
        return AInSmartDataObjectWireFormat.XML.withFormat(() -> AIsVariantSmartDataObjects.fromData(aIdentity, (Map<String, ?>) locMap, aRegistry));
    }

    private static AIcSmartDataObject typedDelegate(AIiSmartDataObject aObject) {
        if (aObject instanceof AIiVariantSmartDataObject locVariant)
            return locVariant.getTypedObject() instanceof AIcSmartDataObject locTyped ? locTyped : null;
        return aObject instanceof AIiTypedSmartDataObject && aObject instanceof AIcSmartDataObject locTyped ? locTyped : null;
    }

    private static QName concreteXmlType(AIiSmartDataObject aObject, AIiSmartDataObjectBindingRegistry aRegistry) {
        var locTyped = typedDelegate(aObject);
        if (locTyped == null) return null;
        var locBinding = aRegistry.getBinding(locTyped.getClass());
        if (locBinding == null) return null;
        var locMetadata = locBinding.getMetadata().getFormatBinding(AInTextFormatType.XML.code(), PROVIDER_ID).orElse(null);
        return locMetadata instanceof XmlMetadata locXml ? locXml.typeName() : null;
    }

    /** Select only explicitly registered named XML types, never Java class names. */
    private static AIiSmartDataObjectBinding resolveXmlType(QName aType, AIiSmartDataObjectBindingRegistry aRegistry) {
        AIiSmartDataObjectBinding locResult = null;
        for (var locBinding : aRegistry.getBindings()) {
            var locMetadata = locBinding.getMetadata().getFormatBinding(AInTextFormatType.XML.code(), PROVIDER_ID).orElse(null);
            if (locMetadata instanceof XmlMetadata locXml && aType.equals(locXml.typeName())
                    && AIiTypedSmartDataObject.class.isAssignableFrom(locBinding.getImplementationClass())) {
                if (locResult != null) throw new IllegalArgumentException("Ambiguous XML type binding: " + aType);
                locResult = locBinding;
            }
        }
        return locResult;
    }

    private static Object variantWireData(Object aValue, AIiSmartDataObjectBindingRegistry aRegistry, boolean aDeclaredObject) {
        return AInSmartDataObjectWireFormat.XML.withFormat(() -> AIsSmartDataObjectDataTree.toVariantWireData(
                aValue, aRegistry, aObject -> concreteXmlType(aObject, aRegistry) != null, aDeclaredObject));
    }

    /** Declare a QName-valued xsi:type, including the namespace used solely in its value. */
    private static void variantType(Element aElement, String aNamespace, String aPrefix, String aLocalName) {
        aElement.setAttributeNS(XMLConstants.XMLNS_ATTRIBUTE_NS_URI, "xmlns:" + aPrefix, aNamespace);
        aElement.setAttributeNS(XSI, "xsi:type", aPrefix + ":" + aLocalName);
    }

    private static void writeVariant(Element aElement, Object aValue, int aDepth, boolean aDeclaredObject,
            AIiSmartDataObjectBindingRegistry aRegistry, java.util.IdentityHashMap<Object, Boolean> aActive) {
        if (aDepth > 128) throw new IllegalArgumentException("Variant XML nesting limit exceeded");
        if (!aDeclaredObject && aValue instanceof AIiSmartDataObject locObject) {
            QName locType = concreteXmlType(locObject, aRegistry);
            var locBinding = resolveXmlType(locType, aRegistry);
            var locTyped = typedDelegate(locObject);
            if (locBinding == null || locBinding.getImplementationClass() != locTyped.getClass())
                throw new IllegalArgumentException("XML type does not identify its registered implementation: " + locType);
            if (locType.getNamespaceURI().isEmpty()) {
                aElement.setAttributeNS(XMLConstants.XMLNS_ATTRIBUTE_NS_URI, "xmlns", "");
                aElement.setAttributeNS(XSI, "xsi:type", locType.getLocalPart());
            } else variantType(aElement, locType.getNamespaceURI(), "vt", locType.getLocalPart());
            encode(locTyped, aElement, aRegistry, aActive, aDepth);
        } else if (aValue instanceof Map<?, ?> locMap) {
            // An open object field already has an object complex type in its business XSD.
            // A named xsi:type cannot override an unrelated anonymous complex type.
            if (!aDeclaredObject) variantType(aElement, VARIANT_NS, "av", "VariantObject");
            for (var locEntry : locMap.entrySet()) {
                var locField = aElement.getOwnerDocument().createElementNS(VARIANT_NS, "av:field");
                locField.setAttribute("name", (String) locEntry.getKey());
                aElement.appendChild(locField);
                var locValue = aElement.getOwnerDocument().createElementNS(VARIANT_NS, "av:value");
                locField.appendChild(locValue);
                writeVariant(locValue, locEntry.getValue(), aDepth + 1, false, aRegistry, aActive);
            }
        } else if (aDeclaredObject) {
            throw new IllegalArgumentException("Expected variant XML object");
        } else if (aValue instanceof List<?> locList) {
            variantType(aElement, VARIANT_NS, "av", "VariantArray");
            for (var locEntry : locList) {
                var locItem = aElement.getOwnerDocument().createElementNS(VARIANT_NS, "av:item");
                aElement.appendChild(locItem);
                writeVariant(locItem, locEntry, aDepth + 1, false, aRegistry, aActive);
            }
        } else if (aValue == null) {
            aElement.setAttributeNS(XSI, "xsi:nil", "true");
        } else {
            String locType;
            String locText = aValue.toString();
            if (aValue instanceof String) locType = "string";
            else if (aValue instanceof Boolean) locType = "boolean";
            else if (aValue instanceof Float || aValue instanceof Double || aValue instanceof java.math.BigDecimal) {
                locType = "decimal";
                locText = new java.math.BigDecimal(locText).toPlainString();
            } else if (aValue instanceof Number) locType = "integer";
            else throw new IllegalArgumentException("Unsupported variant XML value");
            variantType(aElement, XS, "xs", locType);
            aElement.setTextContent(locText);
        }
    }

    private static List<Element> variantChildren(Element aElement) {
        List<Element> locChildren = new ArrayList<>();
        for (int locIndex = 0; locIndex < aElement.getChildNodes().getLength(); locIndex++)
            if (aElement.getChildNodes().item(locIndex) instanceof Element locChild) locChildren.add(locChild);
        return locChildren;
    }

    private static boolean variantHasText(Element aElement) {
        for (int locIndex = 0; locIndex < aElement.getChildNodes().getLength(); locIndex++) {
            Node locChild = aElement.getChildNodes().item(locIndex);
            if ((locChild.getNodeType() == Node.TEXT_NODE || locChild.getNodeType() == Node.CDATA_SECTION_NODE)
                    && !locChild.getNodeValue().trim().isEmpty()) return true;
        }
        return false;
    }

    private static javax.xml.namespace.QName variantType(Element aElement) {
        String locType = aElement.getAttributeNS(XSI, "type").trim();
        if (locType.isEmpty()) return null;
        int locColon = locType.indexOf(':');
        String locPrefix = locColon < 0 ? null : locType.substring(0, locColon);
        String locLocal = locType.substring(locColon + 1);
        String locNamespace = aElement.lookupNamespaceURI(locPrefix);
        if (locLocal.isEmpty() || locLocal.contains(":") || (locPrefix != null && (locPrefix.isEmpty() || locNamespace == null)))
            throw new IllegalArgumentException("Invalid variant XML xsi:type QName: " + locType);
        return new javax.xml.namespace.QName(locNamespace == null ? "" : locNamespace, locLocal);
    }

    private static void validateVariantAttributes(Element aElement, boolean aField) {
        for (int locIndex = 0; locIndex < aElement.getAttributes().getLength(); locIndex++) {
            Node locAttribute = aElement.getAttributes().item(locIndex);
            String locNamespace = locAttribute.getNamespaceURI();
            if (XMLConstants.XMLNS_ATTRIBUTE_NS_URI.equals(locNamespace)) continue;
            if (aField && locNamespace == null && "name".equals(locAttribute.getNodeName())) continue;
            if (!aField && XSI.equals(locNamespace) && List.of("type", "nil", "schemaLocation", "noNamespaceSchemaLocation").contains(locAttribute.getLocalName())) continue;
            throw new IllegalArgumentException("Unexpected variant XML attribute: " + locAttribute.getNodeName());
        }
    }

    private static boolean variantBoolean(String aText) {
        return switch (aText.trim()) {
            case "true", "1" -> true;
            case "false", "0" -> false;
            default -> throw new IllegalArgumentException("Invalid variant XML boolean: " + aText);
        };
    }

    private static boolean variantObjectContract(Class<?> aContract) {
        return aContract == eu.algites.lib.data.dataobject.AIiVariantDataObject.class ||
                aContract == eu.algites.lib.data.smartdataobject.AIiVariantSmartDataObject.class;
    }

    private static Object readVariant(Element aElement, int aDepth, boolean aDeclaredObject,
            AIiSmartDataObjectBindingRegistry aRegistry) {
        if (aDepth > 128) throw new IllegalArgumentException("Variant XML nesting limit exceeded");
        var locType = variantType(aElement);
        if (aElement.hasAttributeNS(XSI, "type") && locType == null)
            throw new IllegalArgumentException("Empty variant XML xsi:type");
        if (locType != null && !(XS.equals(locType.getNamespaceURI())
                && List.of("string", "integer", "decimal", "boolean").contains(locType.getLocalPart()))
                && !(VARIANT_NS.equals(locType.getNamespaceURI())
                && List.of("VariantObject", "VariantArray").contains(locType.getLocalPart())))
        {
            var locBinding = aDeclaredObject ? null : resolveXmlType(locType, aRegistry);
            if (locBinding == null) throw new IllegalArgumentException("Unknown or incompatible variant XML xsi:type: " + locType);
            if (aElement.hasAttributeNS(XSI, "nil") && variantBoolean(aElement.getAttributeNS(XSI, "nil"))) {
                validateVariantAttributes(aElement, false);
                if (!variantChildren(aElement).isEmpty() || !aElement.getTextContent().isEmpty())
                    throw new IllegalArgumentException("Nilled variant XML value has content");
                return null;
            }
            var locObject = AIsSmartDataObjectFactory.fromBindingData(locBinding, decode(aElement, locBinding, aRegistry, aDepth), aRegistry);
            if (!(locObject instanceof AIiTypedSmartDataObject locTyped) || !locTyped.is_DeeplyByEffectiveValuesValid())
                throw new IllegalArgumentException("Invalid typed variant XML value: " + locType);
            return AIsVariantSmartDataObjects.create(null, locTyped, null);
        }
        validateVariantAttributes(aElement, false);
        List<Element> locChildren = variantChildren(aElement);
        if (aElement.hasAttributeNS(XSI, "nil") && variantBoolean(aElement.getAttributeNS(XSI, "nil"))) {
            if (!locChildren.isEmpty() || !aElement.getTextContent().isEmpty())
                throw new IllegalArgumentException("Nilled variant XML value has content");
            return null;
        }
        boolean locObject = (locType == null && aDeclaredObject) ||
                new javax.xml.namespace.QName(VARIANT_NS, "VariantObject").equals(locType);
        if (aDeclaredObject && !locObject) throw new IllegalArgumentException("Expected variant XML object");
        if (locObject) {
            if (variantHasText(aElement)) throw new IllegalArgumentException("Unexpected variant XML object text");
            Map<String,Object> locResult = new LinkedHashMap<>();
            for (Element locChild : locChildren) {
                validateVariantAttributes(locChild, true);
                List<Element> locValues = variantChildren(locChild);
                if (!sameName(locChild, VARIANT_NS, "field") || !locChild.hasAttribute("name")
                        || locValues.size() != 1 || !sameName(locValues.get(0), VARIANT_NS, "value") || variantHasText(locChild))
                    throw new IllegalArgumentException("Invalid variant XML field");
                String locName = locChild.getAttribute("name");
                if (locResult.containsKey(locName)) throw new IllegalArgumentException("Duplicate variant XML field");
                locResult.put(locName, readVariant(locValues.get(0), aDepth + 1, false, aRegistry));
            }
            return locResult;
        }
        if (new javax.xml.namespace.QName(VARIANT_NS, "VariantArray").equals(locType)) {
            if (variantHasText(aElement)) throw new IllegalArgumentException("Unexpected variant XML array text");
            List<Object> locResult = new ArrayList<>();
            for (Element locChild : locChildren) {
                if (!sameName(locChild, VARIANT_NS, "item")) throw new IllegalArgumentException("Invalid variant XML item");
                locResult.add(readVariant(locChild, aDepth + 1, false, aRegistry));
            }
            return locResult;
        }
        if (locType == null || !XS.equals(locType.getNamespaceURI()))
            throw new IllegalArgumentException("Unknown variant XML xsi:type: " + locType);
        if (!locChildren.isEmpty()) throw new IllegalArgumentException("Variant scalar contains elements");
        String locText = aElement.getTextContent();
        return switch (locType.getLocalPart()) {
            case "string" -> locText;
            case "boolean" -> variantBoolean(locText);
            case "integer" -> {
                if (!locText.trim().matches("[+-]?[0-9]+")) throw new IllegalArgumentException("Invalid variant XML integer");
                yield new java.math.BigInteger(locText.trim());
            }
            case "decimal" -> {
                if (!locText.trim().matches("[+-]?(?:[0-9]+(?:[.][0-9]*)?|[.][0-9]+)"))
                    throw new IllegalArgumentException("Invalid variant XML decimal");
                yield new java.math.BigDecimal(locText.trim());
            }
            default -> throw new IllegalArgumentException("Unknown variant XML xsi:type: " + locType);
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
                Class<?> childContract = nestedContract(field.getEffectiveReturnType());
                String nil = childElement.getAttributeNS(XSI, "nil");
                if (variantObjectContract(childContract) || variantScalar(field.getEffectiveReturnType())) {
                    values.add(readVariant(childElement, depth + 1, variantObjectContract(childContract), registry));
                } else if ("true".equals(nil) || "1".equals(nil)) {
                    values.add(null);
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
                if (variantObjectContract(locType) || variantScalar(locField.getter().getGenericReturnType()))
                    locValue = readVariant(locElement, aDepth + 1, variantObjectContract(locType), aRegistry);
                else if ("true".equals(locNil) || "1".equals(locNil)) locValue = null;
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
        return AIsGenericTypeUtils.findClass(type, eu.algites.lib.data.dataobject.AIiDataObject.class::isAssignableFrom);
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
    public record XmlMetadata(String namespace, String rootName, Map<String, XmlField> fields, QName typeName, QName declaredTypeName)
            implements AIiSmartDataObjectFormatBindingMetadata {
        /** Compatibility constructor for metadata without a named XML type. */
        public XmlMetadata(String aNamespace, String aRootName, Map<String, XmlField> aFields) {
            this(aNamespace, aRootName, aFields, null, null);
        }
        /** Compatibility constructor for directly declared named types. */
        public XmlMetadata(String aNamespace, String aRootName, Map<String, XmlField> aFields, QName aTypeName) {
            this(aNamespace, aRootName, aFields, aTypeName, aTypeName);
        }
        /** {@inheritDoc} */
        @Override public String getFormatId() { return AInTextFormatType.XML.code(); }
        /** {@inheritDoc} */
        @Override public String getProviderId() { return PROVIDER_ID; }
    }
}
