# Optional Palette Harmonies Design

## Goal

Add optional analogous, complementary, and monochromatic generation to Palette while keeping the existing random generator as the default. Harmony generation must remain offline, respect set, style, collection, and lock constraints, and preserve enough randomness that repeated generations are useful.

## Palette Settings and Persistence

Add `PaletteHarmony` with `None`, `Analogous`, `Complementary`, and `Monochromatic`. `None` represents the current random behavior.

`PaletteSettings`, the persistent palette draft, and favorite palettes store the selected harmony. The serialized property defaults to `None`, so existing drafts and favorites remain compatible. Restoring a favorite restores its harmony along with size, style, set, and collection filtering.

Random palettes allow 3–8 colors. Active harmony modes allow 3–6 colors. A manually assembled palette may temporarily contain one or two colors, but it cannot be saved until it contains at least three.

When a harmony is selected, unlocked colors are cleared and sizes above six are clamped to six. If more than six colors are locked, the selection is rejected, the previous harmony remains active, and the UI shows a concise message. Manual additions respect the active maximum of six or eight colors.

## Generation Algorithm

All harmony calculations use the existing OKLCh-derived `ColorMetrics`.

The first palette position is the base color. If it is locked, it remains the base even when it falls outside the current filters. If it is unlocked or absent, the generator randomly selects a new base from the eligible pool after applying set, style, and collection filters.

For analogous and complementary modes, automatic base selection prefers a chromatic candidate when one is available. If a neutral first color is locked, the generator preserves it and uses tonal lightness/chroma variation instead of deriving unstable hue relationships from grey, black, or white.

Each unlocked position receives a harmonic target:

- **Analogous:** alternating hue offsets that expand gradually around the base, remaining within approximately 60 degrees on either side.
- **Complementary:** two clusters around the base hue and its 180-degree complement, with small offsets within each cluster to avoid visually repeated pairs.
- **Monochromatic:** hues close to the base, with targets distributed across lightness and chroma to create visible contrast.

The generator ranks eligible unique markers by distance to each target. It randomly chooses among the strongest candidates rather than always taking the single nearest marker. A diversity penalty avoids colors that are almost indistinguishable from already selected entries.

All locked positions remain untouched, even when they do not fit the ideal harmony. When filters leave few ideal candidates, the generator selects the nearest eligible colors without relaxing set, style, or collection restrictions. The existing insufficient-colors feedback remains applicable when the eligible pool cannot fill the requested size.

## Interface

The existing Palette selectors become a compact two-column grid:

```text
Palette size   | Color style
Harmony        | Set
```

Long values use a single line with ellipsis. The collection-only toggle remains full width below the grid. The Harmony selector displays Random, Analogous, Complementary, and Monochromatic, localized in Portuguese and English.

The size selector dynamically offers 3–8 for Random and 3–6 for harmony modes. Changing harmony does not generate automatically; the existing Generate action remains the explicit trigger. No additional base-color control is introduced: the existing lock on the first color controls whether the base is preserved.

Favorites do not gain extra visual metadata in their list or detail layout. Their stored harmony is restored when the palette is reused.

## Error Handling

- Reject harmony activation when more than six colors are locked, preserving current state and showing a snackbar.
- Disable favorite saving below three colors while retaining the existing state-layer validation.
- Keep locked colors and strict eligibility filters when the ideal harmony cannot be achieved.
- Continue showing the existing insufficient-colors message if fewer unique eligible markers exist than requested.

## Testing

Common tests cover:

- harmonic target generation and circular hue distance;
- analogous, complementary, and monochromatic output characteristics;
- preservation of all locked positions;
- base selection from the first locked or newly generated slot;
- set, style, and collection restrictions;
- uniqueness and approximate fallback behavior;
- dynamic 3–8 and 3–6 size limits;
- rejection with more than six locked colors;
- backward-compatible draft and favorite decoding;
- restoration of harmony from favorites.

Final verification runs the catalog tests, all shared Android/iOS tests, Android APK assembly, and iOS device compilation.
