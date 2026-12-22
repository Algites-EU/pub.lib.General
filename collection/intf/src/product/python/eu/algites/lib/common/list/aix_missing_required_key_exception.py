class AIxMissingRequiredKeyException(ValueError):
    """A required index key could not be extracted."""

    def __init__(self, key_id: str) -> None:
        super().__init__(f"Missing required key from {key_id}")
        self.key_id = key_id
