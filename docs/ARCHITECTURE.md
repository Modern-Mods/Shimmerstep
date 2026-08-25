# Architecture

Shimmerstep is intentionally split into a Minecraft-agnostic core and thin loader adapters.

## Core

`core/src/main/java/modernmods/shimmerstep/core`

The core must remain Java 17 compatible and may not import Minecraft, Forge, NeoForge, LWJGL, or loader-specific classes.

Responsibilities:

- sample recent positions at a configurable distance
- keep independent histories per dimension
- split trail segments after teleports / large discontinuities
- prune old and over-limit points
- calculate age-based fade values
- interpolate sparse samples into render points
- expose direction vectors from older points toward newer points

## Platform adapters

Each platform owns Minecraft API integration:

- reading the local player's position and current dimension
- deciding when a client tick is valid for sampling
- key mapping registration and visibility state
- config screen / config serialization
- particle or custom render implementation
- ground-height adjustment and collision-aware placement if added
- death/session persistence policy

The NeoForge 1.21.1 adapter currently provides the reference playable slice: it samples the local
player, keeps visibility toggling client-side, and renders a bounded number of procedural,
world-space UV-sphere orbs from interpolated points during `AFTER_ENTITIES`. A shared custom
`breadcrumb_orb` shader receives sphere normals and a deterministic per-orb phase to provide
emissive center light, Fresnel rim glow, animated noise, and depth-tested additive blending.
Layered transparent spheres provide the soft halo, and a capped corona pass keeps the main
breadcrumb off the billboard-particle path. Native client config controls sampling, fade, density,
appearance, accessibility, and performance budgets. Trail snapshots are stored locally under the
client game directory using a per-singleplayer-world or per-multiplayer-server key. It does not
send trail data to a server or create world state.

The platform layer should call the core rather than copy its algorithms.

## Client-only by design

The trail is intended to be local visual navigation. The initial architecture does not require server packets or world modification. A future optional shared-trail feature should be implemented as a separate networking layer, not by making the base trail server-authoritative.
