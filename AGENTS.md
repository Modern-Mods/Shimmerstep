# AGENTS.md

## Project mission

Build a lightweight, immersive Minecraft navigation mod that visualizes the local player's recent route as a temporary magical Shimmerstep. The base feature must not place blocks, create permanent world markers, require a map UI, or require the server to install the mod.

## Supported targets

Treat these as distinct platform targets, not interchangeable source sets:

- Minecraft 1.20.1 + Forge 47.4.10 + Java 17
- Minecraft 1.21.1 + NeoForge 21.1.244 + Java 21
- Minecraft 26.1.2 + NeoForge 26.1.2.95 + Java 25

Do not update target versions opportunistically. Version bumps are separate tasks and must be validated against official loader documentation/templates.

## Source boundaries

### `core/`

`core` is the source of truth for loader-independent trail behavior.

Allowed:

- Java standard library
- coordinates and math represented with primitives / project records
- sampling rules
- trail pruning
- segment/discontinuity handling
- fade calculations
- interpolation
- render-neutral direction vectors

Forbidden in `core`:

- `net.minecraft.*`
- Forge APIs
- NeoForge APIs
- LWJGL/OpenGL/Vulkan calls
- loader-specific config libraries

The core must compile with Java 17. Do not use newer Java language/library features there unless the Forge 1.20.1 baseline is intentionally dropped.

### `platforms/*`

Platform modules adapt the current Minecraft version to the common engine. Keep loader-specific imports in their own module.

Do not solve an API difference by copying the entire trail algorithm into a platform folder. Add a small common abstraction or data type instead.

## Rendering direction

The desired visual is a loose magical Shimmerstep, not a solid line renderer.

Prefer:

- soft sparse sparkles / motes
- subtle shimmer
- slight vertical drift
- gentle motion toward newer breadcrumbs
- brightness/opacity based on breadcrumb age
- distance culling
- bounded particle/render counts

Avoid:

- waypoint beams
- thick ribbons
- permanent entities
- world block placement
- excessive full-bright particles
- spawning thousands of vanilla particles every tick without profiling

If a custom renderer is eventually more efficient than vanilla particles, keep it behind a platform-specific renderer interface.

## Trail semantics

- A breadcrumb is a sampled route point, not every player tick.
- Histories are dimension-specific.
- Large jumps should create a new segment rather than connecting across teleports/commands/portals.
- Old points must be pruned by age and by a hard maximum count.
- Paused menus, missing players/worlds, and invalid client states must not add samples.
- Dimension changes must never visually connect two dimensions.
- Visibility toggles should hide rendering without destroying history unless the user explicitly clears it.

## Multiplayer and server safety

The default feature is local/client-side.

- Do not send player trail history to servers for the base feature.
- Do not require server packets for personal trails.
- Do not expose one player's trail to another player by default.
- Shared trails, if implemented, are opt-in and belong in a separate networking feature.
- Keep main Forge/NeoForge entrypoints safe from accidental client-class loading on dedicated servers.

## Performance budget

Navigation feedback must remain cheap enough to leave enabled during normal play.

Before increasing density:

1. Measure point count in a 10+ minute session.
2. Test sprinting, boats/minecarts, elytra/flying, caves, portals, and rapid dimension changes.
3. Cull far-away render points before emitting particles/vertices.
4. Reuse immutable snapshots and avoid per-frame large allocations where practical.
5. Put a hard cap on visible motes per frame/tick.

Do not trade a prettier trail for persistent frame-time spikes.

## Config expectations

Keep configuration concepts consistent across loaders even if the config library/API differs.

Planned user-facing settings:

- enabled / visible
- sample distance
- trail maximum age
- trail maximum point count or approximate length
- render distance
- sparkle density
- opacity
- brightness
- directional drift strength
- preserve trail after death
- clear trail action

Defaults should be subtle and conservative.

## Development order

Unless a task says otherwise:

1. Implement and test behavior in `core` first.
2. Make NeoForge 1.21.1 the reference platform for the first playable implementation.
3. Port the thin adapter to Forge 1.20.1.
4. Port the thin adapter to NeoForge 26.1.2 using the official 26.1+ Mojang-name toolchain.
5. Add regression tests for any common bug fixed during platform work.

## Validation

For changes to `core`:

```bash
gradle -p core test build
```

For loader changes, build the affected platform and launch its client run configuration before considering the task complete.

When changing shared logic, build all three targets when toolchains are available.

## Scope discipline

Do not introduce a minimap, waypoint manager, map screen, server database, account system, or unrelated content mod features unless explicitly requested.

Do not use "Fable" branding, copied assets, names, sounds, or extracted effects. The inspiration is the general interaction concept of an ambient magical guidance trail; all implementation and art should be original.

## Repository conventions

- Package root: `modernmods.Shimmerstep`
- Mod id: `shimmerstep`
- Working display name: `Shimmerstep`
- Keep commits focused by concern.
- Update README/architecture notes when a major capability moves from planned to implemented.
- Do not silently change the placeholder license. License selection is an owner decision.
