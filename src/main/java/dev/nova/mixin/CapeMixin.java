package dev.nova.mixin;

import dev.nova.NovaClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Swaps the local player's cape. Only you can see it. */
@Mixin(AbstractClientPlayer.class)
public abstract class CapeMixin {
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true, require = 0)
    private void watch$cape(CallbackInfoReturnable<PlayerSkin> info) {
        String cape = NovaClient.cape();
        if ((Object) this != Minecraft.getInstance().player || cape.equals("none")) return;
        PlayerSkin skin = info.getReturnValue();
        var texture = new ClientAsset.ResourceTexture(Identifier.fromNamespaceAndPath("novaclient", "cape/" + cape));
        info.setReturnValue(new PlayerSkin(skin.body(), texture, skin.elytra(), skin.model(), skin.secure()));
    }
}
