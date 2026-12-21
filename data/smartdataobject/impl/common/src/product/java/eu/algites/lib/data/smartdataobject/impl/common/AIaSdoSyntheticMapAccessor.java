package eu.algites.lib.data.smartdataobject.impl.common;

import java.lang.annotation.*;

/** Runtime role of a generated, non-persisted map entry accessor. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface AIaSdoSyntheticMapAccessor {
    enum Role { KEY, VALUE }
    Role value();
}
