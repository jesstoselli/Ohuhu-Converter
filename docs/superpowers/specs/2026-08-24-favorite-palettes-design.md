# Favorite Palettes Design

## Goal

Allow people to save, revisit, reuse, and remove complete Ohuhu palettes entirely offline on Android and iOS. Individual marker favorites are intentionally out of scope.

## User experience

The bottom navigation gains a third `Favorites` tab after `Palette`. A generated palette shows a `Save` action. Saving opens a dialog where the name is optional; an empty name receives the next automatic localized name, such as `Palette 1`.

Favorites displays saved palettes as cards containing the name, color count, and an ordered strip of their colors. Selecting a card opens a dedicated detail screen with its colors and marker codes, a `Use in Palette` action, and a delete action. Deletion always requires confirmation.

`Use in Palette` restores the original palette size, style, set, and ordered colors, marks every restored color as locked, switches to the Palette tab, and leaves further generation under the user's control.

## Persistence

A common `FavoritePaletteRepository` owns the JSON contract and favorite operations. A small platform `KeyValueStore` uses `SharedPreferences` on Android and `NSUserDefaults` on iOS through `expect`/`actual` implementations. No new persistence dependency is required.

Each stored favorite contains:

- stable generated ID;
- stored display name;
- ordered current Ohuhu marker IDs;
- palette size, style, and optional set ID;
- creation timestamp used for stable newest-first ordering.

The repository writes a versioned JSON envelope containing `schemaVersion = 1` and the complete collection after each mutation. Preferences/UserDefaults provide replacement of the stored value as a single operation. The expected collection is small, so a database and migrations are unnecessary for this version.

## Rules

- Only complete palettes can be saved.
- The same set of marker IDs cannot be saved twice, regardless of order or name.
- Repeated names are allowed.
- Automatic names are sequential and avoid collision with existing automatic names.
- Missing catalog markers are skipped when an old favorite is loaded; a favorite with no valid markers is not shown.
- Invalid stored JSON or an unsupported schema version produces an empty favorites state without preventing the rest of the app from loading.

## State and navigation

`FavoritesStateHolder` exposes the list, selected favorite, save result, and removal operations. The app creates one repository and holder for the process lifetime. Successful mutations update Compose state immediately after persistence succeeds.

The root navigation remains responsible for `Converter`, `Palette`, and `Favorites`. Favorite detail is a child destination so the bottom bar is hidden there. Reusing a favorite updates `PaletteStateHolder` through an explicit restore operation before selecting the Palette root tab.

## Feedback and failures

Saving reports success, duplicate, or storage failure. Duplicate palettes show a localized informational message. Read or write failures do not crash the app; writes that fail do not update in-memory state. The empty Favorites screen explains that palettes are saved from the Palette tab.

## Localization and accessibility

All labels, dialogs, empty states, and feedback are supplied in English and Portuguese. Favorite cards expose the palette name and color count; destructive and reuse actions have explicit accessible labels.

## Testing and validation

Common tests cover JSON round trips, save/remove operations, duplicate detection independent of order, automatic naming, invalid JSON, write failure behavior, and restoring palette settings with locked colors. Android host tests cover the shared behavior with an in-memory store. Validation includes full shared tests, Android APK assembly, iOS compilation, and visual checks of saving, listing, details, deletion, empty state, and reuse.

## Deferred

- Individual marker favorites;
- cloud sync or accounts;
- palette editing from the detail screen;
- sorting and searching favorites;
- export or sharing.
