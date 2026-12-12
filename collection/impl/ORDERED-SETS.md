# Ordered bounded sets

`AIiBoundedSet` and `AIiMultiMappedSet` have insertion-order iteration but
order-independent set equality. The mapped set extends the bounded set contract.
Both implementations use the existing list storage privately, inheriting its
cardinality and transactional index behavior. Adding an equal value leaves
membership unchanged. Bulk additions deduplicate in encounter order before
applying bounds. A map key collision between distinct values is still rejected
for unique key definitions. Group map values remain immutable ordered snapshots.

Python mutable sets are unhashable. Java uses the standard Set equality and
hashCode contract. Values need not be hashable for membership. Stored values
must not change equality so as to create duplicate membership; mutable SDO
value-equality tracking is not implemented by the collection alone.
