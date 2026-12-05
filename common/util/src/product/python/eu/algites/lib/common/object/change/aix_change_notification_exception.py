"""Failure during notification, after the mutation was already committed."""
class AIxChangeNotificationException(RuntimeError):
    def __init__(self, message: str, failures: list[Exception]) -> None:
        super().__init__(message)
        self.failures = tuple(failures)
