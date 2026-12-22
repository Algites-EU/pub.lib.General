"""Immutable URI reference with its original lexical representation."""
from dataclasses import dataclass
import re
from urllib.parse import urlsplit


@dataclass(frozen=True, eq=False)
class AIcUri:
    """A syntactically checked URI reference, absolute or relative.

    The original spelling is preserved for JSON, YAML and XML round trips.
    No network access, normalization or reference resolution is performed.

    Raises:
        TypeError: The supplied lexical value is not a string.
        ValueError: The supplied value has invalid URI reference syntax.
    """

    lexical: str

    def __post_init__(self) -> None:
        locValue = self.lexical
        if not isinstance(locValue, str):
            raise TypeError("URI requires a string")
        if (any(c.isspace() or ord(c) < 32 or ord(c) == 127 for c in locValue)
                or re.search(r'[<>"{}|\\^`]', locValue)
                or re.search(r'%(?![0-9a-fA-F]{2})', locValue)
                or locValue.count('#') > 1):
            raise ValueError(f"Invalid URI reference: {locValue!r}")
        locFirst = re.split(r'[/?#]', locValue, maxsplit=1)[0]
        if ':' in locFirst and not re.match(r'^[A-Za-z][A-Za-z0-9+.-]*:', locValue):
            raise ValueError(f"Invalid URI scheme: {locValue!r}")
        locParts = urlsplit(locValue)
        if locParts.scheme and not locValue[len(locParts.scheme) + 1:]:
            raise ValueError(f"Missing scheme-specific part: {locValue!r}")
        if '[' in locParts.path or ']' in locParts.path:
            if not (locParts.scheme and not locValue[len(locParts.scheme) + 1:].startswith('/')):
                raise ValueError(f"Invalid URI path: {locValue!r}")

    def _comparison_key(self) -> str:
        # URI equality is not URI normalization: dot segments and escaped
        # characters are retained. The scheme, server host and hexadecimal
        # escape digits are case-insensitive.
        locKey = re.sub(r'%[0-9a-fA-F]{2}', lambda aMatch: aMatch.group().upper(), self.lexical)
        locMatch = re.match(r'^([A-Za-z][A-Za-z0-9+.-]*):', locKey)
        if locMatch:
            locKey = locMatch.group(1).lower() + locKey[locMatch.end() - 1:]
        locAuthority = re.match(r'^(?:[A-Za-z][A-Za-z0-9+.-]*:)?//([^/?#]*)', locKey)
        if locAuthority:
            locRaw = locAuthority.group(1)
            locUser, locAt, locHostPort = locRaw.rpartition('@')
            locHost = re.fullmatch(r'(\[[^\]]+\]|[A-Za-z0-9.-]+)(:\d*)?', locHostPort)
            if locHost:
                locReplacement = locUser + locAt + locHost.group(1).lower() + (locHost.group(2) or '')
                locKey = locKey[:locAuthority.start(1)] + locReplacement + locKey[locAuthority.end(1):]
        return locKey

    def __eq__(self, aOther: object) -> bool:
        """Compare URI values without changing their serialized spelling."""
        if not isinstance(aOther, AIcUri):
            return NotImplemented
        return self._comparison_key() == aOther._comparison_key()

    def __hash__(self) -> int:
        """Hash the same URI components used for equality."""
        return hash(self._comparison_key())

    def __str__(self) -> str:
        """Return the unchanged lexical URI reference."""
        return self.lexical

    def isAbsolute(self) -> bool:
        """Return whether the reference has an explicit scheme."""
        return bool(re.match(r'^[A-Za-z][A-Za-z0-9+.-]*:', self.lexical))
