package ol1v3.modpackchangelogs.platform.fabric;

//? fabric {
import ol1v3.modpackchangelogs.ModpackChangelogsClient;
import net.fabricmc.api.ClientModInitializer;

public final class FabricClientEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ModpackChangelogsClient.init();
    }
}
//?}
