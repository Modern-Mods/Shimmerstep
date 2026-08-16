package modernmods.Shimmerstep.neoforge;

import net.neoforged.fml.common.Mod;

/** NeoForge 26.1.2 loader entrypoint. */
@Mod(ShimmerstepNeoForge.MOD_ID)
public final class ShimmerstepNeoForge {
    public static final String MOD_ID = "shimmerstep";

    public ShimmerstepNeoForge() {
        // Foundation only. Client tick, key mapping, config, and sparkle rendering remain
        // platform-specific and must not leak into the common trail engine.
    }
}
