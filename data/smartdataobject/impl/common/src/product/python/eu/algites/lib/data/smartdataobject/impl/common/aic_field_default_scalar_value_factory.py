"""Standard scalar default factory registered with CPDiscovery."""
from eu.algites.lib.common.techbase.scalar.aic_uri import AIcUri
from decimal import Decimal
from enum import Enum
from eu.algites.lib.data.dataobject.aii_field_default_scalar_value_factory import AIiFieldDefaultScalarValueFactory
from eu.algites.lib.data.dataobject.aii_field_default_value_factory_context import AIiFieldDefaultValueFactoryContext
from eu.algites.lib.data.dataobject.aicd_field_default_value import AIcdFieldDefaultValue
from eu.algites.lib.factory.cpdiscovery.category_provider_factory import category_provider_factory

def _parse_boolean(aValue: str) -> bool:
    locValue = aValue.strip().upper()
    if locValue in ('1', 'ON'):
        return True
    if locValue in ('0', 'OFF'):
        return False
    if locValue:
        locInitial = aValue.strip()[0].upper()
        if locInitial in ('T', 'Y', 'I', 'J', 'A', 'S', 'O', 'D'):
            return True
        if locInitial in ('F', 'N'):
            return False
    raise ValueError(f'Invalid Boolean default: {aValue!r}')


@category_provider_factory(provider_id='algites-standard', categories=('default',))
class AIcFieldDefaultScalarValueFactory(AIiFieldDefaultScalarValueFactory):
    def get_implementation_interface_type(self) -> type[AIcdFieldDefaultValue]: return AIcdFieldDefaultValue
    def get_context_interface_type(self) -> type[AIiFieldDefaultValueFactoryContext]: return AIiFieldDefaultValueFactoryContext

    def create_instance(self, category: str, context: AIiFieldDefaultValueFactoryContext) -> AIcdFieldDefaultValue:
        if category != 'default':
            raise ValueError('Unsupported scalar default category: ' + category)
        if context is None or len(context.getDefaultArguments()) != 1:
            raise ValueError('Scalar default requires exactly one lexical argument')
        text = context.getDefaultArguments()[0]
        typ = context.getExpectedType()
        if typ is str: result = text
        elif typ is AIcUri: result = AIcUri(text)
        elif typ is bool: result = _parse_boolean(text)
        elif typ is int: result = int(text)
        elif typ is float: result = float(text)
        elif typ is Decimal:
            result = Decimal(text)
            if not result.is_finite(): raise ValueError('Non-finite Decimal default: ' + text)
        elif isinstance(typ, type) and issubclass(typ, Enum):
            matches = []
            for item in typ:
                code = getattr(item, 'code', None)
                code = code() if callable(code) else code
                if isinstance(code, bool):
                    if code is _parse_boolean(text): matches.append(item)
                elif str(code) == text: matches.append(item)
            if len(matches) != 1: raise ValueError(f'Unknown enum code {text!r} for {typ}')
            result = matches[0]
        else: raise ValueError(f'Unsupported scalar default type: {typ}')
        return AIcdFieldDefaultValue(result)
