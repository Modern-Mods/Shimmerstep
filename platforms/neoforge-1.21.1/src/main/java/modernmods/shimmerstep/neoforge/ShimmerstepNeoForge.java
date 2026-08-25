package modernmods.Shimmerstep.neoforge;

import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

/** NeoForge 1.21.1 loader entrypoint. */
@Mod(ShimmerstepNeoForge.MOD_ID)
public final class ShimmerstepNeoForge {
    public static final String MOD_ID = "shimmerstep";

    public ShimmerstepNeoForge() {
        ModLoadingContext.get().getActiveContainer().registerConfig(ModConfig.Type.CLIENT, ShimmerstepConfig.SPEC);
    }
}
