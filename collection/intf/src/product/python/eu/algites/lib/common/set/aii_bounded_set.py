from __future__ import annotations
from abc import abstractmethod
from collections.abc import Callable
from typing import TypeVar
from eu.algites.lib.common.validation.aii_validatable import AIiValidatable
from eu.algites.lib.common.list.aicd_bounded_list_validation_issue import AIcdBoundedListValidationIssue

T = TypeVar("T", covariant=True)

from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta

from eu.algites.lib.common.techbase.collection.aii_mutable_covariant_set import AIiMutableCovariantSet

class AIiBoundedSet(AIiMutableCovariantSet[T], AIiValidatable[AIcdBoundedListValidationIssue], metaclass=AIcAbstractInterfaceMeta, abstract=True):
    """Insertion-ordered set with cardinality bounds."""
    def isReadOnly(self): return False
    @abstractmethod
    def getMinSize(self): ...
    @abstractmethod
    def getMaxSize(self): ...
    @abstractmethod
    def getMutationPolicy(self): ...
    @abstractmethod
    def modifyAtomically(self, aChange: Callable[[AIiBoundedSet[T]], object]) -> None: ...
