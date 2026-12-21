package eu.algites.lib.naming.convention;

import eu.algites.lib.diagnostic.catalog.AIcdDiagnosticInformation;

/** Invalid naming input; retains the structured occurrence and the original cause. */
public final class AIcNamingException extends IllegalArgumentException {
    private final AIcdDiagnosticInformation diagnostic;
    AIcNamingException(AIcdDiagnosticInformation aDiagnostic, Throwable aCause) {
        super(AIsNamingDiagnostics.text(aDiagnostic), aCause);
        diagnostic = aDiagnostic;
    }
    public AIcdDiagnosticInformation getDiagnostic() { return diagnostic; }
}
