# Compencil 0.1.4 Developer Preview

Compencil 0.1.4 is a developer-preview release that follows 0.1.3. It focuses
on rendering stability, interaction/input completeness, animation parity, and
the first published BOM and core utility updates.

## Highlights

- Added the Compencil BOM, system clipboard integration, full SDL key mapping,
  and text-editing shortcuts.
- Filled animation parity gaps across transitions, visibility/content
  animations, and animation specs.
- Stabilized modifier invalidation, GPU texture handling, clip borders, and
  path stroke rendering; reduced recomposition, layout, and render-pipeline
  overhead.
- Improved drag input, lazy scroll state, HarfBuzz layout, and Compose geometry
  APIs, and stabilized the Material gallery navigation tests.
- Core libraries and `compencil-compiler` use version `0.1.4`; the Gradle plugin
  remains independently versioned at `0.1.1`.

## Known limitations

This remains a developer preview, not a production-ready Compose replacement.
See [`RELEASE_QUALIFICATION.md`](RELEASE_QUALIFICATION.md) and the 0.1.5
addendum for the current compatibility and platform gates.
