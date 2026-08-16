package modernmods.Shimmerstep.forge;

import net.minecraftforge.fml.common.Mod;

/** Forge 1.20.1 loader entrypoint. Keep client-only Minecraft code out of this class. */
@Mod(ShimmerstepForge.MOD_ID)
public final class ShimmerstepForge {
    public static final String MOD_ID = "shimmerstep";

    public ShimmerstepForge() {
        // Foundation only: client tick, key mapping, config, and particle rendering adapters belong
        // in dedicated client classes so this entrypoint stays safe if the jar is ever seen by a server.
    }
}
