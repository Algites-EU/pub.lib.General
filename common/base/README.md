# Common base contracts

Fundamental enum, assignment, change and validation contracts without internal
product dependencies. Java packages and Python module names are unchanged.
Common util exports this artifact as a product API dependency. Cloning contracts
and implementations are owned by object/cloning.

### Variant scalars

`AIiVariantScalar` is the shared immutable scalar choice. Java's nested
records distinguish strings, booleans, 32-bit and 64-bit integers,
arbitrary-precision integers, exact decimals and null. Its static factory
selects the smallest exact integral representation. Python uses frozen slotted
dataclasses with native integers and Decimal. Objects and collections are
rejected by the scalar factory.
