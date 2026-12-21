"""Parse semantic field paths, retaining collection selectors as literal text."""
from dataclasses import dataclass
import re


@dataclass(frozen=True)
class Segment:
    field: str
    selector: str | None


class AIcSdoPropertyPathParser:
    _segment = re.compile(r'([^\s.\[\]=:]+)(?:\[([^\[\]=]+)\])?')

    @staticmethod
    def parse(aPath: str) -> tuple[Segment, ...]:
        if not isinstance(aPath, str) or not aPath:
            raise ValueError('Empty SDO path')
        result = []
        start = 0
        while start < len(aPath):
            match = AIcSdoPropertyPathParser._segment.match(aPath, start)
            if not match:
                break
            result.append(Segment(*match.groups()))
            start = match.end()
            if start == len(aPath):
                return tuple(result)
            if aPath[start] != '.':
                break
            start += 1
        raise ValueError('Invalid SDO path: ' + aPath)
