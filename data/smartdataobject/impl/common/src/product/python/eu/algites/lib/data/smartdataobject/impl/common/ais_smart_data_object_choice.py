"""Explicit immutable CHOICE contracts shared by JSON/YAML data-tree codecs.

Only variants declared by the generated contract are considered. No class names
are inferred from incoming property names, and no registry implementation is
required for the immutable variant itself.
"""
from eu.algites.lib.common.techbase.annotation.ais_annotation_registry import AIsAnnotationRegistry
from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_field_json_schema import AIaDataObjectFieldJsonSchema
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_field_xml_schema import AIaDataObjectFieldXmlSchema
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_field_yaml_schema import AIaDataObjectFieldYamlSchema
from dataclasses import fields, is_dataclass
from importlib import import_module
from collections.abc import Mapping
from typing import get_type_hints, get_args
from decimal import Decimal
from enum import Enum
from eu.algites.lib.common.techbase.scalar.aic_uri import AIcUri
from .wire_format import current_format

from eu.algites.lib.data.dataobject.ain_field_presence_kind import AInFieldPresenceKind


def import_declared_type(aReference):
    locModule, locSeparator, locName = aReference.partition(':')
    if not locSeparator or not locModule or not locName:
        raise ValueError('Invalid generated type reference: ' + repr(aReference))
    locType = getattr(import_module(locModule), locName)
    if not isinstance(locType, type):
        raise TypeError('Generated type reference is not a class: ' + aReference)
    return locType


def choice_variants(aContract):
    """Return the explicitly declared variants of a closed choice, or ()."""
    locDeclarations = aContract.__dict__.get('__data_object_choice_variant_imports__', ())
    locVariants = tuple(import_declared_type(aRef) for aRef in locDeclarations)
    if len(set(locVariants)) != len(locVariants) or any(
            not issubclass(aVariant, aContract) or not is_dataclass(aVariant)
            or not aVariant.__dataclass_params__.frozen for aVariant in locVariants):
        raise ValueError('Invalid immutable CHOICE variants: ' + repr(aContract))
    return locVariants


def variant_fields(aVariant):
    """Map explicitly annotated getters to dataclass constructor positions."""
    locFields = []
    for locGetter in aVariant.__dict__.values():
        locDefinition = AIsAnnotationRegistry.getDeclaredAnnotation(locGetter, AIaDataObjectField)
        if locDefinition is None:
            continue
        if not locDefinition.dataFieldName:
            raise ValueError('CHOICE variant requires named wire properties: ' + repr(aVariant))
        locFields.append((locDefinition, locGetter))
    locFields.sort(key=lambda aField: aField[0].order)
    if ([aField[0].order for aField in locFields] != list(range(len(fields(aVariant))))
            or len({aField[0].dataFieldName for aField in locFields}) != len(locFields)):
        raise ValueError('Incomplete or ambiguous CHOICE component metadata: ' + repr(aVariant))
    return locFields


def choice_names(aContract):
    return {aDef.dataFieldName for aVariant in choice_variants(aContract)
            for aDef, _ in variant_fields(aVariant)}


def choice_contract(aValue):
    locType = type(aValue)
    return next((aBase for aBase in locType.__mro__[1:]
                 if locType in choice_variants(aBase)), None)


def is_transparent(aVariant):
    return bool(getattr(AIsAnnotationRegistry.getDeclaredAnnotation(aVariant, {'json': AIaDataObjectFieldJsonSchema, 'yaml': AIaDataObjectFieldYamlSchema, 'xml': AIaDataObjectFieldXmlSchema}[current_format.get()]), 'embedded', False))


def transparent_field(aVariant):
    locFields = variant_fields(aVariant)
    if len(locFields) != 1:
        raise ValueError('Embedded CHOICE alternative must have one component')
    return locFields[0]


def _is_uri(aValue):
    try:
        AIcUri(aValue)
        return True
    except (TypeError, ValueError):
        return False


def select_transparent_variant(aContract, aValue):
    locMatches = []
    for locVariant in choice_variants(aContract):
        if not is_transparent(locVariant):
            continue
        _, getter = transparent_field(locVariant)
        typ = variant_return_type(locVariant, getter)
        types = get_args(typ) or (typ,)
        if any((type(aValue) is str and (t is str or isinstance(t, type) and issubclass(t, Enum)))
               or (type(aValue) is str and t is AIcUri and _is_uri(aValue))
               or (type(aValue) is bool and t is bool)
               or (type(aValue) in (int, float, Decimal) and t in (int, float, Decimal))
               for t in types):
            locMatches.append(locVariant)
    if len(locMatches) != 1:
        raise ValueError('Expected exactly one transparent CHOICE alternative')
    return locMatches[0]


def select_variant(aContract, aData):
    if not isinstance(aData, Mapping):
        raise ValueError('CHOICE requires an object: ' + repr(aContract))
    locKeys = set(aData)
    locCandidates = []
    for locVariant in choice_variants(aContract):
        if is_transparent(locVariant):
            continue
        locFields = variant_fields(locVariant)
        locAllowed = {aDef.dataFieldName for aDef, _ in locFields}
        locRequired = {aDef.dataFieldName for aDef, _ in locFields
                       if aDef.presence is AInFieldPresenceKind.REQUIRED}
        if locRequired <= locKeys <= locAllowed:
            locCandidates.append(locVariant)
    if len(locCandidates) != 1:
        raise ValueError('Expected exactly one CHOICE variant for ' + repr(aContract)
                         + '; supplied fields: ' + repr(sorted(locKeys)))
    return locCandidates[0]


def declared_type_namespace(aOwner, aReferenced):
    """Resolve only explicit, referenced lazy imports on the contract hierarchy."""
    locTypes = {}
    for locBase in reversed(aOwner.__mro__):
        for locName, locRef in locBase.__dict__.get('__data_object_type_imports__', {}).items():
            if locName in aReferenced:
                locTypes[locName] = import_declared_type(locRef)
    return locTypes


def variant_return_type(aVariant, aGetter):
    import re
    locReferenced = set(re.findall(r'\b[A-Za-z_]\w*\b', str(aGetter.__annotations__.get('return', ''))))
    return get_type_hints(aGetter, localns=declared_type_namespace(aVariant, locReferenced))['return']
