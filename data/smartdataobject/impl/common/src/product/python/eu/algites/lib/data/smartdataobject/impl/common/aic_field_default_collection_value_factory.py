"""Standard lexical default for a typed bounded list."""
from eu.algites.lib.data.dataobject.aic_field_default_value_factory_context import AIcFieldDefaultValueFactoryContext
from eu.algites.lib.common.set.aii_bounded_set import AIiBoundedSet
from eu.algites.lib.common.set.aic_bounded_set import AIcBoundedSet
from typing import get_args, get_origin
from eu.algites.lib.common.techbase.scalar.aic_uri import AIcUri
from decimal import Decimal
from enum import Enum
from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
from eu.algites.lib.common.list.aic_bounded_list import AIcBoundedList
from eu.algites.lib.data.dataobject.aii_field_default_collection_value_factory import AIiFieldDefaultCollectionValueFactory
from eu.algites.lib.data.dataobject.aii_field_default_value_factory_context import AIiFieldDefaultValueFactoryContext
from eu.algites.lib.data.dataobject.aicd_field_default_value import AIcdFieldDefaultValue
from eu.algites.lib.factory.cpdiscovery.category_provider_factory import category_provider_factory
from .aic_field_default_scalar_value_factory import AIcFieldDefaultScalarValueFactory


@category_provider_factory(provider_id='algites-standard', categories=('default',))
class AIcFieldDefaultCollectionValueFactory(AIiFieldDefaultCollectionValueFactory):
    def get_implementation_interface_type(self) -> type[AIcdFieldDefaultValue]: return AIcdFieldDefaultValue
    def get_context_interface_type(self) -> type[AIiFieldDefaultValueFactoryContext]: return AIiFieldDefaultValueFactoryContext

    def create_instance(self, category: str, context: AIiFieldDefaultValueFactoryContext) -> AIcdFieldDefaultValue:
        if category != 'default':
            raise ValueError('Unsupported collection default category: ' + category)
        typ = context.getExpectedType()
        if get_origin(typ) not in (AIiBoundedList, AIiBoundedSet) or len(get_args(typ)) != 1:
            raise ValueError(f'Expected a typed bounded list: {typ}')
        item_type = get_args(typ)[0]
        if not isinstance(item_type, type) or not (item_type in (str, bool, int, float, Decimal, AIcUri) or issubclass(item_type, Enum)):
            raise ValueError(f'Expected scalar or enum list item: {item_type}')
        scalar = AIcFieldDefaultScalarValueFactory()
        result = AIcBoundedSet() if get_origin(typ) is AIiBoundedSet else AIcBoundedList()
        for argument in context.getDefaultArguments():
            value = scalar.create_instance(category,
                AIcFieldDefaultValueFactoryContext(item_type, (argument,))).value
            if isinstance(result, AIiBoundedSet):
                if not result.add(value):
                    raise ValueError("Duplicate set default item: " + argument)
            else:
                result.append(value)
        return AIcdFieldDefaultValue(result)
