"""Format-independent roundtrip for immutable wrapped and embedded CHOICE."""
from dataclasses import dataclass
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_field_json_schema import AIaDataObjectFieldJsonSchema
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_field_yaml_schema import AIaDataObjectFieldYamlSchema
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_field_xml_schema import AIaDataObjectFieldXmlSchema
from eu.algites.lib.data.smartdataobject.impl.common.wire_format import wire_format
from enum import Enum
import pytest
from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField
from eu.algites.lib.data.dataobject.ain_field_presence_kind import AInFieldPresenceKind
from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_implementation_binding import AIaSmartDataObjectImplementationBinding

from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_binding_registry import AIcSmartDataObjectBindingRegistry
from eu.algites.lib.data.smartdataobject.impl.common.ais_smart_data_object_factory import AIsSmartDataObjectFactory
from eu.algites.lib.data.smartdataobject.impl.common.ais_smart_data_object_data_tree import AIsSmartDataObjectDataTree


class TechnologyKind(str, Enum):
    JAVA = 'java'
    PYTHON = 'python'
    def code(self): return self.value


class Full(AIiDataObject):
    @AIaDataObjectField(dataFieldName='Items')
    def getItems(self) -> AIiBoundedList[TechnologyKind]: ...


@AIaSmartDataObjectImplementationBinding(readContracts=(Full,))
class FullSDO(AIcTypedSmartDataObject, Full):
    def __init__(self, aMapping=None):
        super().__init__(aMapping)

    def getItems(self) -> AIiBoundedList[TechnologyKind]:
        return self.get_RawField('Items')


class Choice:
    __data_object_choice_variant_imports__ = (f'{__name__}:Ids', f'{__name__}:Complex')


@dataclass(frozen=True)
class Ids(Choice):
    field1: AIiBoundedList[TechnologyKind]
    @AIaDataObjectField(dataFieldName='TechnologyKindIds', order=0, presence=AInFieldPresenceKind.REQUIRED, allows_null=False)
    def getTechnologyKindIds(self) -> AIiBoundedList[TechnologyKind]: return self.field1


@dataclass(frozen=True)
class Complex(Choice):
    field1: Full
    @AIaDataObjectField(dataFieldName='TechnologyKinds', order=0, presence=AInFieldPresenceKind.REQUIRED, allows_null=False)
    def getTechnologyKinds(self) -> Full: return self.field1


class Artifact(AIiDataObject):
    @AIaDataObjectField(dataFieldName='Version')
    def getVersion(self) -> str: ...
    @AIaDataObjectFieldJsonSchema(embedded=True)
    @AIaDataObjectFieldXmlSchema(embedded=True)
    @AIaDataObjectField()
    def getSelection(self) -> Choice: ...


@AIaSmartDataObjectImplementationBinding(readContracts=(Artifact,))
class ArtifactSDO(AIcTypedSmartDataObject, Artifact):
    def __init__(self, aMapping=None):
        super().__init__(aMapping)

    def getVersion(self) -> str: return self.get_RawField('Version')
    def getSelection(self) -> Choice: return self.get_RawField('Selection')


class Wrapped(AIiDataObject):
    @AIaDataObjectField(dataFieldName='Selection')
    def getSelection(self) -> Choice: ...


@AIaSmartDataObjectImplementationBinding(readContracts=(Wrapped,))
class WrappedSDO(AIcTypedSmartDataObject, Wrapped):
    def __init__(self, aMapping=None):
        super().__init__(aMapping)

    def getSelection(self) -> Choice: return self.get_RawField('Selection')


@pytest.fixture
def registry():
    return (AIcSmartDataObjectBindingRegistry.builder().register(FullSDO)
            .register(ArtifactSDO).register(WrappedSDO).build())


@pytest.mark.parametrize('data,variant', [({'Version':'1','TechnologyKindIds':['java','python']},Ids),
    ({'Version':'1','TechnologyKinds':{'Items':['java']}},Complex),
    ({'Version':'1'},type(None)), ({'TechnologyKindIds':[]},Ids)])
def test_embedded_roundtrip(registry,data,variant):
    result=AIsSmartDataObjectFactory.fromData(Artifact,data,registry)
    selected=result.getSelection()
    assert type(selected) is variant
    if variant is Ids:
        assert all(isinstance(item,TechnologyKind) for item in selected.getTechnologyKindIds())
        assert selected.getTechnologyKindIds().isReadOnly()
    if variant is Complex:
        assert selected.getTechnologyKinds().getItems()[0] is TechnologyKind.JAVA
    output=AIsSmartDataObjectDataTree.toData(result,registry)
    assert output==data
    assert 'Selection' not in output
    if variant is Ids and data['TechnologyKindIds']:
        assert type(output['TechnologyKindIds'][0]) is str


@pytest.mark.parametrize('data', [
    {'TechnologyKindIds':['java'],'TechnologyKinds':{'Items':['java']}},
    {'TechnologyKindIds':['unknown']}, {'Selection':{'TechnologyKindIds':['java']}},
    {'Unexpected':True}, {'TechnologyKindIds':None},
])
def test_invalid_choice_rejected(registry,data):
    with pytest.raises((ValueError,TypeError)):
        AIsSmartDataObjectFactory.fromData(Artifact,data,registry)


def test_wrapped_choice_roundtrip(registry):
    data={'Selection':{'TechnologyKindIds':['python']}}
    result=AIsSmartDataObjectFactory.fromData(Wrapped,data,registry)
    assert type(result.getSelection()) is Ids
    assert AIsSmartDataObjectDataTree.toData(result,registry)==data

class Revision:
    __data_object_choice_variant_imports__ = (f'{__name__}:IntegerRevision', f'{__name__}:StringRevision')


@dataclass(frozen=True)
class IntegerRevision(Revision):
    value: int | None
    @AIaDataObjectField(dataFieldName='IntegerValue', order=0, presence=AInFieldPresenceKind.REQUIRED, allows_null=True)
    def getIntegerValue(self) -> int | None: return self.value


@dataclass(frozen=True)
class StringRevision(Revision):
    value: str
    @AIaDataObjectField(dataFieldName='StringValue', order=0, presence=AInFieldPresenceKind.REQUIRED, allows_null=False)
    def getStringValue(self) -> str: return self.value


class Revisions(AIiDataObject):
    @AIaDataObjectField(dataFieldName='Choice1', min_item_count=2, max_item_count=5)
    def getChoice1List(self) -> AIiBoundedList[Revision]: ...


@AIaSmartDataObjectImplementationBinding(readContracts=(Revisions,))
class RevisionsSDO(AIcTypedSmartDataObject, Revisions):
    def __init__(self, aMapping=None):
        super().__init__(aMapping)

    def getChoice1List(self) -> AIiBoundedList[Revision]: return self.get_RawField('Choice1List')


def test_nullable_selection_and_repeated_choices():
    registry = AIcSmartDataObjectBindingRegistry.builder().register(RevisionsSDO).build()
    data = {'Choice1': [{'IntegerValue': None}, {'StringValue': 'abc'}, {'IntegerValue': 5}]}
    result = AIsSmartDataObjectFactory.fromData(Revisions, data, registry)
    assert AIsSmartDataObjectDataTree.toData(result, registry) == data
    values = result.getChoice1List()
    assert (values.getMinSize(), values.getMaxSize()) == (2, 5)
    with pytest.raises(ValueError):
        AIsSmartDataObjectFactory.fromData(Revisions, {'Choice1': [{'IntegerValue': 1}]}, registry)
    with pytest.raises(ValueError):
        AIsSmartDataObjectFactory.fromData(Revisions, {'Choice1': [{'IntegerValue': 1}] * 6}, registry)
    with pytest.raises(ValueError):
        AIsSmartDataObjectFactory.fromData(Revisions, {'Choice1': [{'StringValue': None}] * 2}, registry)
