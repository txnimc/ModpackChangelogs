package ol1v3.modpackchangelogs.mixin.client;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import ol1v3.modpackchangelogs.client.TitleHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The Changelog button and the update notice on the title screen, and its tick for the popup. */
@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {
    protected TitleScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void modpackchangelogs$init(CallbackInfo ci) {
        for (AbstractWidget widget : TitleHooks.init((TitleScreen) (Object) this, children())) addRenderableWidget(widget);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void modpackchangelogs$tick(CallbackInfo ci) {
        TitleHooks.tick((TitleScreen) (Object) this);
    }
}
