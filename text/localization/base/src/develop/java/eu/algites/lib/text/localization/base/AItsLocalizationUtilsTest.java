package eu.algites.lib.text.localization.base;

import java.util.List;
import org.testng.annotations.Test;
import static org.testng.Assert.*;

public class AItsLocalizationUtilsTest {
    private record Variant(String getLanguage, String getText) implements AIiLocalizedTextVariantBase {}

    @Test
    public void fallbackWithoutSdo() {
        AIiLocalizedTextBase locText = () -> List.of(new Variant("zh-Hant-TW", "exact"),
                new Variant("zh-Hant", "script"), new Variant("zh", "language"),
                new Variant("en", "  "), new Variant(null, "neutral"));
        assertEquals(AIsLocalizationUtils.resolveText(locText, "ZH_hant_tw"), "exact");
        assertEquals(AIsLocalizationUtils.resolveText(locText, "zh-Hant-HK"), "script");
        assertEquals(AIsLocalizationUtils.resolveText(locText, "zh-CN"), "language");
        assertEquals(AIsLocalizationUtils.resolveText(locText, "en"), "neutral");
        assertEquals(AIsLocalizationUtils.resolveText(locText, null), "neutral");
        assertNull(AIsLocalizationUtils.resolveText(null, "en"));
    }
}
