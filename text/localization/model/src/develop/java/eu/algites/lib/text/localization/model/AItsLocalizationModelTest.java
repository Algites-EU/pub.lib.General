package eu.algites.lib.text.localization.model;

import eu.algites.lib.text.localization.base.AIiLocalizedTextBase;
import eu.algites.lib.text.localization.base.AIsLocalizationUtils;
import eu.algites.lib.text.localization.model.impl.AIcgdLocalizedText_1;
import eu.algites.lib.text.localization.model.impl.AIcgdLocalizedTextVariant_1;
import org.testng.annotations.Test;
import static org.testng.Assert.*;

public class AItsLocalizationModelTest {
    @Test
    public void generatedModelAndReadOnlyProjection() {
        AIcgdLocalizedText_1 locModel = new AIcgdLocalizedText_1();
        AIcgdLocalizedTextVariant_1 locVariant = new AIcgdLocalizedTextVariant_1();
        locVariant.setLanguage("cs_CZ");
        locVariant.setText("exact");
        locModel.getVariantsList().add(locVariant);
        for (AIiLocalizedTextBase locObject : new AIiLocalizedTextBase[]{locModel, locModel.getReadOnlyProxy()}) {
            assertEquals(AIsLocalizationUtils.resolveText(locObject, "cs-CZ"), "exact");
            assertNull(AIsLocalizationUtils.resolveText(locObject, "en"));
        }
    }

    @Test
    public void resourceKeyAndBusinessValue() {
        var locModel = new AIcgdLocalizedText_1();
        locModel.setResourceKey("message.key");
        assertEquals(locModel.getReadOnlyProxy().getResourceKey(), "message.key");
        assertEquals(AIsLocalizationUtils.resolveText(locModel, "cs"), "message.key");
        var locText = AIcLocalizedText.fromValue(java.util.Map.of(
            "ResourceKey", "message.key", "Variants", java.util.List.of(
                java.util.Map.of("Text", "Default"),
                java.util.Map.of("Language", "cs", "Text", "Česky"))));
        assertEquals(locText.fallback(), "Default");
        assertEquals(AIsLocalizationUtils.resolveText(locText, "cs-CZ"), "Česky");
    }
}
