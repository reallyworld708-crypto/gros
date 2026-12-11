package gros.mixin;

import gros.ViewModel;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void gros$push(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand, float swing,
                           ItemStack item, float equip, MatrixStack matrices, VertexConsumerProvider consumers,
                           int light, CallbackInfo info) {
        matrices.push();
        ViewModel.apply(matrices, hand);
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void gros$pop(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand, float swing,
                          ItemStack item, float equip, MatrixStack matrices, VertexConsumerProvider consumers,
                          int light, CallbackInfo info) {
        matrices.pop();
    }
}
