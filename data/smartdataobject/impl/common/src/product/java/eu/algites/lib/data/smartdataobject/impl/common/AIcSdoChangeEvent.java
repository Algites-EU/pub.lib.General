package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.data.smartdataobject.AIcdSdoChangePath;
import eu.algites.lib.data.smartdataobject.AIiSdoChangeEvent;
import eu.algites.lib.data.smartdataobject.AIiSmartDataObject;
import java.util.Objects;

/** Internal immutable event shared across both notification phases and graph paths. */
public final class AIcSdoChangeEvent implements AIiSdoChangeEvent {
    private final AIiSmartDataObject origin;
    private final String field;
    private final boolean beforePresent;
    private final boolean afterPresent;
    private final Object previous;
    private final Object proposed;
    private final AIcdSdoChangePath path;

    /** Constructs an originating field notification. */
    public AIcSdoChangeEvent(AIiSmartDataObject aOrigin, String aField,
            boolean aBeforePresent, Object aPrevious, boolean aAfterPresent, Object aProposed) {
        this(aOrigin, aField, aBeforePresent, aPrevious, aAfterPresent, aProposed,
                new AIcdSdoChangePath(aOrigin, aField, null));
    }

    private AIcSdoChangeEvent(AIiSmartDataObject aOrigin, String aField,
            boolean aBeforePresent, Object aPrevious, boolean aAfterPresent, Object aProposed,
            AIcdSdoChangePath aPath) {
        origin = Objects.requireNonNull(aOrigin, "origin");
        field = Objects.requireNonNull(aField, "field");
        beforePresent = aBeforePresent;
        previous = aPrevious;
        afterPresent = aAfterPresent;
        proposed = aProposed;
        path = Objects.requireNonNull(aPath, "path");
    }

    /** Propagates through one parent edge, preventing cycles by owner identity. */
    public AIcSdoChangeEvent prepend(Object aParent, Object aSegment) {
        var next = path.prepend(aParent, aSegment);
        return next == null ? null : new AIcSdoChangeEvent(
                origin, field, beforePresent, previous, afterPresent, proposed, next);
    }

    @Override public AIiSmartDataObject getOrigin() { return origin; }
    @Override public AIcdSdoChangePath getPath() { return path; }
    @Override public String getFieldName() { return field; }
    @Override public boolean wasPresent() { return beforePresent; }
    @Override public boolean willBePresent() { return afterPresent; }
    @Override public Object getOldValue() { return previous; }
    @Override public Object getNewValue() { return proposed; }
}
