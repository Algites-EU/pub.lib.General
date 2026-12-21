"""Technology-neutral storage of explicitly declared Python decorator metadata."""
from threading import RLock
from typing import TypeVar
from weakref import WeakKeyDictionary

T = TypeVar("T")


class AIsAnnotationRegistry:
    """Store annotations by target and exact annotation type.

    Targets must be weak-referenceable, hashable and use identity equality.
    Annotation values must not keep their target alive, even indirectly.
    No inheritance or application-specific resolution is performed.
    """

    _annotations: WeakKeyDictionary[object, dict[type, object]] = WeakKeyDictionary()
    _lock = RLock()

    @staticmethod
    def registerAnnotation(aTarget: object, aAnnotation: object) -> None:
        """Register one annotation per exact type; reject duplicate declarations."""
        with AIsAnnotationRegistry._lock:
            locAnnotations = AIsAnnotationRegistry._annotations.setdefault(aTarget, {})
            locType = type(aAnnotation)
            if locType in locAnnotations:
                raise ValueError(f"Duplicate annotation: {locType.__qualname__}")
            locAnnotations[locType] = aAnnotation

    @staticmethod
    def getDeclaredAnnotation(aTarget: object, aAnnotationType: type[T]) -> T | None:
        """Return only a directly registered annotation of the exact type."""
        with AIsAnnotationRegistry._lock:
            try:
                locValue = AIsAnnotationRegistry._annotations.get(aTarget, {}).get(aAnnotationType)
            except TypeError:
                return None
            return locValue if isinstance(locValue, aAnnotationType) else None

    @staticmethod
    def getDeclaredAnnotations(aTarget: object) -> tuple[object, ...]:
        """Return an immutable snapshot in registration order."""
        with AIsAnnotationRegistry._lock:
            return tuple(AIsAnnotationRegistry._annotations.get(aTarget, {}).values())

    @staticmethod
    def isDeclaredAnnotationPresent(aTarget: object, aAnnotationType: type) -> bool:
        """Check direct registration, without traversing ancestors."""
        with AIsAnnotationRegistry._lock:
            return aAnnotationType in AIsAnnotationRegistry._annotations.get(aTarget, {})
