package eu.algites.lib.data.smartdataobject.impl.format.xml;

import eu.algites.lib.common.enums.AIiEnumItem;
import eu.algites.lib.data.dataobject.AIiDataObject;
import eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectXmlSchema;
import eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema;
import eu.algites.lib.data.smartdataobject.impl.common.AIsSmartDataObjectChoice;
import eu.algites.lib.data.dataobject.xmldefs.AInXmlObjectDefinitionKind;
import eu.algites.lib.data.smartdataobject.AIiSdoStringRenderer;
import eu.algites.lib.data.smartdataobject.AIidVirtualFieldValue;
import eu.algites.lib.data.smartdataobject.AIiSmartDataObject;
import eu.algites.lib.data.smartdataobject.AInSdoFieldValueLoadingMode;
import eu.algites.lib.data.smartdataobject.impl.common.AIcSmartDataObject;
import eu.algites.lib.data.smartdataobject.impl.common.AIsSmartDataObjectFormatMetadataUtils;
import eu.algites.lib.text.format.AIiStandardTextFormatProfile;
import eu.algites.lib.text.format.AIiTextFormatProfile;
import eu.algites.lib.text.format.AInTextOutputObjectReferenceMode;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.lang.reflect.Array;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 * Schema-metadata-aware XML text rendering for annotated independent SDO types.
 * It uses the XML format binding's actual root and field QNames, and never
 * emits diagnostic graph markers. Field visibility is the requested raw or
 * effective snapshot; rendering does not persist any default field values.
 *
 * <p>The existing common field order and XML TYPE/ELEMENT declarations govern
 * serialization. Explicit field order precedes interface declaration order;
 * inherited element contracts select substitution members, and inherited type
 * contracts select polymorphic xsi:type. The result is not a runtime XSD
 * validator; partially populated objects may intentionally be XSD-incomplete.</p>
 */
public final class AIcXmlXsdSdoStringRenderer implements AIiSdoStringRenderer {
    private static final String XSI = XMLConstants.W3C_XML_SCHEMA_INSTANCE_NS_URI;
    private final AIiTextFormatProfile profile;

    /**
     * Binds a renderer to the exact schema-oriented XML text profile.
     * @param aProfile the complete XML_XSD descriptor
     */
    public AIcXmlXsdSdoStringRenderer(AIiTextFormatProfile aProfile) {
        profile = Objects.requireNonNull(aProfile, "profile");
        if (!"xml-xsd-1".equals(profile.getId()) || !"XML".equalsIgnoreCase(profile.getFormatTypeCode()))
            throw new IllegalArgumentException("XSD XML renderer requires xml-xsd-1 profile");
    }

    /** {@inheritDoc} */
    @Override public AIiTextFormatProfile getTextFormatProfile() { return profile; }

    /** {@inheritDoc} */
    @Override public String render(AIiSmartDataObject aObject,
            AInSdoFieldValueLoadingMode aValueMode, AInTextOutputObjectReferenceMode aReferenceMode) {
        Objects.requireNonNull(aObject, "object");
        Objects.requireNonNull(aValueMode, "valueMode");
        Objects.requireNonNull(aReferenceMode, "referenceMode");
        if (aReferenceMode != AInTextOutputObjectReferenceMode.NO_REFERENCES
                || profile instanceof AIiStandardTextFormatProfile standard
                && !standard.isReferenceModeSupported(aReferenceMode))
            throw new IllegalArgumentException("XML_XSD supports NO_REFERENCES only");
        try {
            DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
            dbf.setNamespaceAware(true);
            dbf.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            dbf.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            dbf.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            dbf.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            Document document = dbf.newDocumentBuilder().newDocument();
            metadata(aObject);
            XmlDeclaration rootDeclaration = declaration(aObject.getClass(), AInXmlObjectDefinitionKind.ELEMENT);
            if (rootDeclaration == null) {
                if (declaration(aObject.getClass(), AInXmlObjectDefinitionKind.TYPE) != null)
                    throw new IllegalArgumentException("XML_XSD root requires ELEMENT declaration, not TYPE: "
                            + aObject.getClass().getName());
                throw new IllegalArgumentException("Missing XML root declaration for "
                        + aObject.getClass().getName());
            }
            Element root = element(document, rootDeclaration.schema().namespace(),
                    rootDeclaration.schema().namespaceLocalName());
            document.appendChild(root);
            encode(aObject, root, aValueMode, new IdentityHashMap<>(), new IdentityHashMap<>(), 0);
            TransformerFactory factory = TransformerFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_STYLESHEET, "");
            var transformer = factory.newTransformer();
            transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "yes");
            transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            ByteArrayOutputStream result = new ByteArrayOutputStream();
            transformer.transform(new DOMSource(document), new StreamResult(result));
            return result.toString(StandardCharsets.UTF_8);
        } catch (IllegalArgumentException error) {
            throw error;
        } catch (Exception error) {
            throw new IllegalArgumentException("Unable to render XML_XSD SDO", error);
        }
    }

    private static AIcXmlFormatBindingProvider.XmlMetadata metadata(AIiSmartDataObject node) {
        if (!(node instanceof AIcSmartDataObject concrete))
            throw new IllegalArgumentException("XML_XSD requires an independent concrete SmartDataObject");
        return concrete._getMetadata()
                .getFormatBinding("XML", AIcXmlFormatBindingProvider.PROVIDER_ID)
                .filter(AIcXmlFormatBindingProvider.XmlMetadata.class::isInstance)
                .map(AIcXmlFormatBindingProvider.XmlMetadata.class::cast)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Missing XML schema binding metadata for " + concrete.getClass().getName()));
    }

    private record XmlDeclaration(Class<?> owner, AIaDataObjectXmlSchema schema) { }

    /** Select the most specific existing TYPE or ELEMENT contract in the interface hierarchy. */
    private static XmlDeclaration declaration(Class<?> type, AInXmlObjectDefinitionKind kind) {
        XmlDeclaration selected = null;
        for (Class<?> owner : AIsSmartDataObjectFormatMetadataUtils.hierarchy(type)) {
            AIaDataObjectXmlSchema schema = owner.getDeclaredAnnotation(AIaDataObjectXmlSchema.class);
            if (schema == null || schema.definitionKind() != kind) continue;
            if (selected == null || selected.owner().isAssignableFrom(owner)) {
                selected = new XmlDeclaration(owner, schema);
            } else if (!owner.isAssignableFrom(selected.owner())
                    && (!schema.namespace().equals(selected.schema().namespace())
                    || !schema.namespaceLocalName().equals(selected.schema().namespaceLocalName()))) {
                throw new IllegalArgumentException("Ambiguous XML " + kind + " declarations on " + type.getName());
            }
        }
        return selected;
    }

    private static Class<?> nestedContract(Type type) {
        if (type instanceof Class<?> cls)
            return AIiDataObject.class.isAssignableFrom(cls) ? cls : null;
        if (type instanceof ParameterizedType parameterized) {
            for (Type argument : parameterized.getActualTypeArguments()) {
                Class<?> candidate = nestedContract(argument);
                if (candidate != null) return candidate;
            }
        }
        if (type instanceof WildcardType wildcard) {
            for (Type bound : wildcard.getUpperBounds()) {
                Class<?> candidate = nestedContract(bound);
                if (candidate != null) return candidate;
            }
        }
        return null;
    }

    private static void xsiType(Element element, AIaDataObjectXmlSchema schema) {
        String namespace = schema.namespace();
        name(schema.namespaceLocalName());
        String value = schema.namespaceLocalName();
        if (!namespace.isEmpty()) {
            String prefix = "sdoType";
            int suffix = 0;
            while (element.lookupNamespaceURI(prefix) != null
                    && !namespace.equals(element.lookupNamespaceURI(prefix)))
                prefix = "sdoType" + ++suffix;
            element.setAttributeNS(XMLConstants.XMLNS_ATTRIBUTE_NS_URI, "xmlns:" + prefix, namespace);
            value = prefix + ":" + value;
        }
        element.setAttributeNS(XSI, "xsi:type", value);
    }

    private static Element polymorphicElement(Element child, AIiSmartDataObject nested,
            Class<?> declaredContract) {
        if (declaredContract == null || !declaredContract.isInstance(nested)) return child;
        XmlDeclaration declaredElement = declaration(declaredContract, AInXmlObjectDefinitionKind.ELEMENT);
        if (declaredElement != null) {
            XmlDeclaration actualElement = declaration(nested.getClass(), AInXmlObjectDefinitionKind.ELEMENT);
            if (actualElement != null && actualElement.owner() != declaredElement.owner()
                    && declaredElement.owner().isAssignableFrom(actualElement.owner())) {
                return (Element) child.getOwnerDocument().renameNode(child,
                        actualElement.schema().namespace().isEmpty() ? null : actualElement.schema().namespace(),
                        actualElement.schema().namespaceLocalName());
            }
        }
        XmlDeclaration declaredType = declaration(declaredContract, AInXmlObjectDefinitionKind.TYPE);
        XmlDeclaration actualType = declaration(nested.getClass(), AInXmlObjectDefinitionKind.TYPE);
        if (declaredType != null && actualType != null
                && declaredType.owner().isAssignableFrom(actualType.owner())
                && (!declaredType.schema().namespace().equals(actualType.schema().namespace())
                || !declaredType.schema().namespaceLocalName().equals(actualType.schema().namespaceLocalName())))
            xsiType(child, actualType.schema());
        return child;
    }

    private static void xmlCharacters(String value) {
        value.codePoints().forEach(cp -> {
            if (cp != 9 && cp != 10 && cp != 13 && (cp < 32 || cp > 0xD7FF && cp < 0xE000
                    || cp > 0xFFFD && cp < 0x10000 || cp > 0x10FFFF))
                throw new IllegalArgumentException("Invalid XML 1.0 character in SDO value");
        });
    }

    private static void name(String local) {
        if (local == null || !local.matches("[A-Za-z_][A-Za-z0-9_.-]*"))
            throw new IllegalArgumentException("Invalid or unsupported XML QName local name: " + local);
    }

    private static Element element(Document doc, String namespace, String local) {
        name(local);
        return doc.createElementNS(namespace == null || namespace.isEmpty() ? null : namespace, local);
    }

    private static String scalar(Object value) {
        if (value instanceof AIiEnumItem<?> item) return scalar(item.code());
        if (value instanceof Enum<?>) throw new IllegalArgumentException("XML enum must implement AIiEnumItem");
        if (value instanceof Boolean bool) return bool ? "true" : "false";
        if (value instanceof Float f && !Float.isFinite(f)
                || value instanceof Double d && !Double.isFinite(d))
            throw new IllegalArgumentException("Non-finite XML number");
        if (value == null) throw new IllegalArgumentException("Null XML scalar");
        if (value instanceof CharSequence || value instanceof Character || value instanceof Number
                || value instanceof java.util.UUID || value instanceof java.time.temporal.TemporalAccessor) {
            String text = value.toString();
            xmlCharacters(text);
            return text;
        }
        throw new IllegalArgumentException("Unsupported XML_XSD scalar: " + value.getClass().getName());
    }

    private static void encode(AIiSmartDataObject node, Element target, AInSdoFieldValueLoadingMode mode,
            IdentityHashMap<Object, Boolean> active,
            IdentityHashMap<AIiSmartDataObject, Map<String, AIidVirtualFieldValue>> snapshots,
            int depth) {
        if (depth > 128 || active.put(node, Boolean.TRUE) != null)
            throw new IllegalArgumentException("XML_XSD cycle or nesting limit exceeded");
        try {
            var metadata = metadata(node);
            Map<String, AIidVirtualFieldValue> fields = snapshots.computeIfAbsent(node,
                    unused -> node._toMapping(mode, false));
            for (var field : AIsXmlSdoFieldOrder.fields(((AIcSmartDataObject) node).getClass(),
                    ((AIcSmartDataObject) node)._getMetadata().getFields())) {
                Object entry = fields.get(field.getSemanticFieldName());
                if (entry == null && !fields.containsKey(field.getSemanticFieldName())) continue;
                if (!(entry instanceof AIidVirtualFieldValue rep))
                    throw new IllegalArgumentException("Missing field representation for " + field.getSemanticFieldName());
                Object value = rep.getValueRepresentation();
                var descriptor = metadata.fields().get(field.getSemanticFieldName());
                if (field.isEmbedded(eu.algites.lib.data.smartdataobject.impl.common.AInSmartDataObjectWireFormat.XML)) {
                    if (value == null && field.isEmbedded(eu.algites.lib.data.smartdataobject.impl.common.AInSmartDataObjectWireFormat.XML)) continue;
                    if (AIsSmartDataObjectChoice.choiceContract(value) != null) {
                        encodeChoice(target, value, mode, active, snapshots, depth + 1);
                        continue;
                    }
                    if (value instanceof java.util.Collection<?> items
                            && items.stream().allMatch(item -> AIsSmartDataObjectChoice.choiceContract(item) != null)) {
                        for (Object item : items) encodeChoice(target, item, mode, active, snapshots, depth + 1);
                        continue;
                    }
                }
                String ns = descriptor == null ? "" : descriptor.namespace();
                String local = descriptor == null || descriptor.localName().isEmpty()
                        ? field.getDataFieldName() : descriptor.localName();
                name(local);
                if (descriptor != null && descriptor.attribute()) {
                    if (value == null) throw new IllegalArgumentException("Cannot encode null XML attribute: " + local);
                    if (value instanceof Iterable<?> || value instanceof AIiSmartDataObject)
                        throw new IllegalArgumentException("XML attribute must be scalar: " + local);
                    target.setAttributeNS(ns.isEmpty() ? null : ns, local, scalar(value));
                } else if (value instanceof Iterable<?> items) {
                    Element locParent = target;
                    if (descriptor != null && !field.isEmbedded(eu.algites.lib.data.smartdataobject.impl.common.AInSmartDataObjectWireFormat.XML) && !descriptor.collectionItemElementName().isEmpty()) {
                        locParent = element(target.getOwnerDocument(), ns, local);
                        target.appendChild(locParent);
                        ns = descriptor.collectionItemElementNamespace();
                        local = descriptor.collectionItemElementName();
                    }
                    for (Object item : items) append(locParent, ns, local, item,
                            nestedContract(field.getEffectiveReturnType()), mode, active, snapshots, depth + 1);
                } else if (value != null && value.getClass().isArray()) {
                    for (int i = 0; i < Array.getLength(value); i++)
                        append(target, ns, local, Array.get(value, i),
                                nestedContract(field.getEffectiveReturnType()), mode, active, snapshots, depth + 1);
                } else append(target, ns, local, value, nestedContract(field.getEffectiveReturnType()),
                        mode, active, snapshots, depth + 1);
            }
        } finally {
            active.remove(node);
        }
    }

    /** Serialize the selected record's declared XML fields without a synthetic wrapper. */
    private static void encodeChoice(Element target, Object value,
            AInSdoFieldValueLoadingMode mode, IdentityHashMap<Object, Boolean> active,
            IdentityHashMap<AIiSmartDataObject, Map<String, AIidVirtualFieldValue>> snapshots, int depth) {
        if (depth > 128 || active.put(value, Boolean.TRUE) != null)
            throw new IllegalArgumentException("XML_XSD cycle or nesting limit exceeded");
        try {
            if (eu.algites.lib.data.smartdataobject.impl.common.AInSmartDataObjectWireFormat.XML.isEmbedded(value.getClass())) {
                var locField = AIsSmartDataObjectChoice.transparentField(value.getClass());
                target.appendChild(target.getOwnerDocument().createTextNode(scalar(AIsSmartDataObjectChoice.read(locField, value))));
                return;
            }
            for (var field : AIsSmartDataObjectChoice.fields(value.getClass())) {
                Object item = AIsSmartDataObjectChoice.read(field, value);
                if (item == null && field.definition().presence() != eu.algites.lib.data.dataobject.AInFieldPresenceKind.REQUIRED)
                    continue;
                var wire = field.getter().getAnnotation(AIaDataObjectFieldXmlSchema.class);
                if (wire == null) throw new IllegalArgumentException("Missing XML CHOICE branch binding: "
                        + field.definition().dataFieldName());
                if (item instanceof Iterable<?> values) {
                    for (Object member : values) append(target, wire.namespace(), wire.namespaceLocalName(),
                            member, nestedContract(field.getter().getGenericReturnType()), mode, active, snapshots, depth + 1);
                } else append(target, wire.namespace(), wire.namespaceLocalName(),
                        item, nestedContract(field.getter().getGenericReturnType()), mode, active, snapshots, depth + 1);
            }
        } finally {
            active.remove(value);
        }
    }

    private static void append(Element parent, String namespace, String local, Object value,
            Class<?> declaredContract, AInSdoFieldValueLoadingMode mode, IdentityHashMap<Object, Boolean> active,
            IdentityHashMap<AIiSmartDataObject, Map<String, AIidVirtualFieldValue>> snapshots,
            int depth) {
        Element child = element(parent.getOwnerDocument(), namespace, local);
        parent.appendChild(child);
        if (value == null) child.setAttributeNS(XSI, "xsi:nil", "true");
        else if (AIsSmartDataObjectChoice.choiceContract(value) != null)
            encodeChoice(child, value, mode, active, snapshots, depth);
        else if (value instanceof AIiSmartDataObject sdo) {
            child = polymorphicElement(child, sdo, declaredContract);
            encode(sdo, child, mode, active, snapshots, depth);
        }
        else child.setTextContent(scalar(value));
    }
}
