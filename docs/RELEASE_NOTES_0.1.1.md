# Compencil 0.1.1 Developer Preview

Compencil 0.1.1 is a developer-preview release that follows the 0.1.0 vertical
slice. It focuses on project structure, release engineering, utility libraries,
and documentation rather than a new rendering architecture.

## Highlights

- Gradle type-safe project accessors are enabled. All inter-project dependencies
  use `projects.*` accessors.
- The former `extensions` module group is now `utilities/` and `:utilities:*`.
  Its Navigation, Koin, Coil, and Paging artifacts have independent versions.
- All 13 utility library modules have Maven publication configuration, POM
  metadata, sources, signing hooks, and Central upload tasks.
- Coil and Paging public packages now use Compencil namespaces:
  `cn.enaium.compencil.coil` and `cn.enaium.compencil.paging`.
- The bilingual VitePress guide now documents the utility libraries, including
  Navigation, Koin, Coil, and Paging.
- Review fixes landed across the runtime, layout, text, graphics, platform, and
  utility layers, including lazy cache-window edge cases, text-field caret and
  input-transformation handling, Android saved-state marshalling, SDL GPU
  presentation on the window thread, transformed clips in the web and software
  renderers, HarfBuzz line limits/ellipsis/RTL alignment/source offsets, and
  ThorVG picture release.
- Core Maven publication now includes `platform-sdl`, `platform-web`, and
  `thorvg`, which are runtime dependencies of the published libraries.

## Artifacts

Core libraries and `cn.enaium.compencil:compencil-compiler` use the
`0.1.1` version. Utility artifacts use their family version entries:

- Navigation: `navigationUtilities = 0.1.0`
- Koin: `koinUtilities = 0.1.0`
- Coil: `coilUtilities = 0.1.0`
- Paging: `pagingUtilities = 0.1.0`

The Gradle plugin implementation and plugin marker use
`compencilGradlePlugin = 0.1.1`; its compiler artifact remains tied to the core
`compencil` version.

## Migration from 0.1.0

- Replace `:extensions:` Gradle task paths with `:utilities:` and source paths
  under `extensions/` with `utilities/`.
- Replace the `coil3` package prefix with `cn.enaium.compencil.coil`.
- Replace the `androidx.paging` package prefix with
  `cn.enaium.compencil.paging` (and `.compose`/`.testing`).
- Utility versions must be bumped and consumed through their own version
  catalog entries rather than the core library version.
- The Paging `PagingSourceFactory` remains source-compatible with a direct
  `Pager` factory argument on JVM and native targets.

## Known limitations

This remains a developer preview, not a production-ready Compose replacement.
The snapshot concurrency, Compose API coverage, lazy prefetch, vector-clipping
fallback, text shaping, platform hardware coverage, and long-soak limitations
recorded in [`RELEASE_QUALIFICATION.md`](RELEASE_QUALIFICATION.md) still apply.
Coil target/listener callbacks currently run on the loader's worker context;
Compose hosts should marshal UI updates through their frame dispatcher until a
host-supplied callback dispatcher is added.
Windows, Linux, and iOS-device GPU presentation, browser history back, and
platform predictive-back animation are not fully qualified on hardware.
