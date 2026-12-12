package eu.algites.lib.text.localization.base;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;

/** Stateless locale selection, independent of data-object and rendering infrastructure. */
public final class AIsLocalizationUtils {
    private AIsLocalizationUtils() {}

    /** Exact language tag, progressively less specific tags, then neutral (null). */
    public static List<String> localeCandidateCodes(String aLanguage) {
        Set<String> locCodes = new LinkedHashSet<>();
        if (aLanguage != null) {
            String locCode = normalizeLanguage(aLanguage);
            while (locCode != null) {
                locCodes.add(locCode);
                int locSeparator = locCode.lastIndexOf('-');
                locCode = locSeparator < 0 ? null : locCode.substring(0, locSeparator);
            }
        }
        List<String> locResult = new ArrayList<>(locCodes);
        locResult.add(null);
        return locResult;
    }

    /** Normalize spelling without introducing an implicit system locale. */
    public static String normalizeLanguage(String aLanguage) {
        if (aLanguage == null || aLanguage.isBlank()) return null;
        String locCode = aLanguage.trim().replace('_', '-').toLowerCase(Locale.ROOT);
        return "und".equals(locCode) ? null : locCode;
    }

    /** Select the first matching non-null value, including the language-neutral fallback. */
    public static <T> T select(String aLanguage, Function<String, T> aLookup) {
        for (String locCode : localeCandidateCodes(aLanguage)) {
            T locValue = aLookup.apply(locCode);
            if (locValue != null) return locValue;
        }
        return null;
    }

    /** Resolve a localized text without requiring any generated model type. */
    public static String resolveText(AIiLocalizedTextBase aText, String aLanguage) {
        if (aText == null) return null;
        Iterable<? extends AIiLocalizedTextVariantBase> locVariants = aText.getVariantsList();
        if (locVariants == null) return aText.getResourceKey();
        Map<String, String> locTexts = new LinkedHashMap<>();
        for (AIiLocalizedTextVariantBase locVariant : locVariants) {
            if (locVariant == null) continue;
            String locText = locVariant.getText();
            if (locText != null && !locText.isBlank())
                locTexts.putIfAbsent(normalizeLanguage(locVariant.getLanguage()), locText);
        }
        String locSelected = select(aLanguage, locTexts::get);
        return locSelected != null ? locSelected : aText.getResourceKey();
    }
}
