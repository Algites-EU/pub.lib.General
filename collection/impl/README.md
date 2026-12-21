# Collection implementations

Java and Python collection implementations. Existing public namespaces are preserved.

### Python read-only projections and Java parity

Read-only bounded and multi-mapped collections retain the same nominal
collection interfaces as their writable counterparts. Their index maps and
sublist views also implement `MutableMapping` and `MutableSequence`, respectively,
for parity with Java's `Map` and `List` interfaces. This does not grant write
access: mutating operations on these projections raise `TypeError`, including
removal through an index. Ordinary multi-mapped collections retain their
existing mutation semantics, including deletion through their index maps.
