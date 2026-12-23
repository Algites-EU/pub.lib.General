from __future__ import annotations

from eu.algites.lib.naming.convention.ais_naming_diagnostic_ids import AIsNamingDiagnosticIds as D
from eu.algites.lib.naming.convention.ais_naming_diagnostics import error, lookup, missing_resource, io, fatal, AIcNamingException

from eu.algites.lib.naming.convention.aii_name_component_value import AIiNameComponentValue
from eu.algites.lib.naming.convention.aicd_name_parse_result import AIcdNameParseResult
from eu.algites.lib.naming.convention.aicd_single_name_component_value import AIcdSingleNameComponentValue

from eu.algites.lib.naming.convention.aicd_multiple_name_component_value import AIcdMultipleNameComponentValue
from importlib import resources
from copy import deepcopy
from dataclasses import dataclass
from pathlib import Path
from urllib.parse import unquote, urlsplit, urljoin
from urllib.request import urlopen
from eu.algites.lib.common.techbase.scalar.aic_uri import AIcUri
import re
from typing import Any, Callable, Mapping
import yaml

from eu.algites.lib.naming.convention.impl.standard.aicd_name_match import AIcdNameMatch
from eu.algites.lib.naming.convention.aii_name_convention_catalog import AIiNameConventionCatalog


_NAMED_CAPTURE = re.compile(r'\(\?<([A-Za-z][A-Za-z0-9_]*)>')
_CAMEL_BOUNDARY = re.compile(r'(?<=[a-z0-9])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])')


_NAMED_CONVENTION_ITEMS = {
    'VariableConventions': 'VariableConvention',
    'NameFragments': 'NameFragment',
    'NameCompositions': 'NameComposition',
}


def _named_entries(value: Any, singular: str, field: str, location: str) -> dict[str, Any]:
    """Index XSD-equivalent named elements, rejecting duplicate identifiers.

    Serialization uses a named array, while runtime naming lookups use a map.
    This translation never changes the checked-in schema representation.
    """
    if not isinstance(value, Mapping):
        raise error(D.INVALID_NAMED_COLLECTION, location=location, expectedStructure='mapping', actualStructure=type(value).__name__)
    if singular not in value:
        return dict(value)  # Internal normalized callers and explicit legacy tests.
    if len(value) != 1 or not isinstance(value[singular], list):
        raise error(D.INVALID_NAMED_COLLECTION, location=f'{location}/{singular}', expectedStructure='array with no sibling fields', actualStructure=value)
    result: dict[str, Any] = {}
    for index, item in enumerate(value[singular]):
        where = f'{location}/{singular}[{index}]'
        if not isinstance(item, Mapping) or not isinstance(item.get(field), str) or not item[field]:
            raise error(D.MISSING_DEFINITION_KEY, location=where, fieldName=field)
        key = item[field]
        if key in result:
            raise error(D.DUPLICATE_DEFINITION, location=where, definitionId=key)
        result[key] = {k: v for k, v in item.items() if k != field}
    return result


def _normalize_naming_document(document: Mapping[str, Any]) -> dict[str, Any]:
    """Normalize XSD-shaped catalogues once at the YAML loading boundary."""
    if not isinstance(document, Mapping):
        raise error(D.INVALID_CATALOG_DOCUMENT, catalogSource='<in-memory>', actualType=type(document).__name__)
    doc = deepcopy(dict(document))
    for plural, singular in _NAMED_CONVENTION_ITEMS.items():
        if plural in doc:
            doc[plural] = _named_entries(doc[plural], singular, 'NameCompositionId' if plural == 'NameCompositions' else 'name', plural)
    for family, value in doc.items():
        if family == 'NameConventions' and isinstance(value, Mapping):
            profiles = value
        elif isinstance(value, Mapping) and 'NameConventions' in value:
            profiles = _named_entries(value['NameConventions'], 'NameConvention', 'name', family+'/NameConventions')
            value['NameConventions'] = profiles
        else:
            continue
        for name, profile in profiles.items():
            if not isinstance(profile, Mapping):
                raise error(D.INVALID_PROFILE_DEFINITION, location=family, profileId=name, reason='expected mapping')
            for collection in ('StructureNaming', 'SchemaMetadataNaming'):
                if collection in profile:
                    rules = _named_entries(profile[collection], 'Rule', 'StructuralRoleId', f'{family}/{name}/{collection}')
                    profile[collection] = {
                        kind: (rule if isinstance(rule, str) else
                               rule['Value'] if isinstance(rule, Mapping) and set(rule) == {'Value'}
                               and isinstance(rule['Value'], str) else
                               _invalid_rule(family,name,collection,kind))
                        for kind,rule in rules.items()}
    return doc


def _invalid_rule(family: str, name: str, collection: str, kind: str):
    raise error(D.INVALID_ROLE_DEFINITION, location=f'{family}/{name}/{collection}', role=kind, actualValue='<invalid Value>')


@dataclass(frozen=True)
class _ChoiceDecision:
    composition: str
    reference: str
    first_match: bool

    def __repr__(self):
        return f'{self.composition} -> {self.reference}'


@dataclass(frozen=True)
class _Branch:
    """One linear composition and its ordered choice decisions."""
    segments: tuple[dict, ...]
    decisions: tuple[_ChoiceDecision, ...] = ()
    compositions: tuple[str, ...] = ()

    def then(self, other: _Branch) -> _Branch:
        return _Branch(self.segments + other.segments, self.decisions + other.decisions,
                       self.compositions + other.compositions)


@dataclass(frozen=True)
class _CompiledBranch:
    branch: _Branch
    pattern: re.Pattern


@dataclass(frozen=True)
class _ChoicePattern:
    """Full-match view of independent regexes (capture names may overlap).

    This deliberately does not pretend to be a single re.Pattern: concatenating
    alternatives changes regex group numbering and rejects shared capture names.
    """
    alternatives: tuple[_CompiledBranch, ...]
    composition: str

    @property
    def pattern(self) -> str:
        return ' | '.join(item.pattern.pattern for item in self.alternatives)

    def fullmatch(self, value: str) -> re.Match | None:
        selected = _select_branch(self.alternatives, self.composition, value)
        return selected[1] if selected else None


def _select_branch(alternatives, composition: str, value: str):
    matches = [(item, match) for item in alternatives
               if (match := item.pattern.fullmatch(value)) is not None]
    depth = 0
    while len(matches) > 1:
        decisions = matches[0][0].branch.decisions
        if depth >= len(decisions):
            break
        first = decisions[depth]
        if any(len(item.branch.decisions) <= depth or
               item.branch.decisions[depth].composition != first.composition for item, _ in matches):
            break
        if any(item.branch.decisions[depth] != first for item, _ in matches):
            if not first.first_match:
                break
            matches = [(item, match) for item, match in matches if item.branch.decisions[depth] == first]
        depth += 1
    if len(matches) > 1:
        raise error(D.AMBIGUOUS_CHOICE_PARSE, compositionId=composition,
                    inputName=value, matchingAlternatives=[item.branch.decisions for item, _ in matches])
    return matches[0] if matches else None


class AIcNameConventionCatalog(AIiNameConventionCatalog):
    """YAML-driven, language-independent name composition engine.

    Java-style (?<name>...) captures in YAML are translated to Python's (?P<name>...).
    Only file_name_stem + file_name_suffix is used to identify a file's profile.
    """

    def __init__(self, config: Mapping[str, Any], *, catalog_source: str = "<in-memory>",
                 _defer_resolution: bool = False):
        self._catalog_source = catalog_source
        self._config = _normalize_naming_document(config)
        # Serialized Choice variants are explicit in JSONDEFS/YAMLDEFS. Normalize
        # them once at the boundary; all naming operations then share one shape.
        for section in ('NameFragments', 'NameCompositions'):
            definitions = self._config.get(section, {})
            if not isinstance(definitions, Mapping):
                raise error(D.INVALID_NAMED_COLLECTION, location=section, expectedStructure='mapping of named compositions', actualStructure=definitions)
            for name, definition in tuple(definitions.items()):
                # A legacy resource may encode a fragment directly as a list.
                # Normalize only the serialization envelope, never the segment rules.
                if isinstance(definition, list):
                    definition = {'Segments': definition}
                    definitions[name] = definition
                if not isinstance(definition, Mapping):
                    raise error(D.INVALID_COMPOSITION_DEFINITION, location=section, compositionId=name, reason='expected segment composition')
                location = f'{section}/{name}'
                if 'Choice' in definition:
                    choices = definition['Choice']
                    if (section != 'NameCompositions' or set(definition) - {'Choice', 'ChoiceResolutionKind'}
                            or definition.get('ChoiceResolutionKind', 'unique_match') not in ('unique_match', 'first_match')
                            or not isinstance(choices, list) or len(choices) < 2):
                        raise error(D.INVALID_CHOICE_DEFINITION, compositionId=name, location=location,
                                    reason='expected Choice with at least two references and optional valid ChoiceResolutionKind, without Segments or Content')
                    seen = set()
                    for index, choice in enumerate(choices):
                        where = f'{location}/Choice[{index}]'
                        if (not isinstance(choice, Mapping) or set(choice) != {'Ref'}
                                or not isinstance(choice['Ref'], str) or not choice['Ref'].strip()):
                            raise error(D.INVALID_CHOICE_DEFINITION, compositionId=name, location=where,
                                        reason='expected exactly one nonempty Ref')
                        if choice['Ref'] in seen:
                            raise error(D.DUPLICATE_DEFINITION, location=where, definitionId=choice['Ref'])
                        seen.add(choice['Ref'])
                else:
                    if not isinstance(definition.get('Segments'), list) or set(definition) != {'Segments'}:
                        raise error(D.INVALID_COMPOSITION_DEFINITION, location=section, compositionId=name, reason='expected Segments array')
                    definition['Segments'] = [self._unwrap_segment(segment, f'{location}/Segments[{index}]')
                                              for index, segment in enumerate(definition['Segments'])]
        self._fragments = self._config.get('NameFragments', {})
        self._compositions = self._config.get('NameCompositions', {})
        self._conventions: dict[str, Any] = {}
        self._families: dict[str, str] = {}
        for section, definitions in self._config.items():
            if section == 'NameConventions' and isinstance(definitions, Mapping):
                self._register_profiles(definitions, section)
            elif isinstance(definitions, Mapping) and isinstance(definitions.get('NameConventions'), Mapping):
                self._register_profiles(definitions['NameConventions'], section)
        # Compatibility aliases only. Domain semantics belong in the consuming tool.
        self._variables = self._config.get('VariableConventions', {})
        for section, definitions in (('NameFragments', self._fragments),
                                     ('NameCompositions', self._compositions)):
            for name, definition in definitions.items():
                for index, segment in enumerate(definition.get('Segments', ())):
                    self._validate_segment(segment, f'{section}/{name}/Segments[{index}]')
        self._expanded: dict[str, tuple[_Branch, ...]] = {}
        self._patterns: dict[str, tuple[_CompiledBranch, ...]] = {}
        # In a multi-source load, validate individual definitions structurally
        # first and resolve all references against the complete merged catalog.
        if not _defer_resolution:
            for definitions in (self._fragments, self._compositions):
                for name, definition in definitions.items():
                    if 'Choice' in definition and name in self._fragments:
                        raise error(D.INVALID_CHOICE_DEFINITION, compositionId=name, location=f'NameCompositions/{name}',
                                    reason='Choice composition name also identifies a NameFragment')
                    if 'Choice' in definition or any('MultiValueContent' in s for s in definition.get('Segments', ())):
                        self._compile_branches(self._branches(name), name)
            for name, definition in self._conventions.items():
                keys = definition.get('StructureNaming', {})
                if 'file_name_stem' in keys and 'file_name_suffix' in keys:
                    self.filename_pattern(name)

    @staticmethod
    def _unwrap_segment(segment: Any, location: str = "<segment>") -> Any:
        """Convert a serialized exclusive Choice into the naming engine's payload.

        Args:
            segment: One named Choice variant, or a legacy unwrapped segment.

        Returns:
            The segment content without the serialization-only variant name.

        Raises:
            ValueError: If the Choice wrapper has an unknown name, multiple
                alternatives, or an invalid payload; no partial mapping is used.
        """
        if not isinstance(segment, Mapping):
            return segment
        variant_names = {'NameFragmentsSegmentValue', 'NameFragmentsSegmentReference'}
        present = variant_names.intersection(segment)
        if not present:
            return segment
        if len(segment) != 1 or len(present) != 1:
            raise error(D.INVALID_SEGMENT_CHOICE, location=location, actualAlternatives=list(segment))
        variant = next(iter(present))
        payload = segment[variant]
        if not isinstance(payload, Mapping):
            raise error(D.INVALID_SEGMENT_STRUCTURE, location=location, expectedStructure='mapping', actualStructure=payload)
        if variant == 'NameFragmentsSegmentValue' and 'Ref' in payload:
            raise error(D.INVALID_SEGMENT_FIELDS, location=location, segmentKind='value', expectedFields='Kind and Content', actualFields=list(payload))
        if variant == 'NameFragmentsSegmentReference' and ('Ref' not in payload or set(payload) - {'Ref', 'MultiValueContent'}):
            raise error(D.INVALID_SEGMENT_FIELDS, location=location, segmentKind='reference', expectedFields='Ref and optional MultiValueContent', actualFields=list(payload))
        if variant == 'NameFragmentsSegmentValue':
            if set(payload) != {'Kind', 'Content'}:
                raise error(D.INVALID_SEGMENT_FIELDS, location=location, segmentKind='value', expectedFields='Kind and Content', actualFields=list(payload))
            content = payload['Content']
            if not isinstance(content, Mapping) or len(content) != 1:
                raise error(D.INVALID_SEGMENT_CHOICE, location=location, actualAlternatives=content)
            alternative, selected = next(iter(content.items()))
            if alternative in {'NameRegexp', 'NameConvention'}:
                field = 'Regexp' if alternative == 'NameRegexp' else 'Convention'
                if (not isinstance(selected, Mapping) or not {'Name', field} <= set(selected)
                        or set(selected) - {'Name', field, 'MultiValueContent'}):
                    raise error(D.INVALID_SEGMENT_FIELDS, location=location, segmentKind=alternative, expectedFields=f'Name, {field}, optional MultiValueContent', actualFields=selected)
                return {'Kind': payload['Kind'], **selected}
            if alternative not in {'Value'}:
                raise error(D.INVALID_SEGMENT_CHOICE, location=location, actualAlternatives=alternative)
            return {'Kind': payload['Kind'], alternative: selected}
        return dict(payload)

    @staticmethod
    def _validate_segment(segment: Mapping[str, Any], location: str) -> None:
        """Enforce literal and named-variable forms, including inline regex captures.

        XML Schema 1.0 cannot tie the value of Kind to the selected content branch,
        so every runtime catalog enforces the same semantics as JSONDEFS/YAMLDEFS.
        """
        if not isinstance(segment, Mapping):
            raise error(D.INVALID_SEGMENT_STRUCTURE, location=location, expectedStructure='mapping', actualStructure=segment)
        keys = set(segment)
        if 'MultiValueContent' in keys:
            if 'Ref' not in keys and segment.get('Kind') != 'variable':
                raise error(D.REPETITION_NOT_ALLOWED_FOR_SEGMENT, location=location, segmentKind=segment.get('Kind'))
            AIcNameConventionCatalog._bounds(segment['MultiValueContent'], location)
            keys.remove('MultiValueContent')
        if 'Ref' in keys:
            if keys != {'Ref'} or not isinstance(segment['Ref'], str) or not segment['Ref']:
                raise error(D.INVALID_SEGMENT_FIELDS, location=location, segmentKind='reference', expectedFields='nonempty Ref and optional MultiValueContent', actualFields=segment)
            return
        kind = segment.get('Kind')
        if kind == 'constant_string':
            allowed = {'Kind', 'Value'}
        elif kind == 'variable':
            selected = {'Convention', 'Regexp'} & keys
            if len(selected) != 1:
                raise error(D.INVALID_SEGMENT_CHOICE, location=location, actualAlternatives=list(segment))
            allowed = {'Kind', 'Name', *selected}
        else:
            raise error(D.UNKNOWN_SEGMENT_KIND, location=location, segmentKind=kind, supportedKinds='constant_string, variable')
        if keys != allowed:
            raise error(D.INVALID_SEGMENT_FIELDS, location=location, segmentKind=kind, expectedFields=sorted(allowed), actualFields=sorted(keys))
        for name in allowed - {'Kind', 'Value'}:
            if not isinstance(segment[name], str) or not segment[name]:
                raise error(D.INVALID_SEGMENT_FIELD_VALUE, location=location, fieldName=name, actualValue=segment.get(name), expectedValue='nonempty string')
        if kind == 'constant_string' and not isinstance(segment['Value'], str):
            raise error(D.INVALID_SEGMENT_FIELD_VALUE, location=location, fieldName='Value', actualValue=segment.get('Value'), expectedValue='string')
        if kind == 'variable' and not re.fullmatch(r'[A-Za-z][A-Za-z0-9_]*', segment['Name']):
            raise error(D.INVALID_VARIABLE_NAME, location=location, variableName=segment['Name'], expectedPattern='[A-Za-z][A-Za-z0-9_]*')
        if 'Regexp' in keys:
            AIcNameConventionCatalog._validate_regexp(segment['Regexp'], None, location)

    @staticmethod
    def _validate_regexp(expression: str, required_group: str | None, location: str) -> None:
        """Validate Java-style named capture syntax with the Python regex engine."""
        converted = _NAMED_CAPTURE.sub(r'(?P<\1>', expression)
        try:
            compiled = re.compile(converted)
        except re.error as exc:
            raise error(D.INVALID_REGULAR_EXPRESSION, location=location, expression=expression, reason=str(exc), stage='segment') from exc
        if required_group is not None and required_group not in compiled.groupindex:
            raise error(D.MISSING_NAMED_CAPTURE, location=location, expression=expression, captureName=required_group)

    def _register_profiles(self, entries: Mapping[str, Any], section: str) -> None:
        """Register profile families without knowing their application or role vocabulary."""
        for name, definition in entries.items():
            if name in self._conventions and self._conventions[name] != definition:
                raise error(D.CONFLICTING_DEFINITION, section=section, definitionId=name, firstSource=self._families[name], secondSource=section, difference='profile definitions differ')
            self._conventions[name] = definition
            self._families[name] = section

    def get_name_convention_ids(self, required_structural_role_ids: set[str] | None = None) -> tuple[str, ...]:
        return tuple(name for name in self._conventions
                     if all(self.has_structural_role(name, role) for role in (required_structural_role_ids or ())))

    def has_structural_role(self, name_convention_id: str, structural_role_id: str) -> bool:
        return bool(str(self.profile(name_convention_id).get('StructureNaming', {}).get(structural_role_id) or '').strip())

    def profile_value(self, name_convention_id: str, section: str, key: str) -> str:
        """Return an opaque role value from a named profile section."""
        definition = self.profile(name_convention_id)
        mapping = definition.get(section, {}) if section else definition
        return mapping.get(key, '') if isinstance(mapping, Mapping) else ''

    def composition_reference(self, name_convention_id: str, structural_role_id: str) -> str:
        """Resolve a structural role without interpreting what that role represents."""
        return self.profile_value(name_convention_id, 'StructureNaming', structural_role_id)

    @classmethod
    def _load_document(cls, filename: str, read_text: Callable[[str], str], *, catalog_source: str | None = None,
                       _defer_resolution: bool = False) -> AIcNameConventionCatalog:
        """Resolve a YAML catalog and its standard sibling using one resource provider."""
        catalog_source = catalog_source or filename
        try:
            document_text = read_text(filename)
        except FileNotFoundError as exc:
            raise missing_resource(D.CATALOG_NOT_FOUND, catalogSource=catalog_source, searchedLocations=catalog_source) from exc
        except (OSError, UnicodeError) as exc:
            raise io(D.CATALOG_READ_FAILED, catalogSource=catalog_source, reason=str(exc)) from exc
        config = cls._read_yaml(document_text, catalog_source)
        if not isinstance(config, dict):
            raise error(D.INVALID_CATALOG_DOCUMENT, catalogSource=filename, actualType=type(config).__name__)
        config = _normalize_naming_document(config)
        if 'StandardConventionsFile' in config:
            standard_name = config['StandardConventionsFile']
            try:
                reference = AIcUri(standard_name)
            except (TypeError, ValueError) as exc:
                raise error(D.INVALID_CATALOG_RESOURCE_NAME, resourceName=standard_name, resourceKind='standard convention', expectedPattern='URI reference') from exc
            try:
                if reference.isAbsolute():
                    with urlopen(str(reference)) as stream:
                        standard_text = stream.read().decode('utf-8')
                else:
                    parts = urlsplit(str(reference))
                    if parts.netloc or parts.query or parts.fragment:
                        raise ValueError('Unsupported relative catalog URI authority, query or fragment')
                    standard_text = read_text(unquote(parts.path))
            except FileNotFoundError:
                if not re.fullmatch(r'[A-Za-z0-9][A-Za-z0-9_.-]*\.yml', standard_name):
                    raise
                try:
                    standard_text = cls._read_standard_resource(standard_name)
                except FileNotFoundError as exc:
                    raise missing_resource(D.STANDARD_CONVENTIONS_NOT_FOUND, catalogSource=catalog_source,
                                           resourceName=standard_name, searchedLocations='catalog sibling, intf artifact resources') from exc
                except (OSError, UnicodeError) as exc:
                    raise io(D.CATALOG_READ_FAILED, catalogSource=standard_name, reason=str(exc)) from exc
            except (OSError, UnicodeError) as exc:
                raise io(D.CATALOG_READ_FAILED, catalogSource=standard_name, reason=str(exc)) from exc
            standard = cls._read_yaml(standard_text, standard_name)
            if not isinstance(standard, dict):
                raise error(D.INVALID_CATALOG_DOCUMENT, catalogSource=standard_name, actualType=type(standard).__name__)
            standard = _normalize_naming_document(standard)
            for section in ('VariableConventions',):
                combined = dict(standard.get(section, {}))
                for name, item in config.get(section, {}).items():
                    if name in combined:
                        raise error(D.DUPLICATE_DEFINITION, location=standard_name, definitionId=name)
                    combined[name] = item
                config[section] = combined
        return cls(config, catalog_source=catalog_source, _defer_resolution=_defer_resolution)

    @staticmethod
    def _read_yaml(text, source):
        try:
            return yaml.safe_load(text)
        except yaml.YAMLError as exc:
            mark = getattr(exc, 'problem_mark', None)
            raise error(D.INVALID_CATALOG_SYNTAX, catalogSource=source, line=mark.line + 1 if mark else -1,
                        column=mark.column + 1 if mark else -1, reason=str(exc)) from exc

    @staticmethod
    def _read_standard_resource(filename: str) -> str:
        """Resolve shared naming grammar exclusively from the intf distribution.

        A profile's YAML file may live in a separate wheel; its standard naming
        rules are packaged just once by the naming-convention intf product.
        Source checkouts may expose intf/src/product/config as an import root.
        """
        providers = (
            ('eu.algites.lib.naming.convention', ()),
            ('algites.pub.lib.general.naming.convention.intf',
             ('eu', 'algites', 'lib', 'naming', 'convention')),
        )
        for package, subpath in providers:
            try:
                resource = resources.files(package).joinpath(*subpath, filename)
            except (ModuleNotFoundError, TypeError):
                continue
            if resource.is_file():
                return resource.read_text(encoding='utf-8')
        raise missing_resource(D.STANDARD_CONVENTIONS_NOT_FOUND, catalogSource='<unknown>', resourceName=filename, searchedLocations='intf artifact resources')

    @classmethod
    def load(cls, path: str | Path, *, _defer_resolution: bool = False) -> AIcNameConventionCatalog:
        """Load an explicitly selected external catalog without searching parent directories."""
        path = Path(path)
        return cls._load_document(path.name, lambda name: (path.parent / name).read_text(encoding='utf-8'), catalog_source=str(path.resolve()), _defer_resolution=_defer_resolution)

    @classmethod
    def load_resource(cls, filename: str, *, _defer_resolution: bool = False) -> AIcNameConventionCatalog:
        """Read the resource from the importable Python package or its Modustro resource bundle.

        This uses Python package-resource lookup, never the source-repository layout.
        Modustro publishes config resources under this artifact's isolated resource
        namespace. A local Python environment may also expose the config source
        root directly as a namespace package on sys.path.
        """
        if not isinstance(filename, str) or not re.fullmatch(r'[A-Za-z0-9][A-Za-z0-9_.-]*\.yml', filename):
            raise error(D.INVALID_CATALOG_RESOURCE_NAME, resourceName=filename, resourceKind='naming catalog', expectedPattern='[A-Za-z0-9][A-Za-z0-9_.-]*[.]yml')
        from importlib.metadata import distributions
        providers = [('eu.algites.lib.naming.convention', ('sourcecode',))]
        for distribution in distributions():
            name = distribution.metadata.get('Name', '').replace('_', '-').lower()
            prefix = 'eu-algites-pub-lib-general-naming-convention-'
            if name.startswith(prefix):
                providers.append((f'algites.pub.lib.general.naming.convention.{name[len(prefix):].replace("-", ".")}',
                                  ('eu', 'algites', 'lib', 'naming', 'convention', 'sourcecode')))
        for package, subpath in providers:
            try:
                root = resources.files(package).joinpath(*subpath)
            except (ModuleNotFoundError, TypeError):
                continue
            if root.joinpath(filename).is_file():
                return cls._load_document(filename, lambda name: root.joinpath(name).read_text(encoding='utf-8'),
                                          _defer_resolution=_defer_resolution)
        raise missing_resource(D.CATALOG_NOT_FOUND, catalogSource=filename, searchedLocations=providers)

    @classmethod
    def load_urls(cls, sources, *, _defer_resolution=False) -> AIcNameConventionCatalog:
        """Load absolute source URLs with the same merge rules as file catalogs."""
        documents = {}
        active = set()

        def collect(source):
            parts = urlsplit(str(source))
            key = Path(unquote(parts.path)).resolve().as_uri() if parts.scheme == 'file' else str(source)
            if key in active:
                raise ValueError(f'Cyclic catalog source: {key}')
            if key in documents:
                return
            active.add(key)
            try:
                with urlopen(key) as stream:
                    config = cls._read_yaml(stream.read().decode('utf-8'), key)
                if 'StandardConventionsFile' in config:
                    reference = str(AIcUri(config['StandardConventionsFile']))
                    try:
                        collect(urljoin(key, reference))
                    except OSError as exc:
                        from urllib.error import URLError
                        if not (isinstance(exc, FileNotFoundError) or isinstance(exc, URLError) and isinstance(exc.reason, FileNotFoundError)):
                            raise
                        if not re.fullmatch(r'[A-Za-z0-9][A-Za-z0-9_.-]*[.]yml', reference):
                            raise
                        collect(cls._standard_resource_url(reference))
                documents[key] = cls(config, catalog_source=key, _defer_resolution=True)
            finally:
                active.remove(key)

        for source in sources or ():
            collect(source)
        return cls._merge_catalogs(list(documents), list(documents.values()), strict=True, _defer_resolution=_defer_resolution)

    @staticmethod
    def _standard_resource_url(filename: str) -> str:
        for package, subpath in (
                ('eu.algites.lib.naming.convention', ()),
                ('algites.pub.lib.general.naming.convention.intf', ('eu', 'algites', 'lib', 'naming', 'convention'))):
            try:
                resource = resources.files(package).joinpath(*subpath, filename)
            except (ModuleNotFoundError, TypeError):
                continue
            if resource.is_file():
                return Path(str(resource)).resolve().as_uri()
        raise FileNotFoundError(filename)

    @classmethod
    def load_many(cls, sources) -> AIcNameConventionCatalog:
        """Load an ordered set of file/resource catalogs without permitting conflicting IDs.

        An identifier defined identically in multiple files is shared. Distinct definitions
        of one identifier are always an error; file order never grants precedence.
        """
        sources = list(sources or ())
        catalogs = []
        for source in sources:
            value = str(source)
            catalogs.append(cls.load_resource(value.removeprefix('resource:'), _defer_resolution=True)
                            if value.startswith('resource:') else cls.load(value, _defer_resolution=True))
        return cls._merge_catalogs(sources, catalogs)

    @classmethod
    def _merge_catalogs(cls, sources, catalogs, *, strict=False, replace=False, _defer_resolution=False) -> AIcNameConventionCatalog:
        merged: dict[str, Any] = {section: {} for section in (
            'VariableConventions', 'NameFragments', 'NameCompositions', 'NameConventions')}
        origins = {}
        if not sources:
            raise error(D.EMPTY_CATALOG_SOURCE_COLLECTION, operation='load_many')
        for source, catalog in zip(sources, catalogs):
            for section, section_data in catalog._config.items():
                if section in ('$schema', 'StandardConventionsFile'):
                    continue
                if not isinstance(section_data, Mapping):
                    if not replace and section in merged and merged[section] != section_data:
                        raise error(D.CONFLICTING_CATALOG_FIELD, fieldName=section, firstSource=origins.get((section, None), '<unknown>'), secondSource=source, firstValue=merged[section], secondValue=section_data)
                    origins.setdefault((section, None), source)
                    merged[section] = deepcopy(section_data)
                    continue
                if section != 'NameConventions' and isinstance(section_data.get('NameConventions'), Mapping):
                    target = merged.setdefault(section, {}).setdefault('NameConventions', {})
                    entries = section_data['NameConventions']
                else:
                    target = merged.setdefault(section, {})
                    entries = section_data
                for name, definition in entries.items():
                    if not replace and name in target and (strict or target[name] != definition):
                        raise error(D.CONFLICTING_DEFINITION, section=section, definitionId=name, firstSource=origins.get((section, name), '<unknown>'), secondSource=source, difference=f'{target[name]} != {definition}')
                    origins.setdefault((section, name), source)
                    target[name] = deepcopy(definition)
        return cls(merged, catalog_source=", ".join(map(str, sources)), _defer_resolution=_defer_resolution)

    def create_new_catalog_by_apply_of(self, catalog: AIiNameConventionCatalog) -> AIiNameConventionCatalog:
        if not isinstance(catalog, AIcNameConventionCatalog):
            raise NotImplementedError('Incompatible catalog implementation')
        result = AIcNameConventionCatalog._merge_catalogs(
            [self._catalog_source, catalog._catalog_source], [self, catalog], replace=True)
        for definitions in (result._fragments, result._compositions):
            for name in definitions:
                result._compile_branches(result._branches(name), name)
        for name, definition in result._conventions.items():
            for role, value in definition.get('StructureNaming', {}).items():
                if isinstance(value, str) and value.strip():
                    result._structure_patterns(name, role)
        return result

    def profile(self, name: str) -> Mapping[str, Any]:
        return self._conventions[name] if name in self._conventions else self._missing_profile(name)

    @staticmethod
    def _missing_profile(name: str):
        raise lookup(D.UNKNOWN_NAMING_PROFILE, profileId=name, profileFamily='any')

    def _branches(self, name: str) -> tuple[_Branch, ...]:
        if name not in self._expanded:
            self._expanded[name] = self._expand(name, ())
        return self._expanded[name]

    @staticmethod
    def _linear(branches: tuple[_Branch, ...], composition: str) -> tuple[dict, ...]:
        if len(branches) != 1:
            raise error(D.CHOICE_REQUIRES_BRANCH_SELECTION, compositionId=composition,
                        operation='linear segment access')
        return branches[0].segments

    def composition(self, name: str) -> tuple[dict, ...]:
        return self._linear(self._branches(name), name)

    def _expand(self, name: str, stack: tuple[str, ...]) -> tuple[_Branch, ...]:
        if name in stack:
            raise error(D.CYCLIC_COMPOSITION_REFERENCE, referenceChain=' -> '.join(stack + (name,)), catalogSource=self._catalog_source)
        value = self._fragments.get(name, self._compositions.get(name))
        if value is None:
            raise error(D.UNRESOLVED_COMPOSITION_REFERENCE, reference=name, referenceChain=' -> '.join(stack + (name,)), catalogSource=self._catalog_source)
        path = stack + (name,)
        if 'Choice' in value:
            branches = []
            for choice in value['Choice']:
                ref = choice['Ref']
                if ref in self._fragments:
                    raise error(D.INVALID_CHOICE_DEFINITION, compositionId=name, location=' -> '.join(path + (ref,)),
                                reason='Choice Ref must identify an unambiguous NameComposition, not a NameFragment')
                if ref not in self._compositions:
                    raise error(D.UNRESOLVED_COMPOSITION_REFERENCE, reference=ref,
                                referenceChain=' -> '.join(path + (ref,)), catalogSource=self._catalog_source)
                for branch in self._expand(ref, path):
                    branches.append(_Branch(branch.segments, (_ChoiceDecision(name, ref, value.get('ChoiceResolutionKind') == 'first_match'),) + branch.decisions,
                                            (name,) + branch.compositions))
            return tuple(branches)
        results = (_Branch((), compositions=(name,)),)
        for segment in value['Segments']:
            self._validate_segment(segment, f'composition {name}')
            if 'Ref' in segment:
                bodies = self._expand(segment['Ref'], path)
            else:
                bodies = (_Branch(({k: v for k, v in segment.items() if k != 'MultiValueContent'},)),)
            if 'MultiValueContent' in segment:
                if any(branch.decisions for branch in bodies):
                    raise error(D.UNSUPPORTED_REPEATED_CHOICE, compositionId=name, reference=segment['Ref'])
                body = bodies[0].segments
                bounds = segment['MultiValueContent']
                if any('Repeat' in item for item in body):
                    raise error(D.UNSUPPORTED_NESTED_REPETITION, location=name, outerCompositionId=name, innerCompositionId=segment.get('Ref', segment.get('Name')))
                if not any(item.get('Kind') == 'variable' for item in body):
                    raise error(D.REPEATED_COMPOSITION_WITHOUT_VARIABLES, location=name, compositionId=segment.get('Ref', name))
                occurrence = self._compile(body, name)
                if occurrence.fullmatch('') is not None:
                    raise error(D.EMPTY_REPETITION_MATCH, location=name, expression=occurrence.pattern)
                bodies = (_Branch(({'Repeat': body, 'MultiValueContent': dict(bounds)},), compositions=bodies[0].compositions),)
            # Do not deduplicate even identical segment lists: the paths are distinct.
            results = tuple(prefix.then(body) for prefix in results for body in bodies)
        return results

    def with_codegen_naming_profiles(self, common_id: str, specific_id: str,
                                     domain: str):
        """Select and validate separate Common and Defs/SDO naming profiles.

        Only the returned catalog view exposes the composed legacy method API.
        The source documents and their naming sections stay independent.
        """
        if domain not in {'defs', 'sdo'}:
            raise error(D.INVALID_CODEGEN_NAMING_DOMAIN, domain=domain, supportedDomains='defs, sdo')
        if not common_id or not specific_id:
            raise error(D.MISSING_CODEGEN_PROFILE_SELECTION, domain=domain, commonProfileId=common_id, specializedProfileId=specific_id)
        family = ('DefsCodegenNameConventions' if domain == 'defs'
                  else 'SdoCodegenNameConventions')
        common = (self._config.get('CommonCodegenNameConventions', {})
                  .get('NameConventions', {}).get(common_id))
        specific = (self._config.get(family, {})
                    .get('NameConventions', {}).get(specific_id))
        if not isinstance(common, dict) or not isinstance(specific, dict):
            raise error(D.UNKNOWN_NAMING_PROFILE, profileId=common_id if not isinstance(common, dict) else specific_id, profileFamily='Common' if not isinstance(common, dict) else family)
        if specific.get('CommonNamingConvention') != common_id:
            raise error(D.INCOMPATIBLE_COMMON_NAMING_PROFILE, domain=domain, specializedProfileId=specific_id, selectedCommonProfileId=common_id, declaredCommonProfileId=specific.get('CommonNamingConvention'))
        common_roles = {'standard_getter', 'standard_setter', 'list_getter', 'set_getter',
                        'multi_mapped_list_key_synthetic_getter',
                        'multi_mapped_list_value_synthetic_getter',
                        'positional_item_synthetic_getter', 'const_container_interface', 'data_field_name_constant', 'semantic_field_name_constant', 'key_id_constant', 'enum_item_code_constant'}
        defs_roles = {'synthetic_property_type', 'synthetic_collection_item_type',
                      'synthetic_map_value_type', 'synthetic_positional_item_type',
                      'synthetic_choice_variant_type', 'synthetic_group_type',
                      'synthetic_inline_enum_type',
                      'string_enum_item', 'non_string_enum_item'}
        sdo_roles = {'raw_getter', 'raw_presence_checker_method', 'raw_unsetter', 'raw_empty_setter', 'raw_empty_checker_method', 'read_only_proxy_class',
                     'generic_field_type_parameter_name', 'generic_list_item_type_parameter_name'}
        shared = common.get('StructureNaming')
        special = specific.get('StructureNaming')
        if not isinstance(shared, dict) or not isinstance(special, dict):
            raise error(D.INVALID_CODEGEN_ROLE, domain=domain, profileId=common_id if not isinstance(shared, dict) else specific_id, role='StructureNaming', reason='expected mapping')
        for required_role in ('standard_getter', 'standard_setter'):
            if shared.get(required_role) is None:
                raise error(D.MISSING_REQUIRED_CODEGEN_ROLE, domain=domain, profileId=common_id, role=required_role)
        for profile_id, roles, allowed in ((common_id, shared, common_roles),
                                          (specific_id, special, defs_roles if domain == 'defs' else sdo_roles)):
            for role, value in roles.items():
                if role not in allowed or not isinstance(value, str) or not value.strip():
                    raise error(D.INVALID_CODEGEN_ROLE, domain=domain, profileId=profile_id,
                                role=role, reason=f'unknown role or invalid value: {value}')
        metadata = common.get('SchemaMetadataNaming', {})
        for suffix in ('url', 'identifier', 'version'):
            if (metadata.get('data_source_schema_' + suffix)
                    and not metadata.get('schema_source_schema_' + suffix)):
                raise error(D.MISSING_SOURCE_SCHEMA_METADATA_MAPPING, profileId=common_id, dataRole='data_source_schema_' + suffix, requiredSourceRole='schema_source_schema_' + suffix)
        combined = {'StructureNaming': {**shared, **special},
                    'SchemaMetadataNaming': dict(metadata)}
        result = AIcNameConventionCatalog(self._config, catalog_source=self._catalog_source)
        result._conventions[specific_id] = combined
        return result

    def _structure_branches(self, name_convention_id: str, structural_role_id: str) -> tuple[_Branch, ...]:
        reference = self.profile(name_convention_id).get('StructureNaming', {}).get(structural_role_id)
        if not isinstance(reference, str) or not reference:
            raise lookup(D.UNCONFIGURED_NAMING_ROLE, profileId=name_convention_id, role=structural_role_id)
        return self._branches(reference)

    def segments(self, name_convention_id: str, structural_role_id: str) -> tuple[dict, ...]:
        return self._linear(self._structure_branches(name_convention_id, structural_role_id), f"{name_convention_id}/{structural_role_id}")

    def _segment_pattern(self, segment: dict) -> str:
        kind = segment['Kind']
        if kind == 'constant_string':
            return re.escape(segment['Value'])
        if kind != 'variable':
            raise fatal(D.INVALID_NORMALIZED_SEGMENT, compositionId='<expanded>', segmentKind=kind, internalRepresentation=segment)
        expression = segment.get('Regexp')
        if expression is None:
            convention = segment['Convention']
            if convention not in self._variables:
                raise error(D.UNRESOLVED_VARIABLE_CONVENTION, location='<expanded>', variableName=segment.get('Name'), conventionId=convention)
            expression = self._variables[convention].get('Regexp')
            if not isinstance(expression, str) or not expression:
                raise error(D.INVALID_SEGMENT_FIELD_VALUE, location=convention, fieldName='Regexp',
                            actualValue=expression, expectedValue='nonempty string')
        expression = _NAMED_CAPTURE.sub(r'(?P<\1>', expression)
        return f"(?P<{segment['Name']}>{expression})"

    @staticmethod
    def _bounds(content: Any, location: str = 'Repeated composition') -> tuple[int, int | str]:
        if not isinstance(content, Mapping) or set(content) != {'MinOccurrences', 'MaxOccurrences'}:
            raise error(D.INVALID_REPETITION_CARDINALITY, location=location, minOccurrences=content.get('MinOccurrences') if isinstance(content, Mapping) else content, maxOccurrences=content.get('MaxOccurrences') if isinstance(content, Mapping) else content, reason='both bounds required')
        lo, hi = content['MinOccurrences'], content['MaxOccurrences']
        # Java Pattern accepts only signed 32-bit repetition bounds; use the same domain.
        if (type(lo) is not int or not 0 <= lo <= 2147483647
                or (hi != 'unbounded' and (type(hi) is not int or not lo <= hi <= 2147483647))):
            raise error(D.INVALID_REPETITION_CARDINALITY, location=location, minOccurrences=lo, maxOccurrences=hi, reason='invalid bounds')
        return lo, hi

    @staticmethod
    def _repeated(segments):
        return any('Repeat' in segment for segment in segments)

    @staticmethod
    def _flat(segments):
        return [item for segment in segments for item in segment.get('Repeat', (segment,))]

    def _capture(self, segments, match, composition):
        result = {k: AIcdSingleNameComponentValue(v) for k, v in match.groupdict().items() if v is not None}
        prefix = self._repeat_capture_prefix(segments) if self._repeated(segments) else ''
        for index, segment in enumerate(segments):
            if 'Repeat' not in segment:
                continue
            region = match.group(f'{prefix}{index}')
            result.pop(f'{prefix}{index}', None)
            pattern = self._compile(segment['Repeat'])
            lo, hi = self._bounds(segment['MultiValueContent'])
            hi = len(region) if hi == 'unbounded' else min(hi, len(region))
            # Dynamic programming over offsets and occurrence counts; retain at most two paths.
            states = {(0, 0): [()]}
            for start in range(len(region)):
                active = [(count, paths) for (offset, count), paths in states.items() if offset == start and count < hi]
                for end in range(start + 1, len(region) + 1):
                    if not active or not pattern.fullmatch(region[start:end]):
                        continue
                    for count, paths in active:
                        target = states.setdefault((end, count + 1), [])
                        target.extend((path + (end,) for path in paths[:2-len(target)]))
            solutions = [path for (offset, count), paths in states.items() if offset == len(region) and lo <= count <= hi for path in paths]
            if len(solutions) != 1:
                raise error(D.AMBIGUOUS_REPETITION_BOUNDARIES, compositionId=composition, inputName=region, expression=pattern.pattern)
            values = {name: [] for name in pattern.groupindex}
            start = 0
            for end in solutions[0]:
                occurrence = pattern.fullmatch(region[start:end])
                for name in values:
                    value = occurrence.group(name)
                    if value is None:
                        raise error(D.AMBIGUOUS_REPETITION_BOUNDARIES, compositionId=composition, inputName=region, expression=pattern.pattern)
                    values[name].append(value)
                start = end
            result.update({name: AIcdMultipleNameComponentValue(items) for name, items in values.items()})
        return result

    def _repeat_capture_prefix(self, segments) -> str:
        # Keep internal groups disjoint from user-defined and nested captures.
        names = {name for segment in segments for item in segment.get('Repeat', (segment,))
                 for name in re.findall(r'\(\?P<([A-Za-z][A-Za-z0-9_]*)>', self._segment_pattern(item))}
        prefix = 'RepeatBlock'
        while any(name.startswith(prefix) for name in names):
            prefix += 'X'
        return prefix

    def _compile(self, segments, composition_id="<expanded>") -> re.Pattern:
        """Capture a whole repeated region separately from its per-occurrence groups.

        The outer capture preserves the exact range for the second pass (N7c).
        Regex engines otherwise retain only the last named capture in a repetition.
        """
        parts = []
        prefix = self._repeat_capture_prefix(segments) if self._repeated(segments) else ''
        for index, segment in enumerate(segments):
            if 'Repeat' not in segment:
                parts.append(self._segment_pattern(segment))
                continue
            lo, hi = self._bounds(segment['MultiValueContent'])
            body = ''.join(self._segment_pattern(item) for item in segment['Repeat'])
            maximum = '' if hi == 'unbounded' else str(hi)
            parts.append(f'(?P<{prefix}{index}>(?:{body}){{{lo},{maximum}}})')
        expression = r'\A(?:' + ''.join(parts) + r')\Z'
        try:
            return re.compile(expression)
        except re.error as exc:
            # Only inspect group positions after the regex engine rejects a duplicate.
            if 'redefinition of group name' in str(exc):
                seen = {}
                for group in re.finditer(r'\(\?P<([A-Za-z][A-Za-z0-9_]*)>', expression):
                    name = group.group(1)
                    if name in seen:
                        raise error(D.DUPLICATE_CAPTURE_NAME, compositionId=composition_id, captureName=name,
                                    firstLocation=seen[name], secondLocation=group.start()) from exc
                    seen[name] = group.start()
            raise error(D.INVALID_REGULAR_EXPRESSION, location=composition_id, expression=expression, reason=str(exc), stage='composition') from exc

    def _compile_branches(self, branches, composition: str) -> tuple[_CompiledBranch, ...]:
        return tuple(_CompiledBranch(branch, self._compile(branch.segments, composition))
                     for branch in branches)

    def _structure_patterns(self, name_convention_id: str, structural_role_id: str) -> tuple[_CompiledBranch, ...]:
        return self._compile_branches(self._structure_branches(name_convention_id, structural_role_id),
                                      f'{name_convention_id}/{structural_role_id}')

    @staticmethod
    def _pattern_view(alternatives, composition: str) -> re.Pattern | _ChoicePattern:
        if len(alternatives) == 1:
            return alternatives[0].pattern
        return _ChoicePattern(alternatives, composition)

    def pattern(self, name_convention_id: str, structural_role_id: str) -> re.Pattern | _ChoicePattern:
        """Return a full-match view; a choice has independently compiled alternatives."""
        return self._pattern_view(self._structure_patterns(name_convention_id, structural_role_id),
                                  f'{name_convention_id}/{structural_role_id}')

    def filename_pattern(self, name_convention_id: str) -> re.Pattern | _ChoicePattern:
        if name_convention_id not in self._patterns:
            values = self.profile(name_convention_id).get('StructureNaming', {})
            if 'file_name_stem' not in values or 'file_name_suffix' not in values:
                raise error(D.INCOMPLETE_FILENAME_PROFILE, profileId=name_convention_id, missingRoles=sorted({'file_name_stem', 'file_name_suffix'} - values.keys()))
            branches = tuple(stem.then(suffix)
                             for stem in self._structure_branches(name_convention_id, 'file_name_stem')
                             for suffix in self._structure_branches(name_convention_id, 'file_name_suffix'))
            self._patterns[name_convention_id] = self._compile_branches(branches, name_convention_id)
        return self._pattern_view(self._patterns[name_convention_id], name_convention_id)

    def extract_variable_values(self, name_convention_id: str, structural_role_id: str, name_value: str) -> dict[str, AIiNameComponentValue]:
        return dict(self.extract_variable_values_with_conventions(name_convention_id, structural_role_id, name_value).components)

    def extract_variable_values_with_conventions(self, name_convention_id: str, structural_role_id: str, name_value: str) -> AIcdNameParseResult:
        composition = f'{name_convention_id}/{structural_role_id}'
        alternatives = self._structure_patterns(name_convention_id, structural_role_id)
        selected = _select_branch(alternatives, composition, name_value)
        if selected is None:
            raise error(D.NAME_DOES_NOT_MATCH, profileId=name_convention_id, structureRole=structural_role_id,
                        inputName=name_value, expression=self._pattern_view(alternatives, composition).pattern)
        item, match = selected
        components = self._capture(item.branch.segments, match, composition)
        ids = dict.fromkeys((name_convention_id,))
        for reference in item.branch.compositions:
            ids.update(dict.fromkeys(sorted(name for name, profile in self._conventions.items()
                                           if profile.get('StructureNaming', {}).get(structural_role_id) == reference)))
        return AIcdNameParseResult(components, tuple(ids))

    def is_name_value_matching_convention(self, name_convention_id: str, structural_role_id: str, name_value: str) -> bool:
        return self.pattern(name_convention_id, structural_role_id).fullmatch(name_value) is not None

    def recognize_filename(self, filename: str, allowed: set[str] | None = None) -> AIcdNameMatch | None:
        found = []
        for name, alternatives in self._patterns.items():
            if allowed is not None and name not in allowed:
                continue
            selected = _select_branch(alternatives, name, filename)
            if selected:
                found.append((name, *selected))
        if len(found) > 1:
            raise error(D.AMBIGUOUS_FILENAME, filename=filename, matchingProfiles=[item[0] for item in found])
        if not found:
            return None
        name, item, match = found[0]
        return AIcdNameMatch(name, self._capture(item.branch.segments, match, name))

    def clean(self, root: str | Path, allowed: set[str]) -> tuple[Path, ...]:
        root = Path(root).resolve()
        if not root.is_dir():
            return ()
        deleted = []
        for path in sorted(root.rglob('*')):
            if not path.is_file() or path.is_symlink():
                continue
            if self.recognize_filename(path.name, allowed) is not None:
                path.unlink()
                deleted.append(path)
        return tuple(deleted)

    def resolve_variable_convention_id(self, name_convention_id: str, structural_role_id: str, variable_name: str) -> str | None:
        conventions = set()
        for branch in self._structure_branches(name_convention_id, structural_role_id):
            convention = next((segment.get('Convention') for segment in self._flat(branch.segments)
                               if segment.get('Kind') == 'variable' and segment.get('Name') == variable_name), None)
            conventions.add(convention)
        if len(conventions) > 1:
            raise error(D.CHOICE_REQUIRES_BRANCH_SELECTION, compositionId=f'{name_convention_id}/{structural_role_id}',
                        operation=f'variable convention for {variable_name}')
        return next(iter(conventions))

    def compose_name_value(self, name_convention_id: str, structural_role_id: str,
                                variable_values: Mapping[str, AIiNameComponentValue],
                                source_variable_convention_ids: Mapping[str, str] | None = None) -> str:
        source_variable_convention_ids = source_variable_convention_ids or {}
        branches = self._structure_branches(name_convention_id, structural_role_id)
        if len(branches) == 1:
            return self._format_segments(branches[0].segments, variable_values, source_variable_convention_ids, name_convention_id, structural_role_id)
        successes, failures = [], []
        composition = f'{name_convention_id}/{structural_role_id}'
        for branch in branches:
            try:
                result = self._format_segments(branch.segments, variable_values, source_variable_convention_ids, name_convention_id, structural_role_id)
            except AIcNamingException as exc:
                if exc.diagnostic.definitionId not in {
                    D.MISSING_NAMING_VARIABLE, D.INVALID_COMPONENT_VALUE_KIND,
                    D.INVALID_NAMING_VARIABLE_VALUE, D.REPETITION_CARDINALITY_VIOLATION,
                    D.INCONSISTENT_PARALLEL_COLLECTION_LENGTHS, D.MISSING_CONVERSION_STYLE,
                }:
                    raise
                failures.append(f'{branch.decisions}: {exc}')
                continue
            names = {s['Name'] for s in self._flat(branch.segments) if s['Kind'] == 'variable'}
            successes.append((len(names & variable_values.keys()), branch.decisions, result))
        if not successes:
            raise error(D.NO_FORMATTABLE_CHOICE_VARIANT, compositionId=composition, alternativeFailures=failures)
        best = [item for item in successes if item[0] == max(x[0] for x in successes)]
        if len(best) != 1:
            raise error(D.AMBIGUOUS_CHOICE_FORMAT, compositionId=composition, matchingAlternatives=[x[1] for x in best])
        return best[0][2]

    def _format_segments(self, segments, variables, source_variable_convention_ids, name_convention_id, structural_role_id):
        parts = []
        for segment in segments:
            if 'Repeat' in segment:
                names = [item['Name'] for item in segment['Repeat'] if item['Kind'] == 'variable']
                collections = {}
                for name in names:
                    if name not in variables:
                        raise error(D.MISSING_NAMING_VARIABLE, variableName=name)
                    value = variables[name]
                    if not isinstance(value, AIcdMultipleNameComponentValue):
                        raise error(D.INVALID_COMPONENT_VALUE_KIND, variableName=name, expectedKind='multiple', actualKind='single')
                    collections[name] = value.values
                lengths = {name: len(items) for name, items in collections.items()}
                composition = f'{name_convention_id}/{structural_role_id}'
                if len(set(lengths.values())) != 1:
                    raise error(D.INCONSISTENT_PARALLEL_COLLECTION_LENGTHS, compositionId=composition, variableLengths=lengths)
                count = next(iter(lengths.values()))
                lo, hi = self._bounds(segment['MultiValueContent'])
                if count < lo or (hi != 'unbounded' and count > hi):
                    raise error(D.REPETITION_CARDINALITY_VIOLATION, compositionId=composition, actualOccurrences=count, minOccurrences=lo, maxOccurrences=hi)
                for i in range(count):
                    parts.append(self._format_segments(segment['Repeat'], {name: AIcdSingleNameComponentValue(items[i]) for name, items in collections.items()}, source_variable_convention_ids, name_convention_id, structural_role_id))
                continue
            if segment['Kind'] == 'constant_string':
                parts.append(segment['Value'])
                continue
            name = segment['Name']
            value = AIiNameComponentValue.require_single_value(variables, name)
            origin = source_variable_convention_ids.get(name)
            if origin and 'Convention' in segment:
                value = self.convert_variable_value_between_conventions(value, origin, segment['Convention'])
            if not self._capture_valid(segment, value):
                raise error(D.INVALID_NAMING_VARIABLE_VALUE, profileId=name_convention_id, structureRole=structural_role_id, variableName=name, actualValue=value, expression=self._segment_pattern(segment))
            parts.append(value)
        return ''.join(parts)

    def _capture_valid(self, segment: dict, value: str) -> bool:
        return re.fullmatch(self._segment_pattern(segment), value) is not None

    def convert_variable_value_between_conventions(self, variable_value: str, source_convention_id: str, target_convention_id: str) -> str:
        """Use declared lexical conversion styles, not profile names, to convert identifiers."""
        if source_convention_id == target_convention_id:
            return variable_value
        if source_convention_id not in self._variables or target_convention_id not in self._variables:
            raise lookup(D.UNKNOWN_LEXICAL_CONVENTION, sourceConventionId=source_convention_id, targetConventionId=target_convention_id,
                         unknownConventionId=source_convention_id if source_convention_id not in self._variables else target_convention_id)
        origin = self._variables[source_convention_id].get('ConversionStyle')
        destination = self._variables[target_convention_id].get('ConversionStyle')
        if not origin and not destination:
            return variable_value
        if not origin or not destination:
            raise error(D.MISSING_CONVERSION_STYLE, variableName='<conversion>', sourceConventionId=source_convention_id, targetConventionId=target_convention_id, sourceStyle=origin, targetStyle=destination)
        return self._convert_style(variable_value, origin, destination)

    @staticmethod
    def _convert_style(value: str, source_style: str, target_style: str) -> str:
        if source_style == 'optionally_qualified_lower_snake':
            if target_style == source_style:
                return value
            if target_style == 'upper_snake':
                return value.replace(':', '__').upper()
            words = re.split('[_:]', value)
        elif source_style.endswith('_snake'):
            words = re.split('_+', value)
        elif source_style.endswith('_kebab'):
            words = value.split('-')
        elif source_style.endswith('_camel'):
            words = _CAMEL_BOUNDARY.split(value)
        elif source_style.endswith('_flat'):
            words = [value]
        else:
            raise error(D.UNSUPPORTED_CONVERSION_STYLE, conversionStyle=source_style, conversionDirection='source')
        words = [word.lower() for word in words]
        if target_style == 'lower_flat':
            return ''.join(words)
        if target_style == 'upper_flat':
            return ''.join(words).upper()
        if target_style in ('lower_snake', 'optionally_qualified_lower_snake'):
            return '_'.join(words)
        if target_style == 'upper_snake':
            return '_'.join(words).upper()
        if target_style == 'lower_kebab':
            return '-'.join(words)
        if target_style == 'upper_kebab':
            return '-'.join(words).upper()
        if target_style in ('lower_camel', 'upper_camel'):
            return (words[0] if target_style == 'lower_camel' else words[0].capitalize()) + ''.join(w.capitalize() for w in words[1:])
        raise error(D.UNSUPPORTED_CONVERSION_STYLE, conversionStyle=target_style, conversionDirection='target')

    def convert(self, a_value: str, a_source_name_convention_id: str, a_target_catalog: AIcNameConventionCatalog,
                a_target_name_convention_id: str, a_structural_role: str, a_source_structural_role: str | None = None,
                a_target_convention_component_values: Mapping[str, AIiNameComponentValue] | None = None) -> str:
        loc_source_structural_role = a_source_structural_role or a_structural_role
        loc_composition = f'{a_source_name_convention_id}/{loc_source_structural_role}'
        loc_alternatives = self._structure_patterns(a_source_name_convention_id, loc_source_structural_role)
        loc_selected = _select_branch(loc_alternatives, loc_composition, a_value)
        if loc_selected is None:
            raise error(D.NAME_DOES_NOT_MATCH, profileId=a_source_name_convention_id, structureRole=loc_source_structural_role,
                        inputName=a_value, expression=self._pattern_view(loc_alternatives, loc_composition).pattern)
        loc_item, loc_match = loc_selected
        loc_values = self._capture(loc_item.branch.segments, loc_match, loc_composition)
        loc_origins = {s['Name']: s['Convention'] for s in self._flat(loc_item.branch.segments)
                       if s['Kind'] == 'variable' and 'Convention' in s}
        loc_explicit = dict(a_target_convention_component_values or {})
        loc_branches = a_target_catalog._structure_branches(a_target_name_convention_id, a_structural_role)
        loc_successes, loc_failures = [], []
        for loc_branch in loc_branches:
            try:
                loc_candidate = dict(loc_values)
                loc_candidate.update(loc_explicit)
                for loc_segment in self._flat(loc_branch.segments):
                    loc_name = loc_segment.get('Name')
                    loc_destination = loc_segment.get('Convention')
                    if loc_name in loc_explicit or loc_name not in loc_origins or loc_destination is None:
                        continue
                    loc_origin_style = self._variables[loc_origins[loc_name]].get('ConversionStyle')
                    loc_target_style = a_target_catalog._variables[loc_destination].get('ConversionStyle')
                    if loc_origin_style == loc_target_style:
                        continue
                    if not loc_origin_style or not loc_target_style:
                        raise error(D.MISSING_CONVERSION_STYLE, variableName=loc_name, sourceConventionId=loc_origins[loc_name], targetConventionId=loc_destination, sourceStyle=loc_origin_style, targetStyle=loc_target_style)
                    loc_component = loc_values[loc_name]
                    if isinstance(loc_component, AIcdMultipleNameComponentValue):
                        loc_candidate[loc_name] = AIcdMultipleNameComponentValue([self._convert_style(v, loc_origin_style, loc_target_style) for v in loc_component.values])
                    else:
                        loc_candidate[loc_name] = AIcdSingleNameComponentValue(self._convert_style(
                            AIiNameComponentValue.require_single_value(loc_values, loc_name), loc_origin_style, loc_target_style))
                loc_result = a_target_catalog._format_segments(loc_branch.segments, loc_candidate, {}, a_target_name_convention_id, a_structural_role)
            except AIcNamingException as loc_exc:
                if len(loc_branches) == 1 or loc_exc.diagnostic.definitionId not in {
                    D.MISSING_NAMING_VARIABLE, D.INVALID_COMPONENT_VALUE_KIND,
                    D.INVALID_NAMING_VARIABLE_VALUE, D.REPETITION_CARDINALITY_VIOLATION,
                    D.INCONSISTENT_PARALLEL_COLLECTION_LENGTHS, D.MISSING_CONVERSION_STYLE,
                }:
                    raise
                loc_failures.append(f'{loc_branch.decisions}: {loc_exc}')
                continue
            loc_names = {s['Name'] for s in self._flat(loc_branch.segments) if s['Kind'] == 'variable'}
            loc_successes.append((len(loc_names & loc_candidate.keys()), loc_branch.decisions, loc_result))
        loc_target_composition = f'{a_target_name_convention_id}/{a_structural_role}'
        if not loc_successes:
            raise error(D.NO_CONVERTIBLE_CHOICE_VARIANT, sourceCompositionId=loc_composition, targetCompositionId=loc_target_composition, inputName=a_value, alternativeFailures=loc_failures)
        loc_best = [x for x in loc_successes if x[0] == max(y[0] for y in loc_successes)]
        if len(loc_best) != 1:
            raise error(D.AMBIGUOUS_CHOICE_CONVERSION, sourceCompositionId=loc_composition, targetCompositionId=loc_target_composition, inputName=a_value, matchingAlternatives=[x[1] for x in loc_best])
        return loc_best[0][2]
