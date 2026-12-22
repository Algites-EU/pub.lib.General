class AIxDuplicateSetItemException(ValueError):
    """A candidate set contains equal items."""

    def __init__(self, item: object, message: str = "Duplicate set item") -> None:
        super().__init__(message)
        self.item = item
