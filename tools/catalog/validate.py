import re
from collections import Counter
from dataclasses import dataclass
from typing import List

from tools.catalog.model import Catalog, MarkerSystem


@dataclass(frozen=True)
class ValidationReport:
    errors: List[str]
    warnings: List[str]

    @property
    def is_valid(self):
        return not self.errors


def validate_catalog(catalog: Catalog) -> ValidationReport:
    errors = []
    warnings = []

    if catalog.metadata.schema_version != 1:
        errors.append("unsupported-schema:%d" % catalog.metadata.schema_version)

    _unique_ids("marker", [item.id for item in catalog.markers], errors)
    _unique_ids("color", [item.id for item in catalog.ohuhu_colors], errors)
    _unique_ids("match", [item.id for item in catalog.matches], errors)
    _unique_ids("set", [item.id for item in catalog.marker_sets], errors)

    marker_ids = {item.id for item in catalog.markers}
    set_ids = {item.id for item in catalog.marker_sets}
    code_keys = [(item.system.value, item.code.strip().upper()) for item in catalog.markers]
    duplicates = [key for key, count in Counter(code_keys).items() if count > 1]
    for system, code in sorted(duplicates):
        errors.append("duplicate-code:%s:%s" % (system, code))

    for color in catalog.ohuhu_colors:
        if color.current_marker_id not in marker_ids:
            errors.append("dangling-color-current:%s" % color.current_marker_id)
        if color.former_marker_id not in marker_ids:
            errors.append("dangling-color-former:%s" % color.former_marker_id)
        rgb = color.rgb
        if not all(0 <= value <= 255 for value in rgb.as_tuple()):
            errors.append("invalid-rgb:%s" % color.id)
        if not re.fullmatch(r"#[0-9A-F]{6}", color.hex):
            errors.append("invalid-hex:%s" % color.id)
        elif color.hex != "#%02X%02X%02X" % rgb.as_tuple():
            errors.append("hex-rgb-mismatch:%s" % color.id)
        expected_brightness = 0.299 * rgb.red + 0.587 * rgb.green + 0.114 * rgb.blue
        if abs(color.brightness - expected_brightness) > 1e-9:
            errors.append("brightness-mismatch:%s" % color.id)
        cmyk = color.cmyk
        if not all(
            0 <= value <= 100
            for value in (cmyk.cyan, cmyk.magenta, cmyk.yellow, cmyk.black)
        ):
            errors.append("invalid-cmyk:%s" % color.id)

    edge_pairs = set()
    for match in catalog.matches:
        if match.source_marker_id not in marker_ids:
            errors.append("dangling-source:%s" % match.source_marker_id)
        if match.target_marker_id not in marker_ids:
            errors.append("dangling-target:%s" % match.target_marker_id)
        if not match.source.document.strip():
            errors.append("missing-match-source:%s" % match.id)
        pair = match.source_marker_id, match.target_marker_id
        if pair in edge_pairs:
            errors.append("duplicate-match-pair:%s:%s" % pair)
        edge_pairs.add(pair)

    membership_pairs = [(item.marker_id, item.set_id) for item in catalog.set_memberships]
    for pair, count in Counter(membership_pairs).items():
        if count > 1:
            errors.append("duplicate-set-membership:%s:%s" % pair)
    for marker_id, set_id in membership_pairs:
        if marker_id not in marker_ids:
            errors.append("dangling-set-marker:%s" % marker_id)
        elif not marker_id.startswith(MarkerSystem.OHUHU_CURRENT.value + ":"):
            errors.append("non-current-set-marker:%s" % marker_id)
        if set_id not in set_ids:
            errors.append("dangling-membership-set:%s" % set_id)

    counts = Counter(item.set_id for item in catalog.set_memberships)
    for marker_set in catalog.marker_sets:
        actual = counts[marker_set.id]
        if marker_set.expected_size <= 0:
            errors.append("invalid-set-size:%s:%d" % (marker_set.id, marker_set.expected_size))
        elif marker_set.expected_size != actual:
            errors.append(
                "set-size-mismatch:%s:%d:%d"
                % (marker_set.id, marker_set.expected_size, actual)
            )

    source_only = sorted(item.id for item in catalog.markers if item.source_only)
    if source_only:
        warnings.append("source-only-markers:%d" % len(source_only))
    non_reciprocal = sum((target, source) not in edge_pairs for source, target in edge_pairs)
    if non_reciprocal:
        warnings.append("non-reciprocal-matches:%d" % non_reciprocal)

    return ValidationReport(sorted(set(errors)), sorted(set(warnings)))


def _unique_ids(label, values, errors):
    for value, count in Counter(values).items():
        if count > 1:
            errors.append("duplicate-%s-id:%s" % (label, value))
