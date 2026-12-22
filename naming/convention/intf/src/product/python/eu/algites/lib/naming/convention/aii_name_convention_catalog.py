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
    """Resolve naming profiles, compositions and generated-method roles.

    A catalog instance is an immutable selection of naming conventions; selecting
    an optional generated-method profile produces a new catalog instance.
    A profile ID identifies a registered convention. A structural role is a key
    in its StructureNaming mapping, referring to a named composition. Compositions
    expand references, constants, variables and repetitions into alternatives.
    Variable conventions define lexical patterns and optional conversion styles.
    The generated-method profile is a separate explicit selection; its method
    roles are StructureNaming keys. Naming operations use the supplied profile
    and structural role directly. Optional disabled methods return None.

    Serialized catalog documents use named collections in YAML, JSON and XML.
    The YAML loader indexes them into internal maps:

    - SourceStructureNameConventions/NameConventions/NameConvention: profiles
      keyed by name, with ContainerStructureType and StructureNaming/Rule.
      Each StructuralRoleId selects Value, normally a composition ID.
    - NameCompositions/NameComposition: definitions keyed by NameCompositionId.
      Segments concatenate parts; Choice selects alternatives and
      ChoiceResolutionKind controls ambiguity resolution.
    - NameFragments/NameFragment: reusable sequences keyed by name. Ref refers
      to a fragment or composition; MultiValueContent specifies repetition.
    - VariableConventions/VariableConvention: named lexical patterns and
      conversion styles. Variable segments may also use inline NameRegexp.
    - StandardConventionsFile: optional YAML filename resolved beside the
      catalog or in shared library resources; its VariableConventions are merged.
    - Specialized DataObject, SmartDataObject, common codegen, DefsCodegen,
      SdoCodegen and generated method profile families use the same profile
      structure. SchemaMetadataNaming maps StructuralRoleId to literal metadata field names;
      IndexesStartingFrom and CommonNamingConvention are profile settings.

    The loader reads YAML; JSON and XML schemas describe the same model.
    Java application role bindings are programmatic, not serialized; this Python
    interface does not expose that selection mechanism.
    """

    @property
    @abstractmethod
    def generated_method_profile(self) -> str | None:
        """Return the selected generated-method profile or ``None`` when unset."""

    @abstractmethod
    def generated_method_reference(self, structural_role: str) -> str | None:
        """Resolve a generated-method structural role to a configured reference.

        Args:
            structural_role: Role key within the selected generated-method profile.

        Returns:
            Configured reference, or ``None`` if no profile/role is enabled.

        Raises:
            KeyError: If the selected profile is missing from the catalog.
        """

    @abstractmethod
    def with_generated_method_profile(self, profile: str) -> AIiNameConventionCatalog:
        """Return a separate catalog with ``profile`` selected.

        Args:
            profile: Registered generated-method profile ID.

        Returns:
            Catalog with the requested selection.

        Raises:
            ValueError: If ``profile`` is not a configured method profile.
        """

    @abstractmethod
    def parse(self, profile_name: str, structural_role: str, value: str) -> dict[str, AIiNameComponentValue]:
        """Match the entire input against expanded alternatives and extract named scalar and repeated captures. Apply each configured Choice resolution strategy.

        Args:
            profile_name: Registered convention ID.
            structural_role: StructureNaming key.
            value: Complete input name.

        Returns:
            Captured components by variable name.
        """

    def parse_with_conventions(self, profile_name: str, structural_role: str, value: str) -> AIcdNameParseResult:
        """Parse as parse does and report the requested and selected registered convention IDs in traversal order.

        Args:
            profile_name: Registered convention ID.
            structural_role: StructureNaming key.
            value: Complete input name.

        Returns:
            Components and selected convention IDs.
        """
        raise unsupported(D.UNSUPPORTED_CATALOG_OPERATION, operation='parse_with_conventions',
                          implementationType=type(self).__name__)

    @abstractmethod
    def identifier_convention(self, profile_name: str, structural_role: str) -> str | None:
        """Inspect the lexical convention of the identifier variable as variable_convention does.

        Args:
            profile_name: Registered convention ID.
            structural_role: StructureNaming key.

        Returns:
            Declared convention ID or None.
        """

    @abstractmethod
    def format(self, profile_name: str, structural_role: str, variables: Mapping[str, AIiNameComponentValue],
               source_convention: str | None = None) -> str:
        """Render constants and supplied variables, optionally converting the identifier. Select the renderable alternative using the most supplied variables; ties and no renderable alternative are errors.

        Args:
            profile_name: Registered convention ID.
            structural_role: StructureNaming key.
            variables: Component values by variable name.
            source_convention: Source identifier lexical convention, or None.

        Returns:
            Complete rendered name.
        """

    def variable_convention(self, profile_name: str, structural_role: str, name: str) -> str | None:
        """Inspect the first occurrence of the variable in each expanded alternative; differing conventions are an error.

        Args:
            profile_name: Registered convention ID.
            structural_role: StructureNaming key.
            name: Variable name.

        Returns:
            Declared lexical convention ID or None for absent/custom-regexp variables.
        """
        return self.identifier_convention(profile_name, structural_role) if name == 'identifier' else None

    def format_with_conventions(self, profile_name: str, structural_role: str,
                                variables: Mapping[str, AIiNameComponentValue],
                                source_conventions: Mapping[str, str]) -> str:
        """Render as format does with independent lexical conversions.

        Args:
            profile_name: Registered convention ID.
            structural_role: StructureNaming key.
            variables: Component values by variable name.
            source_conventions: Source lexical convention IDs by variable name.

        Returns:
            Complete rendered name.
        """
        if set(source_conventions) - {'identifier'}:
            raise unsupported(D.UNSUPPORTED_CATALOG_OPERATION, operation='format_with_conventions', implementationType=type(self).__name__)
        return self.format(profile_name, structural_role, variables, source_conventions.get('identifier'))

    @abstractmethod
    def matches(self, profile_name: str, structural_role: str, value: str) -> bool:
        """Match the entire input against the expanded composition without extracting captures. unique_match rejects ambiguity; first_match selects the first matching alternative.

        Args:
            profile_name: Registered convention ID.
            structural_role: StructureNaming key.
            value: Complete input name.

        Returns:
            True if a branch is selected; False if none matches. Invalid configuration or ambiguity raises a naming error.
        """

    @staticmethod
    @abstractmethod
    def convert_identifier(value: str, source: str, target: str) -> str:
        """Convert identifier spelling using the named lexical styles.

        Args:
            value: Source identifier.
            source: Source convention ID.
            target: Target convention ID.

        Returns:
            Converted identifier.
        """

    @abstractmethod
    def profile_value(self, name: str, section: str, key: str) -> str:
        """Look up a profile section value without interpreting its domain meaning.

        Args:
            name: Registered profile ID.
            section: Section name, or empty string for profile root.
            key: Exact mapping key.

        Returns:
            Configured value or empty string if absent.
        """

    @abstractmethod
    def composition_reference(self, profile: str, structural_role: str) -> str:
        """Look up a structural role in the profile StructureNaming mapping without expanding the composition.

        Args:
            profile: Registered profile ID.
            structural_role: StructureNaming key.

        Returns:
            Composition reference or empty string if absent.
        """
