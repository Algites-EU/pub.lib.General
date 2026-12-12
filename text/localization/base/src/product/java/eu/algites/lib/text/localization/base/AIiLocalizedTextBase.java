package eu.algites.lib.text.localization.base;

/** SDO-independent read contract for LocalizedText. */
public interface AIiLocalizedTextBase {
    default String getResourceKey() { return null; }
    Iterable<? extends AIiLocalizedTextVariantBase> getVariantsList();
}
