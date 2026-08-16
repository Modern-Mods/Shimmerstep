package modernmods.Shimmerstep.neoforge;

import net.neoforged.fml.common.Mod;

/** NeoForge 1.21.1 loader entrypoint. */
@Mod(ShimmerstepNeoForge.MOD_ID)
public final class ShimmerstepNeoForge {
    public static final String MOD_ID = "shimmerstep";

    public ShimmerstepNeoForge() {
        // Client adapters will register tick sampling, the visibility key mapping, configuration,
        // and the sparkle renderer without putting client classes in common code.
    }
}
