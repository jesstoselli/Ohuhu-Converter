from dataclasses import dataclass, field, fields
from enum import Enum
from typing import Any, Dict, List, Optional


class MarkerSystem(str, Enum):
    OHUHU_CURRENT = "ohuhu_current"
    OHUHU_FORMER = "ohuhu_former"
    COPIC = "copic"


class ReviewStatus(str, Enum):
    IMPORTED = "imported"
    VERIFIED = "verified"
    NEEDS_REVIEW = "needs_review"


class MatchQuality(str, Enum):
    UNSPECIFIED = "unspecified"
    APPROXIMATE = "approximate"


@dataclass(frozen=True)
class SourceLocator:
    document: str
    page: Optional[int] = None
    row: Optional[int] = None


@dataclass(frozen=True)
class MarkerIdentity:
    id: str
    system: MarkerSystem
    code: str
    name: Optional[str]
    review_status: ReviewStatus
    source_only: bool


@dataclass(frozen=True)
class Rgb:
    red: int
    green: int
    blue: int

    def as_tuple(self):
        return self.red, self.green, self.blue


@dataclass(frozen=True)
class Cmyk:
    cyan: int
    magenta: int
    yellow: int
    black: int


@dataclass(frozen=True)
class OhuhuColor:
    id: str
    current_marker_id: str
    former_marker_id: str
    hex: str
    rgb: Rgb
    cmyk: Cmyk
    brightness: float
    review_status: ReviewStatus


@dataclass(frozen=True)
class ColorMatch:
    id: str
    source_marker_id: str
    target_marker_id: str
    quality: MatchQuality
    source: SourceLocator
    review_status: ReviewStatus
    note: Optional[str] = None


@dataclass(frozen=True)
class MarkerSet:
    id: str
    name: str
    expected_size: int


@dataclass(frozen=True)
class MarkerSetMembership:
    marker_id: str
    set_id: str


@dataclass(frozen=True)
class CatalogMetadata:
    schema_version: int
    catalog_version: str
    generated_at: str
    source_summaries: List[Dict[str, Any]]


@dataclass(frozen=True)
class Catalog:
    metadata: CatalogMetadata
    markers: List[MarkerIdentity] = field(default_factory=list)
    ohuhu_colors: List[OhuhuColor] = field(default_factory=list)
    matches: List[ColorMatch] = field(default_factory=list)
    marker_sets: List[MarkerSet] = field(default_factory=list)
    set_memberships: List[MarkerSetMembership] = field(default_factory=list)

    def to_dict(self):
        return _json_value(self)


def _camel(name):
    head, *tail = name.split("_")
    return head + "".join(part.capitalize() for part in tail)


def _json_value(value):
    if isinstance(value, Enum):
        return value.value
    if hasattr(value, "__dataclass_fields__"):
        return {
            _camel(item.name): _json_value(getattr(value, item.name))
            for item in fields(value)
        }
    if isinstance(value, list):
        return [_json_value(item) for item in value]
    if isinstance(value, dict):
        return {key: _json_value(item) for key, item in value.items()}
    return value
