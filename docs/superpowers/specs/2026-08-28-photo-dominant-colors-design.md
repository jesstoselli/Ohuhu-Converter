# Photo Dominant Colors Design

## Goal

Allow a person to choose an existing image or take a new photo, extract up to eight dominant colors, and find the closest Ohuhu marker for each color. The feature extends the existing nearest-color area in Converter, remains fully offline, and does not persist the selected image.

## User Flow

The existing manual HEX search remains unchanged. A secondary **Use a photo** action appears in the same nearest-color section.

Tapping the action opens a bottom sheet with two sources:

- **Choose from gallery** opens the native Photos/Gallery picker.
- **Take a photo** opens the native camera flow.

After a source returns an image, the screen shows a rounded preview while analysis runs. The result is a horizontal list containing up to eight cards ordered by the dominance of the extracted source colors. Each card is clickable and opens the existing marker detail screen.

A card shows:

- a split swatch comparing the extracted photo color with the catalog color of the matched marker;
- the current Ohuhu code;
- the marker name.

No percentages are shown. The screen offers discreet actions to replace or remove the photo. Analysis always covers the complete image; cropping is outside this version.

## Platform Boundary

Common code owns UI state, image analysis, marker matching, and result rendering. Platform-specific code owns only native image acquisition and decoding.

The platform image source exposes a small common contract capable of launching Gallery/Photos or Camera and returning one normalized in-memory image. The returned value contains:

- an `ImageBitmap` suitable for the common preview;
- image dimensions;
- packed ARGB pixels for analysis.

Android uses the system visual-media picker for Gallery and the activity-result camera contract with a temporary content URI for Camera. Gallery selection does not request broad storage permission. Camera capture requests only the permission required by the platform and removes the temporary file after decoding.

iOS uses the native Photos picker and camera controller. Camera availability is checked before launch so simulators and devices without a camera receive localized feedback instead of a failed presentation. The chosen `UIImage` is rendered in its display orientation before pixel extraction.

No image is copied to app persistence, cloud storage, analytics, or the catalog.

## Image Preparation

Native decoding normalizes orientation and bounds the image size before it crosses into analysis. The preview may retain a larger bounded bitmap for visual quality, while analysis samples a reduced representation containing at most roughly 65,000 pixels. This keeps CPU and memory use predictable for large phone photos without changing the feature's eight-color resolution.

Pixels whose alpha is below 50 percent are excluded. If no usable pixels remain, analysis returns an invalid-image result.

Image preparation and dominant-color extraction run away from the UI thread. State exposes an explicit loading phase so the existing section remains responsive.

## Dominant-Color Extraction

The shared extractor uses deterministic median-cut quantization:

1. Read the reduced RGB pixel population.
2. Start with one color box containing all usable pixels.
3. Repeatedly split the box with the greatest `pixel count × largest channel range` score until eight boxes exist or no box can be meaningfully split.
4. Split along the RGB channel with the greatest range, around the population median.
5. Represent each final box by its pixel-weighted average RGB color and its pixel count.
6. Sort the resulting colors by descending pixel count.

Chromatic and neutral colors are treated equally. The output represents the most-used colors by proportion rather than preferring saturation. Similar pixels naturally belong to the same quantized group, avoiding the duplicate shades produced by a raw RGB histogram.

The extractor may return fewer than eight colors when the image contains fewer distinct usable groups.

## Marker Matching

Each extracted RGB value is converted to a normalized HEX color and passed through the existing CIE Lab/CIEDE2000 nearest-color engine. Only the closest marker is retained for each source color.

Extracted colors are processed in dominance order. If multiple extracted colors resolve to the same current Ohuhu marker, the first result is kept and later duplicates are discarded. The app does not substitute a second-choice marker, so the final list may contain fewer than eight cards.

The existing disclaimer about digital colors differing from ink on paper remains visible with photo results. Photo extraction does not automatically add markers to My Collection or the palette in progress; opening marker details retains the existing actions for those workflows.

## State and Lifecycle

Photo selection state is transient and scoped to the Converter screen state holder. It includes:

- source preview;
- analysis status;
- extracted source colors and matched markers;
- localized feedback reason when acquisition or decoding fails.

Canceling Gallery or Camera preserves the previous photo and results. Replacing a photo updates the preview only after a valid new image is decoded. Removing the photo clears the preview and photo-derived matches without changing the manual HEX query or its result.

The process survives normal Compose recomposition but does not need to survive app termination. The image and pixel buffer must not be serialized into saved state.

## Error Handling

- Gallery or Camera cancellation is silent and preserves the previous result.
- Camera permission denial shows a localized message and preserves current state.
- Camera unavailability shows a localized message.
- Decode, orientation-normalization, or pixel-read failure shows a generic localized image error.
- Images without usable pixels show the same invalid-image feedback.
- Analysis failure never modifies the manual HEX query or its matches.
- Temporary camera files are removed after success or failure when the platform owns them.

All user-facing strings are available in English and Portuguese.

## Testing

Shared tests cover:

- deterministic median-cut output for fixed pixel fixtures;
- ordering by pixel population;
- chromatic and neutral colors competing under the same rules;
- merging nearby shades into representative groups;
- fewer than eight distinct groups;
- transparent-pixel exclusion and an all-transparent image;
- conversion of extracted RGB colors to normalized HEX;
- marker matching in dominance order;
- duplicate matched-marker removal without substitution;
- state transitions for loading, success, cancellation, replacement, removal, and failure;
- preservation of manual HEX search state.

Platform verification covers Android and iOS compilation, native source availability, image orientation handling, temporary camera-file cleanup, and a manual smoke test for Gallery/Photos and Camera. Final verification runs all shared tests, Android debug APK assembly, and iOS device and simulator compilation.

## Out of Scope

- cropping or selecting a subsection of the image;
- displaying color percentages;
- manually choosing a pixel from the photo;
- editing, filtering, or correcting the image;
- automatic palette creation, saving, or collection changes;
- retaining photo history or storing source images.
