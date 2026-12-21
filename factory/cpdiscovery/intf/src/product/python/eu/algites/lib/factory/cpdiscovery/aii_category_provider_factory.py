from __future__ import annotations
from typing import Generic, TypeVar
from abc import ABC, abstractmethod
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta

I = TypeVar('I')
C = TypeVar('C')


class AIiCategoryProviderFactory(ABC, Generic[I, C], metaclass=AIcAbstractInterfaceMeta, abstract=True):
    @abstractmethod
    def get_implementation_interface_type(self) -> type[I]: ...

    @abstractmethod
    def get_context_interface_type(self) -> type[C]: ...

    @abstractmethod
    def create_instance(self, category: str, context: C) -> I: ...
