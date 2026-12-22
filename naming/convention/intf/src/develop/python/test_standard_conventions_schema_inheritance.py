"""Regressions for shared naming-convention schemas and their canonical identity."""

from __future__ import annotations

import json
from pathlib import Path

import jsonschema
import pytest
import referencing
import referencing.jsonschema
import yaml
from lxml import etree


MODULE = Path(__file__).resolve().parents[3]
SCHEMAS = MODULE / "src/product"
IDENTITY = "eu.algites.lib.naming.convention"


def definition(kind: str, stem: str) -> dict:
    """Read one checked-in JSONDEFS/YAMLDEFS definition, without generated files."""
    ext = "jsondef" if kind == "jsondefs" else "yamldef"
    source = SCHEMAS / kind / "eu/algites/lib/naming/convention" / (
        f"{stem}_1.{ext}.schema.json")
    return json.loads(source.read_text(encoding="utf-8"))


@pytest.mark.parametrize("kind", ["jsondefs", "yamldefs"])
def test_standard_catalog_only_references_shared_field_definitions(kind: str) -> None:
    """The standard catalog tightens presence, without copying nested structures."""
    common = definition(kind, "common-naming-conventions")
    standard = definition(kind, "standard-conventions")
    assert standard["allOf"] == [{"$ref": common["$id"]}]
    assert standard["required"] == ["VariableConventions"]
    for name, schema in standard["properties"].items():
        pointer = ("#/$defs/" if name in ("VariableConventions",)
                   else "#/properties/") + name
        assert schema == {"$ref": common["$id"] + pointer}
    for name in ("VariableConventions",):
        assert common["properties"][name] == {"$ref": "#/$defs/" + name}
        assert common["$defs"][name]["type"] == "object"
        section_schema = common["$defs"][name]
        assert section_schema["additionalProperties"] is False
        singular = name.removesuffix("s")
        entries = section_schema["properties"][singular]
        assert entries["type"] == "array"
        assert entries["items"] == {"$ref": "#/$defs/" + singular}
        assert common["$defs"][singular]["required"] == ["name", "Regexp"]
    assert standard["additionalProperties"] is False
    # Open naming bases are extended by other profiles. Explicit `true`
    # used to generate an untyped `Map<String,Object>` in Defs Codegen.
    # Omission retains JSON Schema's open-world default without declaring
    # a synthetic, non-semantic additionalProperties DataObject field.
    assert "additionalProperties" not in common
    assert common["x-algites-schema-id"] == IDENTITY + ".common-naming-conventions"
    assert standard["x-algites-schema-id"] == IDENTITY + ".standard-conventions"
    assert common["x-algites-schema-version"] == standard["x-algites-schema-version"] == 1


@pytest.mark.parametrize("kind", ["jsondefs", "yamldefs"])
def test_standard_catalog_requires_variable_section_but_common_does_not(kind: str) -> None:
    """A complete standard library is stricter than an independently extensible profile."""
    common = definition(kind, "common-naming-conventions")
    standard = definition(kind, "standard-conventions")
    registry = referencing.Registry().with_resource(
        common["$id"], referencing.Resource.from_contents(common,
            default_specification=referencing.jsonschema.DRAFT202012))
    standard_validator = jsonschema.Draft202012Validator(standard, registry=registry)
    common_validator = jsonschema.Draft202012Validator(common, registry=registry)
    catalog_path = SCHEMAS / "config/eu/algites/lib/naming/convention/standard-conventions.yml"
    catalog = yaml.safe_load(catalog_path.read_text(encoding="utf-8"))
    assert standard_validator.is_valid(catalog)
    assert not standard_validator.is_valid({})
    assert standard_validator.is_valid({"VariableConventions": {}})
    assert not standard_validator.is_valid({"VariableConventions": {}, "Unknown": 1})
    assert common_validator.is_valid({"VariableConventions": {
        "VariableConvention": [{"name": "v1", "Regexp": "[0-9]+"}]}})
    assert common_validator.is_valid({"StandardConventionsFile": "standard-conventions.yml"})
    assert not common_validator.is_valid({"VariableConventions": {"v1": {"Regexp": "[0-9]+"}}})


def test_xsd_restricts_shared_complex_type_without_repeated_shapes() -> None:
    """XML Schema 1.0 accepts required named sections on a restricted common type."""
    root = SCHEMAS / "xmldefs/eu/algites/lib/naming/convention"
    common = etree.parse(str(root / "common-naming-conventions_1.xsd"))
    standard = etree.parse(str(root / "standard-conventions_1.xsd"))
    etree.XMLSchema(common)
    etree.XMLSchema(standard)
    ns = {"xs": "http://www.w3.org/2001/XMLSchema"}
    restriction = standard.xpath("//xs:complexType[@name='StandardConventions']/xs:complexContent/xs:restriction", namespaces=ns)
    assert len(restriction) == 1
    assert restriction[0].get("base") == "common:CommonNamingConventions"
    sections = restriction[0].xpath("xs:sequence/xs:element", namespaces=ns)
    assert [item.get("name") for item in sections] == ["VariableConventions"]
    assert all(item.get("minOccurs") is None for item in sections)
    assert all(not item.xpath("xs:complexType", namespaces=ns) for item in sections)
    # Schema location/namespace URIs are independent of the logical x-algites-schema-id.
    # Check the exact canonical XSD publication identities and the cross-schema import.
    base = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/naming/convention/"
    assert common.getroot().get("targetNamespace") == base + "common-naming-conventions_1.xsd"
    assert standard.getroot().get("targetNamespace") == base + "standard-conventions_1.xsd"
    imports = standard.xpath("//xs:import[@namespace]", namespaces=ns)
    assert any(item.get("namespace") == common.getroot().get("targetNamespace")
               and item.get("schemaLocation") == "common-naming-conventions_1.xsd"
               for item in imports)


@pytest.mark.parametrize("kind", ["jsondefs", "yamldefs"])
def test_choice_resolution_kind_only_with_choice(kind: str) -> None:
    common = definition(kind, "common-naming-conventions")
    validator = jsonschema.Draft202012Validator(common)
    def valid(composition):
        return validator.is_valid({"NameCompositions": {"NameComposition": [
            {"NameCompositionId": "root", **composition}]}})
    choice = {"Choice": [{"Ref": "a"}, {"Ref": "b"}]}
    segments = {"Segments": [{"NameFragmentsSegmentReference": {"Ref": "a"}}]}
    assert valid(choice)
    assert valid(segments)
    for policy in ("unique_match", "first_match"):
        assert valid({**choice, "ChoiceResolutionKind": policy})
        assert not valid({**segments, "ChoiceResolutionKind": policy})
    assert not valid({**choice, "ChoiceResolutionKind": "unknown"})
    assert not valid({**choice, **segments})
    assert not valid({**choice, **segments, "ChoiceResolutionKind": "first_match"})
    assert not valid({**choice, "Segments": []})
    assert not valid({**choice, "Choice": [{"Ref": "a"}]})
    assert not valid({"Segments": []})
    assert not valid({"ChoiceResolutionKind": "first_match"})
    assert not valid({"Choice": {**choice, "ChoiceResolutionKind": "first_match"}})
    assert not valid({**choice, "Unexpected": True})
    assert not valid({})


def test_xsd_choice_resolution_kind_only_with_choice() -> None:
    source = SCHEMAS / "xmldefs/eu/algites/lib/naming/convention/common-naming-conventions_1.xsd"
    tree = etree.parse(str(source))
    ns = tree.getroot().get("targetNamespace")
    etree.SubElement(tree.getroot(), "{http://www.w3.org/2001/XMLSchema}element",
                     name="TestComposition", type="tns:NameComposition")
    validator = etree.XMLSchema(tree)
    def valid(content):
        return validator.validate(etree.fromstring(
            f'<t:TestComposition xmlns:t="{ns}" NameCompositionId="root">{content}</t:TestComposition>'))
    choice = "<Choice><Ref>a</Ref></Choice><Choice><Ref>b</Ref></Choice>"
    segments = "<Segments><NameFragmentsSegmentReference><Ref>a</Ref></NameFragmentsSegmentReference></Segments>"
    assert valid(choice)
    assert valid(segments)
    for policy in ("unique_match", "first_match"):
        field = f"<ChoiceResolutionKind>{policy}</ChoiceResolutionKind>"
        assert valid(field + choice)
        assert not valid(field + segments)
    assert not valid("<ChoiceResolutionKind>unknown</ChoiceResolutionKind>" + choice)
    assert not valid(segments + choice)
    assert not valid(segments + "<ChoiceResolutionKind>first_match</ChoiceResolutionKind>" + choice)
    assert not valid("<Choice><Ref>a</Ref></Choice>")
    assert not valid("<ChoiceResolutionKind>first_match</ChoiceResolutionKind>")
    assert not valid("<Choice><Choice><Ref>a</Ref></Choice><Choice><Ref>b</Ref></Choice></Choice>")
    assert not valid(choice + "<Unexpected/>")
    assert not valid("")
