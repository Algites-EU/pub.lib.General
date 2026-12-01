"""Persistent path segments: each ancestor prepends one node, with no strings joined."""
from __future__ import annotations

class AIcdSdoChangePath:
    __slots__ = ('owner', 'segment', 'tail')

    def __init__(self, owner: object, segment: str | int,
                 tail: AIcdSdoChangePath | None = None):
        self.owner, self.segment, self.tail = owner, segment, tail

    def containsOwner(self, owner: object) -> bool:
        node: AIcdSdoChangePath | None = self
        while node is not None:
            if node.owner is owner:
                return True
            node = node.tail
        return False

    def prepend(self, owner: object, segment: str | int) -> AIcdSdoChangePath | None:
        if self.containsOwner(owner):
            return None
        return AIcdSdoChangePath(owner, segment, self)

    def getSegments(self) -> tuple[str | int, ...]:
        parts = []
        node: AIcdSdoChangePath | None = self
        while node is not None:
            parts.append(node.segment)
            node = node.tail
        return tuple(parts)

    def __str__(self):
        text = ''
        for part in self.getSegments():
            text += f'[{part}]' if isinstance(part, int) else ('.' if text else '') + part
        return text
