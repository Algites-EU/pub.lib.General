import pytest
from eu.algites.lib.observation.catalog.impl.aicgd_observation_catalog_1 import AIcgdObservationCatalog_1
from eu.algites.lib.observation.catalog.impl.aicgd_observation_catalog_item_1 import AIcgdObservationCatalogItem_1
from eu.algites.lib.observation.catalog.impl.aicgd_observation_parameter_definition_1 import AIcgdObservationParameterDefinition_1
from eu.algites.lib.observation.catalog.aing_observation_parameter_type_1 import AIngObservationParameterType_1 as Kind
from eu.algites.lib.observation.catalog.aic_observation_catalog import AIcObservationCatalog


def catalog(aMessage='{Name}: {Count}', aHint='Use {Name}', aKind=Kind.INTEGER):
    locCatalog = AIcgdObservationCatalog_1()
    locCatalog.setId('test')
    locItem = AIcgdObservationCatalogItem_1()
    locItem.setId('item')
    locItem.setMessage(aMessage)
    if aHint is not None:
        locItem.setHint(aHint)
    for locName, locKind in [('Name', Kind.STRING), ('Count', aKind)]:
        locParam = AIcgdObservationParameterDefinition_1()
        locParam.setId(locName)
        locParam.setType(locKind)
        locItem.getParametersList().append(locParam)
    locCatalog.getItemsList().append(locItem)
    return locCatalog, locItem


def test_render_and_snapshot():
    locCatalog, locItem = catalog('{{{Name}}}: {Count}')
    locRuntime = AIcObservationCatalog(locCatalog)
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
        AIcObservationCatalog(catalog()[0]).create('item', aValues)


@pytest.mark.parametrize('aMessage', ['{Unknown}', '{Name', 'Name}', '{Name!r}'])
def test_invalid_template(aMessage):
    with pytest.raises(ValueError, match='Hint:'):
        AIcObservationCatalog(catalog(aMessage)[0])


def test_duplicate_ids():
    locCatalog, locItem = catalog()
    locCatalog.getItemsList().append(locItem)
    with pytest.raises(ValueError, match='duplicate catalog item'):
        AIcObservationCatalog(locCatalog)
    locCatalog.getItemsList().pop()
    locItem.getParametersList().append(locItem.getParametersList()[0])
    with pytest.raises(ValueError, match='duplicate parameter'):
        AIcObservationCatalog(locCatalog)


def test_optional_hint_and_unknown_item():
    locRuntime = AIcObservationCatalog(catalog(aHint=None)[0])
    assert locRuntime.create('item', {'Name':'a','Count':1}).hint is None
    with pytest.raises(ValueError, match='Unknown catalog item'):
        locRuntime.create('missing', {})


@pytest.mark.parametrize('aKind,aValue,aExpected', [(Kind.BOOLEAN, True, 'true'), (Kind.NUMBER, 1.25, '1.25'), (Kind.NUMBER, 2, '2')])
def test_types(aKind,aValue,aExpected):
    locRuntime = AIcObservationCatalog(catalog(aKind=aKind)[0])
    assert locRuntime.create('item', {'Name':'a','Count':aValue}).message == 'a: '+aExpected
