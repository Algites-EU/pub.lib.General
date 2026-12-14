package eu.algites.lib.data.dataobject.yamldefs;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** YAML wire representation of a getter or CHOICE alternative. */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
public @interface AIaDataObjectFieldYamlSchema {
    /** @return whether the wire wrapper is omitted */
    boolean embedded() default false;
}
