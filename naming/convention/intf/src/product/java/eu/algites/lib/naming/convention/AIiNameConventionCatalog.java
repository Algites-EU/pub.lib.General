package eu.algites.lib.naming.convention;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Catalog of declarative naming conventions used to recognize, decompose and construct names.
 *
 * <table>
 * <caption>Naming terminology</caption>
 * <tr><th>Term</th><th>Definition</th><th>Example</th></tr>
 * <tr><td>Naming profile</td><td>Group of related conventions</td><td>algites</td></tr>
 * <tr><td>Name convention ID</td><td>Identifier of an individual convention</td><td>algites-java-gen-intf-versioned-file-name_1</td></tr>
 * <tr><td>Structural role ID</td><td>Role of the named structure, selecting a composition within the convention</td><td>type_name</td></tr>
 * <tr><td>Name composition ID</td><td>Identifier of a recipe of constants, variables, references, repetitions and alternatives</td><td>interface_name (illustrative)</td></tr>
 * <tr><td>Variable name</td><td>Name of a variable in a composition</td><td>identifier, version</td></tr>
 * <tr><td>Variable convention ID</td><td>Identifier of a lexical pattern and optional conversion style</td><td>upper_camel_case_1</td></tr>
 * <tr><td>Name value</td><td>Concrete complete name</td><td>AIigPerson_1</td></tr>
 * <tr><td>Variable value</td><td>Value captured or supplied for one variable</td><td>Person</td></tr>
 * </table>
 *
 * <p>For example, the type_name role of algites-java-gen-intf-versioned-file-name_1
 * selects a composition that produces AIigPerson_1 from identifier=Person and
 * version=1. Extraction reverses this operation, subject to alternative resolution
 * and lexical conversion. A structural role is a key in the selected convention's
 * StructureNaming rules; it is not the name of a variable or a profile.
 *
 * @author linhart1
 */
public interface AIiNameConventionCatalog {
    /**
     * Creates an independent catalog by applying the supplied catalog to this catalog.
     * Definitions with matching IDs in the same section are replaced in full;
     * other definitions are preserved or added. References are resolved against
     * the combined definitions. Neither input is modified, even on failure.
     * The supplied catalog may contain references to definitions in this catalog.
     * @param aCatalog catalog providing overriding and additional definitions
     * @return a new resolved catalog, independent of both inputs
     * @throws IllegalArgumentException if the combined definitions are invalid
     * @throws UnsupportedOperationException if the implementation cannot apply the supplied catalog
     */
    default AIiNameConventionCatalog createNewCatalogByApplyOf(AIiNameConventionCatalog aCatalog) {
        throw new UnsupportedOperationException("Catalog application is not supported");
    }

    /** @return IDs of all registered name conventions. */
    Set<String> getNameConventionIds();

    /**
     * @param aRequiredStructuralRoleIds roles that must all have nonblank rules in a convention
     * @return matching convention IDs; an empty set of required roles selects all conventions
     */
    default Set<String> getNameConventionIds(Set<String> aRequiredStructuralRoleIds) {
        return getNameConventionIds().stream()
                .filter(aId -> aRequiredStructuralRoleIds.stream().allMatch(aRole -> hasStructuralRole(aId, aRole)))
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * @param aNameConventionId registered convention ID
     * @param aStructuralRoleId key of a StructureNaming rule, for example type_name
     * @return whether the rule has a nonblank value
     * @throws IllegalArgumentException if the convention is unknown
     */
    boolean hasStructuralRole(String aNameConventionId, String aStructuralRoleId);

    /**
     * Resolve the lexical convention of the first occurrence of a variable in each
     * expanded alternative. For example, identifier in a Java type_name composition
     * may use upper_camel_case_1.
     * @param aNameConventionId registered name convention containing the role
     * @param aStructuralRoleId role selecting the composition to inspect
     * @param aVariableName variable declared by a segment of that composition
     * @return lexical convention ID, or null if absent or using a custom regexp
     * @throws IllegalArgumentException for unknown convention/role or conflicting alternatives
     */
    String resolveVariableConventionId(String aNameConventionId, String aStructuralRoleId, String aVariableName);

    /**
     * Convert a previously validated variable value using the declared lexical styles,
     * for example person_address to PersonAddress. This is not a conversion of an
     * entire composite name or between arbitrary regular expressions.
     * @param aVariableValue value in the source lexical convention
     * @param aSourceConventionId source variable convention ID
     * @param aTargetConventionId target variable convention ID
     * @return converted variable value
     * @throws IllegalArgumentException for unsupported or missing conversion styles
     */
    String convertVariableValueBetweenConventions(String aVariableValue, String aSourceConventionId, String aTargetConventionId);

    /**
     * Match the complete input against the selected role's expanded composition
     * and extract its named variable values. For AIigPerson_1 the map may contain
     * identifier=Person and version=1. Repeated variables carry ordered multiple
     * values rather than a concatenated string. Choice resolution follows the
     * declared unique_match or first_match strategy.
     * @param aNameConventionId registered name convention ID
     * @param aStructuralRoleId role selecting the composition, for example type_name
     * @param aNameValue complete input name
     * @return scalar or repeated components keyed by variable name
     * @throws IllegalArgumentException for unknown convention/role, no match or ambiguity
     */
    Map<String, AIiNameComponentValue> extractVariableValues(String aNameConventionId, String aStructuralRoleId, String aNameValue);

    /**
     * Extract variables as above and report the requested convention and registered
     * conventions of selected compositions in traversal order. Referenced conventions
     * need not describe the entire input; aliases are reported in lexical order.
     * @param aNameConventionId registered convention ID
     * @param aStructuralRoleId role selecting the composition
     * @param aNameValue complete input name
     * @return components and selected convention IDs
     * @throws IllegalArgumentException for unknown convention/role, no match or ambiguity
     */
    default AIcdNameParseResult extractVariableValuesWithConventions(String aNameConventionId, String aStructuralRoleId, String aNameValue) {
        throw AIsNamingDiagnostics.unsupported(AIsNamingDiagnosticIds.UNSUPPORTED_CATALOG_OPERATION,
                "operation", "extractVariableValuesWithConventions", "implementationType", getClass().getName());
    }

    /**
     * Compose a complete name without lexical conversion.
     * @param aNameConventionId registered convention ID
     * @param aStructuralRoleId role selecting the composition
     * @param aVariableValues scalar and repeated component values by variable name
     * @return complete name, e.g. AIigPerson_1
     */
    default String composeNameValue(String aNameConventionId, String aStructuralRoleId,
            Map<String, AIiNameComponentValue> aVariableValues) {
        return composeNameValue(aNameConventionId, aStructuralRoleId, aVariableValues, Map.of());
    }

    /**
     * Compose a name using constants, supplied values and optional independent
     * lexical conversion for each named variable. Alternatives are ranked by
     * the number of supplied variables used; a tie or no renderable branch is an error.
     * @param aNameConventionId registered convention ID
     * @param aStructuralRoleId role selecting the composition
     * @param aVariableValues scalar and repeated values keyed by variable name
     * @param aSourceVariableConventionIds source lexical convention IDs keyed by variable name;
     *        absent entries require no conversion
     * @return complete name conforming to the selected composition
     * @throws IllegalArgumentException for invalid values, unknown convention/role or ambiguity
     */
    String composeNameValue(String aNameConventionId, String aStructuralRoleId,
            Map<String, AIiNameComponentValue> aVariableValues, Map<String, String> aSourceVariableConventionIds);

    /**
     * Test whether the entire name matches the composition selected by the
     * structural role, without extracting variables. For example, type_name and
     * file_name_suffix refer to different structures under the same convention.
     * @param aNameConventionId registered convention ID
     * @param aStructuralRoleId key selecting the composition
     * @param aNameValue complete input name to match
     * @return true for a selected branch; false for no match
     * @throws IllegalArgumentException for invalid configuration or ambiguous selection
     */
    boolean isNameValueMatchingConvention(String aNameConventionId, String aStructuralRoleId, String aNameValue);

}
