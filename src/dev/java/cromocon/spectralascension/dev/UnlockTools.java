package cromocon.spectralascension.dev;

import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Registra {@code /sa_unlock} ({@link UnlockCommand}). Secondo punto d'ingresso della mod di sviluppo, separato da
 * {@link SADev} perché è tutto ciò che finisce nel jar a parte {@code spectral_ascension_dev-*.jar} (task Gradle
 * {@code devToolsJar}, per provare la mod in un'istanza vera): niente scenario runner, niente EMI o JEI.
 */
@Mod("spectral_ascension_dev")
public final class UnlockTools {
    public UnlockTools() {
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> UnlockCommand.register(e.getDispatcher()));
    }
}
