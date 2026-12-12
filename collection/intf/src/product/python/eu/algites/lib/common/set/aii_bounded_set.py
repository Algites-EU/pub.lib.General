from abc import abstractmethod
from collections.abc import MutableSet
from typing import TypeVar
from eu.algites.lib.common.validation.aii_validatable import AIiValidatable
from eu.algites.lib.common.list.aicd_bounded_list_validation_issue import AIcdBoundedListValidationIssue

T = TypeVar("T")

class AIiBoundedSet(MutableSet[T], AIiValidatable[AIcdBoundedListValidationIssue]):
    """Insertion-ordered set with cardinality bounds."""
    def isReadOnly(self): return False
    @abstractmethod
    def getMinSize(self): ...
    @abstractmethod
    def getMaxSize(self): ...
    @abstractmethod
    def getMutationPolicy(self): ...
    @abstractmethod
    def modifyAtomically(self, aChange): ...
