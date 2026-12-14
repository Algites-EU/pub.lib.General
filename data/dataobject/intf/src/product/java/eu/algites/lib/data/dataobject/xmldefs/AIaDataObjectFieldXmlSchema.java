package eu.algites.lib.data.dataobject.xmldefs;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind;

/**
 * XML Schema wire representation metadata for a getter on an XMLDEFS interface.
 * Common field semantics belong exclusively to AIaDataObjectField on the common contract.
 * @author linhart1
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
public @interface AIaDataObjectFieldXmlSchema {
    /** @return whether the XML wrapper is omitted */
    boolean embedded() default false;
    /** @return XML QName namespace URI */
    String namespace() default "";
    /** @return XML QName local name */
    String namespaceLocalName() default "";
    /** @return ELEMENT or ATTRIBUTE representation */
    /** @return local name of wrapped collection items, or empty for unwrapped fields */
    String collectionItemElementName() default "";
    /** @return namespace URI of wrapped collection items (empty means unqualified) */
    String collectionItemElementNamespace() default "";
    AInXmlValueKind valueKind() default AInXmlValueKind.ELEMENT;
}
