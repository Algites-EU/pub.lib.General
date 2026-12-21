"""Regression for incremental SDO configuration, independent of actual Codegen schemas."""
from __future__ import annotations

from enum import Enum
import pytest
from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
from eu.algites.lib.common.list.aii_multi_mapped_list import AIiMultiMappedList
from eu.algites.lib.common.set.aii_multi_mapped_set import AIiMultiMappedSet
from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField
from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_implementation_binding import AIaSmartDataObjectImplementationBinding
from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_binding_registry import AIcSmartDataObjectBindingRegistry
from eu.algites.lib.data.smartdataobject.impl.common.aic_sdo_property_path_assignment import AIcSdoPropertyPathAssignment
from eu.algites.lib.data.smartdataobject.impl.common.aic_sdo_property_path_value_assigner import AIcSdoPropertyPathValueAssigner
from eu.algites.lib.data.smartdataobject.impl.common.aic_sdo_command_line_binder import AIcSdoCommandLineBinder


class Tech(Enum):
    JVM = 'java'
    PY = 'python'

    def code(self): return self.value


class Directory(AIiDataObject):
    @AIaDataObjectField(dataFieldName='path')
    def getPath(self) -> str: ...
    @AIaDataObjectField(dataFieldName='maxDepth')
    def getMaxDepth(self) -> int: ...
    @AIaDataObjectField(dataFieldName='required')
    def getRequired(self) -> bool: ...


@AIaSmartDataObjectImplementationBinding(readContracts=(Directory,))
class DirectorySdo(AIcTypedSmartDataObject, Directory):
    def __init__(self): super().__init__()
    def getPath(self) -> str: return self.get_RawField('Path')
    def getMaxDepth(self) -> int: return self.get_RawField('MaxDepth')
    def getRequired(self) -> bool: return self.get_RawField('Required')


class Technology(AIiDataObject):
    @AIaDataObjectField()
    def getTechnologyKind(self) -> Tech: ...
    @AIaDataObjectField()
    def getBootstrapInputDirectories(self) -> AIiBoundedList[Directory]: ...


@AIaSmartDataObjectImplementationBinding(readContracts=(Technology,))
class TechnologySdo(AIcTypedSmartDataObject, Technology):
    def __init__(self): super().__init__()
    def getTechnologyKind(self) -> Tech: return self.get_RawField('TechnologyKind')
    def getBootstrapInputDirectories(self) -> AIiBoundedList[Directory]:
        return self.get_OrCreateCollectionField('BootstrapInputDirectories', False)


class Configuration(AIiDataObject):
    __key_definitions__ = {
        'TechnologyConfigurations': (('by-kind', ('TechnologyKind',), True),),
        'TechnologyList': (('by-kind', ('TechnologyKind',), True),),
    }

    @AIaDataObjectField()
    def getTechnologyConfigurations(self) -> AIiMultiMappedSet[Technology]: ...
    @AIaDataObjectField()
    def getTechnologyList(self) -> AIiMultiMappedList[Technology]: ...
    @AIaDataObjectField()
    def getCommonDirectory(self) -> Directory: ...
    @AIaDataObjectField()
    def getIncludes(self) -> AIiBoundedList[str]: ...


@AIaSmartDataObjectImplementationBinding(readContracts=(Configuration,))
class ConfigurationSdo(AIcTypedSmartDataObject, Configuration):
    def __init__(self): super().__init__()
    def getTechnologyConfigurations(self) -> AIiMultiMappedSet[Technology]:
        return self.get_OrCreateCollectionField('TechnologyConfigurations', True)
    def getTechnologyList(self) -> AIiMultiMappedList[Technology]:
        return self.get_OrCreateCollectionField('TechnologyList', True)
    def getCommonDirectory(self) -> Directory: return self.get_RawField('CommonDirectory')
    def getIncludes(self) -> AIiBoundedList[str]:
        return self.get_OrCreateCollectionField('Includes', False)


def registry():
    return (AIcSmartDataObjectBindingRegistry.builder()
            .register(ConfigurationSdo).register(TechnologySdo).register(DirectorySdo).build())


def test_cli_reuses_prefix_objects_and_typed_keys():
    binder = AIcSdoCommandLineBinder({'V1': ConfigurationSdo, 'V2': ConfigurationSdo}, registry())
    root = ConfigurationSdo()
    binder.bind('V1', root)
    prefix = '--V1:TechnologyConfigurations[java].BootstrapInputDirectories[0].'
    binder.acceptAll([prefix + 'Path=src/product/java.gen.boot', prefix + 'MaxDepth=2',
                      prefix + 'Required=true', prefix + 'Path=path=with=equals',
                      '--V1:TechnologyConfigurations[python].BootstrapInputDirectories[0].Path=py',
                      '--V2:CommonDirectory.Path=true'])
    assert binder.get('V1') is root
    assert binder.get('V2') is not root
    assert binder.get('V2').getCommonDirectory().getPath() == 'true'
    items = root.getTechnologyConfigurations()
    assert len(items) == 2
    java = items.map_by_key_id('by-kind')[Tech.JVM][0]
    directory = java.getBootstrapInputDirectories()[0]
    assert len(java.getBootstrapInputDirectories()) == 1
    assert directory.getPath() == 'path=with=equals'
    assert directory.getMaxDepth() == 2
    assert directory.getRequired() is True


def test_direct_map_and_failures():
    root = ConfigurationSdo()
    assigner = AIcSdoPropertyPathValueAssigner(registry())
    def assignment(value): return AIcSdoPropertyPathAssignment(root, value)
    assigner.assignAll({'CommonDirectory.Path': assignment('a'),
                        'TechnologyList[java].BootstrapInputDirectories[0].Path': assignment('b'),
                        'Includes[0]': assignment('*.xml')})
    assigner.assign('Includes[0]', assignment('*.json'))
    assert list(root.getIncludes()) == ['*.json']
    assert root.getTechnologyList()[0].getTechnologyKind() is Tech.JVM
    for path, value in [('Includes[2]', 'x'), ('CommonDirectory.path', 'x'),
                        ('CommonDirectory.MaxDepth', '1.5'), ('CommonDirectory.Required', 'maybe'),
                        ('TechnologyConfigurations[JVM].BootstrapInputDirectories[0].Path', 'x'),
                        ('TechnologyConfigurations[python].BootstrapInputDirectories[1].Path', 'x'),
                        ('TechnologyList[java].TechnologyKind', 'python'),
                        ('CommonDirectory..Path', 'x'), ('Includes[-1]', 'x')]:
        with pytest.raises(ValueError, match='Cannot assign SDO path'):
            assigner.assign(path, assignment(value))
    assert not root.isRawFieldPresent('TechnologyConfigurations')
    assert root.getTechnologyList()[0].getTechnologyKind() is Tech.JVM
    binder = AIcSdoCommandLineBinder({'V1': ConfigurationSdo}, registry())
    for argument in ('--V3:Includes[0]=x', '--V1:Includes[2]=x', '--V1:Includes[0]'):
        with pytest.raises(ValueError):
            binder.accept(argument)
    assert binder.get('V1') is None
