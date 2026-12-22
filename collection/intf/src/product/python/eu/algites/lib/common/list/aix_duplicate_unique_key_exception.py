class AIxDuplicateUniqueKeyException(ValueError):
    """A non-null unique index key would be duplicated."""

    def __init__(self, key_id: str, key_value: object) -> None:
        super().__init__(f"Duplicate unique key for {key_id}: {key_value!r}")
        self.key_id = key_id
        self.key_value = key_value
