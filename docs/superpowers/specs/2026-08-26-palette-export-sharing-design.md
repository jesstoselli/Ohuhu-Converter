# Palette Export and Sharing Design

## Goal

Allow a person to export any non-empty palette as a polished PNG, save it directly to Photos/Gallery, or share it through the native Android and iOS share interfaces. The feature works for both the persistent palette in progress and saved favorite palettes, remains fully offline, and preserves the current light Ohuhu visual identity.

## User Experience

An export/share icon appears in two places:

- the palette-in-progress screen whenever it contains at least one color;
- the favorite-palette detail screen whenever the favorite resolves to at least one color.

Tapping the icon opens a modal bottom sheet with two localized actions:

- `Save image` / `Salvar imagem`;
- `Share image` / `Compartilhar imagem`.

The sheet remains understandable through text labels and accessible descriptions rather than relying on icons alone. A successful save shows localized confirmation. Permission denial, rendering failure, save failure, and sharing failure show concise localized feedback without crashing or losing the palette.

The palette in progress uses the localized default title `My Ohuhu Palette` / `Minha paleta Ohuhu`. A favorite uses its current display name, including its automatic localized name when no custom name exists.

## Exported Image

The renderer creates a deterministic 1080 by 1350 pixel PNG in a 4:5 portrait ratio. The composition contains:

1. a restrained Ohuhu logo and palette title;
2. a prominent ordered color strip;
3. one to eight marker entries arranged in two columns, each with its swatch, current Ohuhu code, and marker name;
4. a short localized footer noting that digital colors may differ from ink on paper.

The image uses the app's warm beige background, dark neutral text, and Ohuhu green accent. Text and spacing remain fixed in pixel coordinates so the export does not depend on device density, screen size, scroll position, or current UI state.

Generated filenames use a sanitized palette title and a PNG extension, for example `ohuhu-palette-palette-1.png`. Empty or fully stripped titles fall back to `ohuhu-palette.png`.

## Architecture

A common palette-export model contains only the data required by the image: localized title, localized disclaimer, and the ordered `PaletteEntry` values. A common offscreen Compose Canvas renderer converts that model into a fixed-size `ImageBitmap`. Rendering is independent from screen capture, device dimensions, and platform storage responsibilities.

A small common platform boundary exposes two operations:

- encode and save the bitmap as PNG in the platform photo library;
- encode and share the bitmap as PNG through the native share interface.

Android and iOS provide `actual` implementations. The app creates one remembered exporter and passes save/share callbacks into the palette and favorite-detail screens. UI code owns bottom-sheet visibility and user feedback; rendering and platform I/O stay outside composables.

## Platform Behavior

### Android

Saving inserts the PNG into the device image collection through `MediaStore`, using an Ohuhu Converter album path when supported. Sharing writes a short-lived PNG into the app cache, exposes it through `FileProvider`, and launches an `ACTION_SEND` chooser with read permission granted to receivers. Temporary share files may be replaced or cleaned on later shares.

### iOS

Saving requests photo-library add permission when required and writes the PNG to Photos. Sharing creates a temporary PNG and presents `UIActivityViewController` from the active view controller, with iPad popover configuration when applicable. Temporary files exist only as long as required for the native share flow.

Neither platform requires network access.

## State and Error Handling

Export is unavailable for an empty palette. Rendering occurs when the person chooses save or share, so the exported image always reflects the visible ordered palette and current favorite name.

Results are represented as explicit success, permission-denied, rendering-failure, and platform-failure outcomes. The UI maps them to localized snackbar or bottom-sheet feedback. A failure does not mutate the palette, favorite, collection, or draft persistence.

Only one export action runs at a time. Repeated taps while an operation is running are ignored or disabled, and the UI shows progress in the selected action.

## Testing and Validation

Common tests cover:

- deterministic 1080 by 1350 bitmap layout;
- a valid platform-encoded PNG signature and successful decoding;
- preservation of marker order for one through eight colors;
- inclusion of the requested localized title and marker content in the render model;
- filename sanitization and fallback behavior;
- explicit result mapping for save and share failures.

Platform validation covers Android compilation and debug APK assembly, iOS simulator compilation, photo-library save integration, native sharing, permission denial, and temporary-file handling. Manual visual checks cover one-, two-, five-, and eight-color images in English and Portuguese.

## Out of Scope

- choosing alternate templates, sizes, or file formats;
- editing image content before export;
- exporting individual markers;
- cloud upload, public links, or online accounts;
- adding the future photo color-picker feature to Converter.
