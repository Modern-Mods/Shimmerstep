# Shimmerstep

> A subtle magical trail that shows where you have recently traveled without maps, waypoint beams, placed blocks, or permanent world markers.

Shimmerstep is a client-focused Minecraft navigation mod inspired by the *feeling* of magical ambient guidance trails in adventure games. As you explore, the mod records sparse points along your recent route and will render soft, fading sparkles that make it easy to glance around and retrace your steps through caves, forests, structures, and unfamiliar terrain.

Nothing is placed in the world. The trail is visual, temporary, dimension-aware, and intended to feel like part of the environment rather than a minimap drawn into 3D space.

## Target platforms

| Minecraft | Loader | Java | Status |
| --- | --- | ---: | --- |
| 1.20.1 | Forge 47.4.10 | 17 | Scaffolded |
| 1.21.1 | NeoForge 21.1.244 | 21 | Scaffolded |
| 26.1.2 | NeoForge 26.1.2.95 | 25 | Scaffolded |

The versions intentionally live in separate Gradle builds because these Minecraft generations use different Java versions, loader APIs, mappings/toolchains, and rendering surfaces.

## What is already here

- Loader-independent trail engine in `core/`
- Sparse movement sampling instead of storing every block crossed
- Separate trail histories per dimension
- Automatic age and point-count pruning
- Teleport / discontinuity detection so the renderer does not draw giant lines across the world
- Age-based fade calculation
- Interpolation into smooth render points
- Direction vectors that can later drive drifting/shimmering motes toward the newest breadcrumb
- Forge 1.20.1 mod entrypoint and metadata
- NeoForge 1.21.1 mod entrypoint and metadata
- NeoForge 26.1.2 mod entrypoint and metadata
- CI build workflow for all targets
- Core unit tests
- Architecture notes and contributor/agent instructions

## Intended feature set

### MVP

- Track the local player's recent route
- Render a subtle magical sparkle trail near the route
- Fade old breadcrumbs over time
- Keep independent histories for each dimension
- Toggle trail visibility with a keybind
- Configurable sample distance, trail age, trail length, particle density, opacity, and brightness
- Never modify world blocks
- Stay client-only and multiplayer-safe by default

### Next

- Gently animate nearby motes toward newer points so travel direction is readable
- Better placement on stairs, slopes, caves, water, and uneven ground
- Death recovery mode that can preserve the previous trail long enough to retrace the route
- Optional pause/clear controls
- Per-world/session persistence
- Color presets and accessibility controls
- Performance modes for low-end systems

### Later / optional

- Shared party trails when explicitly enabled by a server
- Temporary destination trails generated from a chosen waypoint
- Trail styles beyond sparkles without turning the mod into a waypoint-beam system

## Repository layout

```text
Shimmerstep/
├─ core/                         # Pure Java 17 trail logic
├─ platforms/
│  ├─ forge-1.20.1/             # Forge + Java 17
│  ├─ neoforge-1.21.1/          # NeoForge + Java 21
│  └─ neoforge-26.1.2/          # NeoForge + Java 25
├─ docs/ARCHITECTURE.md
├─ scripts/build-all.sh
├─ scripts/build-all.ps1
├─ .github/workflows/build.yml
├─ AGENTS.md
└─ README.md
```

## Development setup

Because the three targets need different Java/Gradle combinations, this starter intentionally treats them as independent builds instead of pretending one wrapper can safely own every target.

Recommended local toolchains:

- Forge 1.20.1: JDK 17
- NeoForge 1.21.1: JDK 21
- NeoForge 26.1.2: JDK 25

If you have Gradle installed, build one target with:

```bash
gradle -p core test build
gradle -p platforms/forge-1.20.1 build
gradle -p platforms/neoforge-1.21.1 build
gradle -p platforms/neoforge-26.1.2 build
```

Or use `scripts/build-all.sh` / `scripts/build-all.ps1` when your machine can resolve the required Java toolchains.

CI pins Gradle separately for each job so contributors do not need one global Gradle version to match every Minecraft generation.

This generated starter does not embed binary `gradle-wrapper.jar` files. Once on a normal development machine with Gradle installed, run `scripts/bootstrap-wrappers.sh` or `scripts/bootstrap-wrappers.ps1` once to generate and commit independent wrappers for the core and each loader target.

## First implementation milestone

The next code pass should make one target, preferably NeoForge 1.21.1, fully playable before copying the adapter pattern to the other loaders:

1. Register a client tick callback.
2. Feed player position + dimension + game time into `TrailHistory`.
3. Register a `Toggle Shimmerstep` key mapping.
4. Read the current dimension snapshot.
5. Convert it with `TrailInterpolator`.
6. Render a small number of soft motes around those interpolated points.
7. Add config values for trail length, age, visibility, density, and brightness.
8. Profile in caves and while sprinting/flying before increasing visual density.

## Design rules

The trail should feel ambient, not like a laser line.

- Prefer clusters of tiny motes over a continuous ribbon.
- Keep the trail close to the traveled surface where practical.
- Newer points should be brighter than older points.
- Directional motion should be gentle enough that it reads subconsciously.
- Do not create permanent entities, blocks, markers, or saved chunks just to display the trail.
- Do not require a server install for the normal personal trail.

## License

The starter currently uses `All Rights Reserved` in loader metadata as a placeholder. Choose and add the repository's real license before the first public release.
