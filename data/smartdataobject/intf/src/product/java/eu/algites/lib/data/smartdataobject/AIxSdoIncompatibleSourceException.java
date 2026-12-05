package eu.algites.lib.data.smartdataobject;

/** Source and target have incompatible data-object contracts or fields. */
public class AIxSdoIncompatibleSourceException extends IllegalArgumentException {
    public AIxSdoIncompatibleSourceException(String message) { super(message); }
}
