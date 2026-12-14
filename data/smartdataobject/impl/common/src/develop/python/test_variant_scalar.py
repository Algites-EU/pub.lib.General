"""Variant scalar representation, exact numeric kinds and metadata."""
from decimal import Decimal
from eu.algites.lib.common.scalar.aii_variant_scalar import AIiVariantScalar as Scalar
from eu.algites.lib.data.smartdataobject.impl.common.ais_sdo_value_metadata import resolve, Kind, NULL_TYPE

def test_scalar_factory():
    assert isinstance(Scalar.fromValue(True), Scalar.BooleanValue)
    assert isinstance(Scalar.fromValue(42), Scalar.IntegerValue)
    assert Scalar.fromValue(2**100).toWireValue() == 2**100
    value = Decimal('1.234567890123456789012345678901')
    assert Scalar.fromValue(value).toWireValue() == value
    assert Scalar.fromValue(None) is Scalar.fromValue(None)
    assert resolve(Scalar.fromValue(None)) is NULL_TYPE
    assert resolve(Scalar.fromValue(value)).getKind() is Kind.SCALAR
    try:
        Scalar.fromValue([])
    except TypeError:
        pass
    else:
        raise AssertionError('Collection accepted as scalar')
