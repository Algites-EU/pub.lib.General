"""Public, implementation-independent contract for naming-convention catalogs."""
from __future__ import annotations

from eu.algites.lib.naming.convention.aii_name_component_value import AIiNameComponentValue
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta

from .aicd_name_parse_result import AIcdNameParseResult
from .ais_naming_diagnostic_ids import AIsNamingDiagnosticIds as D
from .ais_naming_diagnostics import unsupported
from abc import ABC, abstractmethod
from typing import Mapping


class AIiNameConventionCatalog(ABC, metaclass=AIcAbstractInterfaceMeta, abstract=True):
    """Catalog of declarative naming conventions.

    Term | Definition | Example
    --- | --- | ---
    Naming profile | Group of related conventions | algites
    Name convention ID | Identifier of one convention | algites-java-gen-intf-versioned-file-name_1
    Structural role ID | Role selecting a composition within a convention | type_name
    Name composition ID | Recipe of constants, variables, references and alternatives | interface_name (illustrative)
    Variable name | Name declared by a variable segment | identifier, version
    Variable convention ID | Lexical pattern and optional conversion style | upper_camel_case_1
    Name value | Complete concrete name | AIigPerson_1
    Variable value | Value of one variable | Person

    For instance, the type_name structural role selects the composition used
    to compose AIigPerson_1 from identifier=Person and version=1. Extraction
    reverses this operation subject to alternative resolution and conversion.
    """

    def create_new_catalog_by_apply_of(self, catalog: AIiNameConventionCatalog) -> AIiNameConventionCatalog:
        """Return a new catalog with the supplied definitions applied to this one.

        Matching IDs in the same section are replaced completely; other definitions
        are preserved or added. Resolve references against the combined catalog.
        Neither input is modified, including on failure. The supplied catalog may
        refer to definitions in this catalog. Raise a naming error for invalid
        definitions or NotImplementedError for unsupported implementations.
        """
        raise NotImplementedError('Catalog application is not supported')

    @abstractmethod
    def get_name_convention_ids(self, required_structural_role_ids: set[str] | None = None) -> tuple[str, ...]:
        """Return registered convention IDs with every required nonblank structural role.

        Without required roles, return all conventions in declaration order.
        """

    @abstractmethod
    def has_structural_role(self, name_convention_id: str, structural_role_id: str) -> bool:
        """Return whether the registered convention has a nonblank rule for the role.

        The role is a StructureNaming key (for example type_name). Unknown
        convention IDs raise a lookup error.
        """

    @abstractmethod
    def resolve_variable_convention_id(self, name_convention_id: str, structural_role_id: str,
                                       variable_name: str) -> str | None:
        """Resolve the lexical convention of the variable in the role's composition.

        Inspect the first occurrence in each expanded alternative. For example,
        identifier may use upper_camel_case_1. Return None if absent or defined
        by an inline regexp; conflicting alternatives raise a naming error.
        """

    @abstractmethod
    def convert_variable_value_between_conventions(self, variable_value: str,
                                                   source_convention_id: str, target_convention_id: str) -> str:
        """Convert a validated variable value, e.g. person_address to PersonAddress.

        Source and target are lexical variable convention IDs, not name
        compositions. Conversion uses their declared styles; missing or
        unsupported styles raise a naming error.
        """

    @abstractmethod
    def extract_variable_values(self, name_convention_id: str, structural_role_id: str,
                                name_value: str) -> dict[str, AIiNameComponentValue]:
        """Extract named captures from the entire name using the selected role.

        For AIigPerson_1, the result can contain identifier=Person and version=1.
        Values are scalar or ordered repeated components. The structural role
        selects a composition within the convention. Unknown roles, nonmatching
        names and ambiguous alternatives raise naming errors.
        """

    def extract_variable_values_with_conventions(self, name_convention_id: str, structural_role_id: str,
                                                name_value: str) -> AIcdNameParseResult:
        """Extract components and selected convention IDs in traversal order.

        Referenced conventions need not match the entire name independently.
        Aliases are reported in lexical order.
        """
        raise unsupported(D.UNSUPPORTED_CATALOG_OPERATION, operation='extract_variable_values_with_conventions',
                          implementationType=type(self).__name__)

    @abstractmethod
    def compose_name_value(self, name_convention_id: str, structural_role_id: str,
                           variable_values: Mapping[str, AIiNameComponentValue],
                           source_variable_convention_ids: Mapping[str, str] | None = None) -> str:
        """Compose a complete name, e.g. AIigPerson_1, from the supplied variables.

        The convention and structural role select a composition. Each variable
        may have an independent source lexical convention; omitted entries
        imply no conversion. Select the renderable alternative using the most
        supplied variables. Ties and non-renderable inputs raise naming errors.
        """

    @abstractmethod
    def is_name_value_matching_convention(self, name_convention_id: str, structural_role_id: str,
                                          name_value: str) -> bool:
        """Test the complete input against the role's composition without extraction.

        Return False for no match; invalid configuration and ambiguous branches
        raise naming errors. The structural role selects the naming recipe,
        e.g. type_name rather than file_name_suffix.
        """

    @abstractmethod
    def profile_value(self, name_convention_id: str, section: str, key: str) -> str:
        """Look up a profile section value without interpreting its domain meaning.

        Args:
            name_convention_id: Registered name convention ID.
            section: Section name, or empty string for profile root.
            key: Exact mapping key.

        Returns:
            Configured value or empty string if absent.
        """

    @abstractmethod
    def composition_reference(self, name_convention_id: str, structural_role_id: str) -> str:
        """Look up a structural role in the profile StructureNaming mapping without expanding the composition.

        Args:
            name_convention_id: Registered name convention ID.
            structural_role_id: StructureNaming key.

        Returns:
            Composition reference or empty string if absent.
        """
