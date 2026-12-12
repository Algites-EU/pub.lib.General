package eu.algites.lib.text.localization.model;

import java.util.ArrayList;
import java.util.List;
import eu.algites.lib.text.localization.base.AIsLocalizationUtils;

/** Immutable business value for localized text, independent of mutable SDO state. */
public record AIcLocalizedText(String text, String resourceKey, List<AIiLocalizedTextVariant> variants) implements AIiLocalizedText {
    public AIcLocalizedText {
        variants = variants == null ? List.of() : List.copyOf(variants);
        if (text != null && text.isEmpty()) throw new IllegalArgumentException("text must not be empty");
        if (resourceKey != null && resourceKey.isEmpty()) throw new IllegalArgumentException("resource key must not be empty");
        if (text == null && resourceKey == null && variants.isEmpty()) throw new IllegalArgumentException("localized text requires a variant or resource key");
    }
    public AIcLocalizedText(String aText, String aResourceKey) { this(aText, aResourceKey, List.of()); }
    public AIcLocalizedText(String aText) { this(aText, null); }
    @Override public String getResourceKey() { return resourceKey; }
    @Override public List<AIiLocalizedTextVariant> getVariantsList() {
        var locResult = new ArrayList<AIiLocalizedTextVariant>();
        if (text != null) locResult.add(new Variant(null, text));
        locResult.addAll(variants);
        return List.copyOf(locResult);
    }
    /** Read canonical wire data; legacy shorthand remains accepted by programmatic callers. */
    public static AIcLocalizedText fromValue(Object aValue) {
        if (aValue == null) return null;
        if (aValue instanceof AIcLocalizedText locText) return locText;
        if (aValue instanceof String locText) return new AIcLocalizedText(locText);
        if (!(aValue instanceof java.util.Map<?, ?> locMap)) throw new IllegalArgumentException("Expected localized text mapping");
        var locVariants = new ArrayList<AIiLocalizedTextVariant>();
        if (locMap.get("Variants") instanceof List<?> locItems) {
            for (Object locItem : locItems) {
                if (!(locItem instanceof java.util.Map<?, ?> locVariant)) throw new IllegalArgumentException("Expected variant mapping");
                locVariants.add(new Variant((String) locVariant.get("Language"), (String) locVariant.get("Text")));
            }
        }
        String locText = (String) locMap.get("Text");
        for (var locIterator = locVariants.iterator(); locText == null && locIterator.hasNext();) {
            var locVariant = locIterator.next();
            if (locVariant.getLanguage() == null) { locText = locVariant.getText(); locIterator.remove(); }
        }
        return new AIcLocalizedText(locText, (String) locMap.get("ResourceKey"), locVariants);
    }
    public String fallback() { return AIsLocalizationUtils.resolveText(this, null); }
    public record Variant(String language, String text) implements AIiLocalizedTextVariant {
        public Variant { if (text == null || text.isEmpty()) throw new IllegalArgumentException("variant text is required"); }
        @Override public String getLanguage() { return language; }
        @Override public String getText() { return text; }
    }
}
