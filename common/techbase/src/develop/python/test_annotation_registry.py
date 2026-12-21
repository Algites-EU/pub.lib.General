"""Functional tests of generic annotation storage and object lifetime."""
import gc
import weakref
from concurrent.futures import ThreadPoolExecutor
from dataclasses import dataclass

import pytest

from eu.algites.lib.common.techbase.annotation.ais_annotation_registry import AIsAnnotationRegistry as Registry


@dataclass(frozen=True, slots=True)
class Label:
    text: str

    def __call__(self, target):
        Registry.registerAnnotation(target, self)
        return target


@dataclass(frozen=True, slots=True)
class Version:
    number: int


def test_direct_annotations_and_no_target_mutation():
    @Label("base")
    class Base:
        pass

    class Child(Base):
        pass

    before = dict(vars(Base))
    version = Version(1)
    Registry.registerAnnotation(Base, version)
    assert Registry.getDeclaredAnnotation(Base, Label) == Label("base")
    assert Registry.getDeclaredAnnotation(Base, Version) is version
    assert Registry.getDeclaredAnnotations(Base) == (Label("base"), version)
    assert Registry.isDeclaredAnnotationPresent(Base, Label)
    assert Registry.getDeclaredAnnotations(Child) == ()
    assert Registry.getDeclaredAnnotation(Child, Label) is None
    assert dict(vars(Base)) == before
    with pytest.raises(ValueError):
        Registry.registerAnnotation(Base, Label("duplicate"))
    assert Registry.getDeclaredAnnotation(Base, Label) == Label("base")


def test_class_function_and_metadata_are_released():
    class Metadata:
        pass

    def create():
        class Temporary:
            def method(self):
                pass
        metadata = Metadata()
        Registry.registerAnnotation(Temporary, metadata)
        Registry.registerAnnotation(Temporary.method, Label("method"))
        assert Registry.getDeclaredAnnotation(Temporary.method, Label) == Label("method")
        return weakref.ref(Temporary), weakref.ref(Temporary.method), weakref.ref(metadata)

    refs = create()
    gc.collect()
    assert all(reference() is None for reference in refs)


def test_concurrent_registration_and_reads():
    def run(index):
        def target():
            pass
        label = Label(str(index))
        Registry.registerAnnotation(target, label)
        assert Registry.getDeclaredAnnotation(target, Label) is label

    with ThreadPoolExecutor(max_workers=8) as pool:
        list(pool.map(run, range(100)))
