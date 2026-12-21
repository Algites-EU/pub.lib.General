import pytest
from eu.algites.lib.diagnostic.catalog.aing_lifecycle_status_1 import AIngLifecycleStatus_1
from eu.algites.lib.diagnostic.catalog.impl.aicgd_diagnostic_catalog_1 import AIcgdDiagnosticCatalog_1
from eu.algites.lib.diagnostic.catalog.impl.aicgd_diagnostic_information_definition_1 import AIcgdDiagnosticInformationDefinition_1
from eu.algites.lib.diagnostic.catalog.impl.aicgd_diagnostic_information_parameter_definition_1 import AIcgdDiagnosticInformationParameterDefinition_1
from eu.algites.lib.diagnostic.catalog.aing_diagnostic_information_parameter_type_1 import AIngDiagnosticInformationParameterType_1 as Kind
from eu.algites.lib.diagnostic.catalog.aic_diagnostic_catalog import AIcDiagnosticCatalog


def catalog(aMessage='{Name}: {Count}', aHint='Use {Name}', aKind=Kind.INTEGER):
    locCatalog = AIcgdDiagnosticCatalog_1()
    locCatalog.setId('test')
    locItem = AIcgdDiagnosticInformationDefinition_1()
    locItem.setId('item')
    locItem.setLifecycleStatus(AIngLifecycleStatus_1.ACTIVE)
    locItem.setMessage(aMessage)
    if aHint is not None:
        locItem.setHint(aHint)
    for locName, locKind in [('Name', Kind.STRING), ('Count', aKind)]:
        locParam = AIcgdDiagnosticInformationParameterDefinition_1()
        locParam.setId(locName)
        locParam.setType(locKind)
        locItem.getParametersList().append(locParam)
    locCatalog.getDefinitionsList().append(locItem)
    return locCatalog, locItem


def test_render_and_snapshot():
    locCatalog, locItem = catalog('{{{Name}}}: {Count}')
    locRuntime = AIcDiagnosticCatalog(locCatalog)
    locItem.setMessage('changed')
    locValues = {'Name': '$1{Count}', 'Count': 3}
    locResult = locRuntime.create('item', locValues)
    locValues['Count'] = 5
    assert locResult.message == '{$1{Count}}: 3'
    assert locResult.hint == 'Use $1{Count}'
    assert locResult.parameters['Count'] == 3
    with pytest.raises(TypeError):
        locResult.parameters['Count'] = 4


@pytest.mark.parametrize('aValues', [{'Name':'a'}, {'Name':'a','Count':True}, {'Name':'a','Count':1.2}, {'Name':'a','Count':1,'Extra':0}, {'Name':None,'Count':1}])
def test_invalid_values(aValues):
    with pytest.raises(ValueError, match='Hint:'):
        AIcDiagnosticCatalog(catalog()[0]).create('item', aValues)


@pytest.mark.parametrize('aMessage', ['{Unknown}', '{Name', 'Name}', '{Name!r}'])
def test_invalid_template(aMessage):
    with pytest.raises(ValueError, match='Hint:'):
        AIcDiagnosticCatalog(catalog(aMessage)[0])


def test_duplicate_ids():
    locCatalog, locItem = catalog()
    locCatalog.getDefinitionsList().append(locItem)
    with pytest.raises(ValueError, match='duplicate diagnostic information definition'):
        AIcDiagnosticCatalog(locCatalog)
    locCatalog.getDefinitionsList().pop()
    locItem.getParametersList().append(locItem.getParametersList()[0])
    with pytest.raises(ValueError, match='duplicate parameter'):
        AIcDiagnosticCatalog(locCatalog)


def test_optional_hint_and_unknown_item():
    locRuntime = AIcDiagnosticCatalog(catalog(aHint=None)[0])
    assert locRuntime.create('item', {'Name':'a','Count':1}).hint is None
    locMissing = locRuntime.create('missing', {'Count': 7})
    assert locMissing.definitionId == 'missing'
    assert locMissing.parameters == {'Count': 7}
    assert locMissing.message == f'*** catalog {locMissing.catalogId} does not contain the diagnostic item definition for code missing ***'
    assert locMissing.hint is None


@pytest.mark.parametrize('aKind,aValue,aExpected', [(Kind.BOOLEAN, True, 'true'), (Kind.NUMBER, 1.25, '1.25'), (Kind.NUMBER, 2, '2')])
def test_types(aKind,aValue,aExpected):
    locRuntime = AIcDiagnosticCatalog(catalog(aKind=aKind)[0])
    assert locRuntime.create('item', {'Name':'a','Count':aValue}).message == 'a: '+aExpected


def test_cpdiscovery_categories():
    from eu.algites.lib.diagnostic.catalog.aii_diagnostic_catalog_provider_factory import AIiDiagnosticCatalogProviderFactory
    from eu.algites.lib.diagnostic.catalog.aii_diagnostic_catalog import AIiDiagnosticCatalog
    from eu.algites.lib.factory.cpdiscovery.aii_category_provider_resolution_context import AIiCategoryProviderResolutionContext
    from eu.algites.lib.factory.cpdiscovery.category_provider_factory import category_provider_factory
    from eu.algites.lib.factory.cpdiscovery.impl.standard.aic_category_provider_registry import AIcCategoryProviderRegistry
    from eu.algites.lib.factory.cpdiscovery.aix_category_provider_unavailable_exception import AIxCategoryProviderUnavailableException

    @category_provider_factory(provider_id='algites-default', categories=('defs-warning', 'defs-error'))
    class Factory(AIiDiagnosticCatalogProviderFactory):
        def get_implementation_interface_type(self) -> type[AIiDiagnosticCatalog]:
            return AIiDiagnosticCatalog
        def get_context_interface_type(self) -> type[AIiCategoryProviderResolutionContext]:
            return AIiCategoryProviderResolutionContext
        def create_instance(self, category: str, context: AIiCategoryProviderResolutionContext) -> AIiDiagnosticCatalog:
            locModel, _ = catalog()
            locModel.setId(category)
            return AIcDiagnosticCatalog(locModel)

    locRegistry = AIcCategoryProviderRegistry()
    locRegistry.register_factories('test', (Factory(),))
    for locCategory in ('defs-warning', 'defs-error'):
        locCatalog = locRegistry.get_instance(AIiDiagnosticCatalogProviderFactory, locCategory, None, 'algites-default')
        locResult = locCatalog.create('item', {'Name': 'a', 'Count': 1})
        assert locResult.catalogId == locCategory
        assert locResult.definitionId == 'item'
    with pytest.raises(AIxCategoryProviderUnavailableException):
        locRegistry.get_instance(AIiDiagnosticCatalogProviderFactory, 'defs-info', None, 'algites-default')


def test_definition_lookup_snapshot():
    locCatalog, locItem = catalog()
    locItem.setNotice('Original notice')
    locItem.setIntroducedInVersion('1.0')
    locItem.getReplacedByDefinitionIdsList().append('successor')
    locItem.getParametersList()[0].setDescription('Original description')
    locSecond = AIcgdDiagnosticInformationDefinition_1()
    locSecond.setId('second')
    locSecond.setMessage('Second')
    locSecond.setLifecycleStatus(AIngLifecycleStatus_1.RETIRED)
    locCatalog.getDefinitionsList().append(locSecond)
    locRuntime = AIcDiagnosticCatalog(locCatalog)
    locRead = locRuntime.getDefinition('item')
    assert locRead is locRuntime.getDefinitions()[0]
    assert [locDefinition.getId() for locDefinition in locRuntime.getDefinitions()] == ['item', 'second']
    assert locRuntime.getDefinition('missing') is None
    assert locRuntime.getDefinition('second').getLifecycleStatus() is AIngLifecycleStatus_1.RETIRED
    locItem.setNotice('Changed')
    locItem.setMessage('Changed')
    locItem.getParametersList()[0].setDescription('Changed')
    locItem.getReplacedByDefinitionIdsList().clear()
    locCatalog.getDefinitionsList().clear()
    assert locRead.getNotice() == 'Original notice'
    assert locRead.getIntroducedInVersion() == '1.0'
    assert locRead.getParametersList()[0].getDescription() == 'Original description'
    assert list(locRead.getReplacedByDefinitionIdsList()) == ['successor']
    assert locRuntime.create('item', {'Name': 'a', 'Count': 1}).message == 'a: 1'
    assert not hasattr(locRead, 'setNotice')
    assert isinstance(locRuntime.getDefinitions(), tuple)
    with pytest.raises((TypeError, AttributeError, NotImplementedError)):
        locRead.getReplacedByDefinitionIdsList().append('changed')
    assert AIcDiagnosticCatalog(locCatalog).getDefinitions() == ()
