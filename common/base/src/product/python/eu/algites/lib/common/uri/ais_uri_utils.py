"""Language-independent lexical extraction of URI naming components."""

import re

_HIERARCHICAL = re.compile(
    r"^[A-Za-z][A-Za-z0-9+.-]*://([^/?#]*)([^?#]*)(?:[?#].*)?$", re.DOTALL
)
_URN = re.compile(r"^urn:([^?#]*)(?:[?#].*)?$", re.IGNORECASE | re.ASCII | re.DOTALL)


def extract_identity_path_components(identifier: str) -> tuple[str, ...]:
    """Extract raw naming components, not a validated or lossless URI identity.

    Hierarchical identifiers use authority and slash-separated path; URNs use
    colon and dot separators. Empty components are omitted. Other identifiers
    are preserved. Escapes, suffixes and versions are not interpreted.
    """
    if not isinstance(identifier, str) or not identifier:
        raise ValueError("Identifier must not be null or empty")
    hierarchical = _HIERARCHICAL.fullmatch(identifier)
    urn = _URN.fullmatch(identifier)
    if hierarchical:
        parts = (hierarchical[1], *hierarchical[2].split("/"))
    elif urn:
        parts = re.split(r"[:.]", urn[1])
    else:
        parts = (identifier,)
    return tuple(part for part in parts if part) or (identifier,)
