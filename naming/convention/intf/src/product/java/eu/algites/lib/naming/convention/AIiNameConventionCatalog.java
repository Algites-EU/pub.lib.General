package eu.algites.lib.naming.convention;

import java.util.Map;
import java.util.Set;

/**
 * Catalog of declarative naming conventions and their named compositions.
 *
 * <p>A convention ID (profile) identifies a registered definition. Within a
 * profile, a structural role is a key in StructureNaming that refers to a named
 * composition. A composition expands references, constants, variables and
 * repetitions into complete alternatives. Variable conventions describe lexical
 * patterns and, where declared, conversion styles.
 *
 * <p>Application role bindings are a separate mapping from caller-defined
 * semantic roles to convention IDs. selectedApplicationRole resolves that mapping; its
 * result can be passed as a profile to naming operations. A structural role is
 * not an application role. The selected generated-method profile is another
 * explicit selection, whose StructureNaming keys describe method roles.
 * Naming operations use the supplied profile and structure directly.
 *
 * <p>Serialized catalog documents use named collections in YAML, JSON and XML.
 * The YAML loader indexes these collections into internal maps:
 * <ul>
 * <li>SourceStructureNameConventions/NameConventions/NameConvention: source
 * profiles identified by name; ContainerStructureType describes the container.
 * StructureNaming/Rule maps StructuralRoleId to Value, normally a composition ID.</li>
 * <li>NameCompositions/NameComposition: definitions keyed by NameCompositionId;
 * Segments concatenate parts, Choice selects alternative compositions, and
 * ChoiceResolutionKind controls ambiguity resolution.</li>
 * <li>NameFragments/NameFragment: reusable segment sequences keyed by name.
 * Ref references a fragment or composition; MultiValueContent specifies repetition.</li>
 * <li>VariableConventions/VariableConvention: named lexical patterns and conversion
 * styles referenced by variable segments. Inline NameRegexp is also supported.</li>
 * <li>StandardConventionsFile: optional YAML filename resolved beside the catalog
 * or in shared library resources; its VariableConventions are merged with local ones.</li>
 * <li>Specialized profile families (DataObject, SmartDataObject, common codegen,
 * DefsCodegen, SdoCodegen and generated method conventions) use the same named
 * profile structure. SchemaMetadataNaming maps metadata keys (StructuralRoleId) to literal
 * field names; IndexesStartingFrom and CommonNamingConvention are profile settings.</li>
 * </ul>
 * <p>Application role bindings are supplied programmatically, not by these files.
 * The catalog loader reads YAML; the other schema dialects describe the same model.
 *
 * @author linhart1
 */
public interface AIiNameConventionCatalog {
    /**
     * Lists profiles participating in filename recognition.
     *
     * @return recognized filename convention IDs
     */
    Set<String> names();

    /**
     * Expands the selected structure composition and renders its constants and supplied variables, converting the identifier when a source convention is supplied. Alternatives are ranked by the number of supplied variables used; a tie or no renderable alternative is an error.
     *
     * @param aProfile registered convention ID
     * @param aStructuralRole StructureNaming key within that profile
     * @param aValues variable names mapped to scalar or repeated component values
     * @param aSourceIdentifierConvention source lexical convention for identifier, or null for no conversion
     * @return rendered complete name
     */
    String format(String aProfile, String aStructuralRole, Map<String, AIiNameComponentValue> aValues, String aSourceIdentifierConvention);

    /**
     * Renders a complete structure as format does, with independent lexical conversion for each named variable.
     *
     * @param aProfile registered convention ID
     * @param aStructuralRole StructureNaming key
     * @param aValues supplied component values by variable name
     * @param aSourceConventions source lexical convention IDs by variable name
     * @return rendered complete name
     */
    default String formatWithConventions(String aProfile, String aStructuralRole,
            Map<String, AIiNameComponentValue> aValues, Map<String, String> aSourceConventions) {
        if (aSourceConventions.keySet().stream().anyMatch(name -> !name.equals("identifier")))
            throw AIsNamingDiagnostics.unsupported(AIsNamingDiagnosticIds.UNSUPPORTED_CATALOG_OPERATION, "operation", "formatWithConventions", "implementationType", getClass().getName());
        return format(aProfile, aStructuralRole, aValues, aSourceConventions.get("identifier"));
    }

    /**
     * Inspects the expanded alternatives for the first occurrence of the named variable. All alternatives must agree on its declared lexical convention.
     *
     * @param aProfile registered convention ID
     * @param aStructuralRole StructureNaming key
     * @param aName variable name to inspect
     * @return convention ID, or null for an absent variable or custom regexp
     * @throws IllegalArgumentException if alternatives disagree
     */
    default String variableConvention(String aProfile, String aStructuralRole, String aName) {
        return "identifier".equals(aName) ? identifierConvention(aProfile, aStructuralRole) : null;
    }

    /**
     * Converts a lexical value using the conversion styles declared by the source and target variable conventions.
     *
     * @param aValue source lexical value
     * @param aSource source convention ID
     * @param aTarget target convention ID
     * @return converted value
     */
    default String convertVariableByDeclaredStyle(String aValue, String aSource, String aTarget) {
        return convertIdentifierByDeclaredStyle(aValue, aSource, aTarget);
    }

    /**
     * Expands the specified structure and matches the entire input against its alternatives. Choice resolution follows unique_match or first_match as configured. Extracts named scalar and repeated captures from the selected branch.
     *
     * @param aProfile registered convention ID
     * @param aStructuralRole StructureNaming key
     * @param aName complete input name
     * @return captured components by variable name
     * @throws IllegalArgumentException if no branch matches or selection is ambiguous
     */
    Map<String, AIiNameComponentValue> parse(String aProfile, String aStructuralRole, String aName);

    /**
     * Parses as parse does and additionally reports the requested convention and registered conventions for selected compositions in traversal order. Referenced conventions need not describe the entire input; aliases are reported in lexical order.
     *
     * @param aProfile registered convention ID
     * @param aStructuralRole StructureNaming key
     * @param aName complete input name
     * @return captured components and selected convention IDs
     */
    default AIcdNameParseResult parseWithConventions(String aProfile, String aStructuralRole, String aName) {
        throw AIsNamingDiagnostics.unsupported(AIsNamingDiagnosticIds.UNSUPPORTED_CATALOG_OPERATION,
                "operation", "parseWithConventions", "implementationType", getClass().getName());
    }


    /**
     * Resolves a literal generated method name from a selected method naming profile.
     * Unlike a structural composition identifier, the result is the actual name of
     * the generated accessor. This includes the synthetic map entry getters.
     *
     * @param aStructuralRole non-null generated-method role identifier
     * @return literal method name, or an empty string if no role is selected
     * @throws IllegalArgumentException if the role identifier is invalid
     */
    default String generatedMethodLiteral(String aStructuralRole) {
        return "";
    }

    /**
     * Convert a previously validated identifier between named lexical conventions.
     *
     * @param aValue source identifier lexeme
     * @param aSource source convention ID
     * @param aTarget target convention ID
     * @return identifier with its segments converted using the loaded catalog
     * @throws IllegalArgumentException if a named convention is unknown or lacks a conversion style
     */
    default String convertIdentifierByDeclaredStyle(String aValue, String aSource, String aTarget) {
        throw AIsNamingDiagnostics.unsupported(AIsNamingDiagnosticIds.UNSUPPORTED_CATALOG_OPERATION, "operation", "convertIdentifierByDeclaredStyle", "implementationType", getClass().getName());
    }

    /**
     * Return the identifier convention configured for a structural name role.
     *
     * @param aProfile exact source naming profile
     * @param aStructuralRole exact structural role, such as {@code type_name}
     * @return declared identifier convention, or {@code null} if none is present
     */
    default String identifierConvention(String aProfile, String aStructuralRole) {
        throw AIsNamingDiagnostics.unsupported(AIsNamingDiagnosticIds.UNSUPPORTED_CATALOG_OPERATION, "operation", "identifierConvention", "implementationType", getClass().getName());
    }

    /**
     * Resolves a caller-defined application role through the configured role-to-convention-ID mapping, independently of StructureNaming.
     *
     * @param aApplicationRole application role key
     * @return bound convention ID
     * @throws IllegalArgumentException if the role is not bound
     */
    String selectedApplicationRole(String aApplicationRole);

    /**
     * Returns the selected generated-method naming profile.
     *
     * @return selected profile identifier, or {@code null} when none is selected
     */
    String generatedMethodProfile();

    /**
     * Resolves the structural composition reference configured for a generated method role.
     * This is a composition identifier, not the rendered Java method name. An absent
     * or blank mapping disables the optional accessor; callers must not silently
     * substitute a default method name.
     *
     * @param aStructuralRole generated-method role, for example {@code raw_getter},
     *              {@code raw_presence_checker_method}, or {@code raw_unsetter}
     * @return configured composition identifier, or {@code null} if there is no
     *         selected generated-method profile or the role has no mapping
     */
    String generatedMethodReference(String aStructuralRole);

    /**
     * Expands the composition referenced by the profile structural role and tests the entire input against its alternatives. Applies each Choice resolution strategy: unique_match rejects ambiguity and first_match selects the first matching alternative. Does not extract component values.
     *
     * @param aProfile registered convention ID
     * @param aStructuralRole StructureNaming key within that profile
     * @param aName complete input name to match
     * @return true if a branch is selected, false if none matches
     * @throws IllegalArgumentException for invalid configuration or ambiguous selection
     */
    boolean matches(String aProfile, String aStructuralRole, String aName);

}
