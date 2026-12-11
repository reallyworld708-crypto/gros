package gros;

import net.minecraft.client.model.*;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

public class Cosmetics extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
    private static final Identifier WHITE = Identifier.of("gros", "white.png");

    public Cosmetics(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
    }

    private static ModelPart box(float x, float y, float z, float w, float h, float d) {
        ModelData data = new ModelData();
        data.getRoot().addChild("c", ModelPartBuilder.create().uv(0, 0).cuboid(x, y, z, w, h, d), ModelTransform.NONE);
        return TexturedModelData.of(data, 64, 64).createModel();
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider consumers, int light,
                       PlayerEntityRenderState state, float limbAngle, float limbDistance) {
        if (state.invisible) return;
        VertexConsumer vc = consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(WHITE));

        if (Gros.pet) {
            // кубик-улюбленець біля ніг: підстрибує, коли ти йдеш
            float hop = (float) Math.abs(Math.sin(limbAngle * 0.6f)) * Math.min(limbDistance, 1f) * 4f;
            matrices.push();
            matrices.translate(12f / 16f, (24f - hop) / 16f, 8f / 16f);
            draw(box(-3, -7, -3, 6, 5, 6), matrices, vc, light, 0xFF222226);
            draw(box(-3, -9, -3, 2, 2, 2), matrices, vc, light, 0xFF222226);
            draw(box(1, -9, -3, 2, 2, 2), matrices, vc, light, 0xFF222226);
            draw(box(-2, -6, -3.2f, 1, 1, 0.2f), matrices, vc, light, 0xFF00E6DC);
            draw(box(1, -6, -3.2f, 1, 1, 0.2f), matrices, vc, light, 0xFF00E6DC);
            draw(box(-3, -2, -2, 2, 2, 2), matrices, vc, light, 0xFF6E3CC8);
            draw(box(1, -2, -2, 2, 2, 2), matrices, vc, light, 0xFF6E3CC8);
            matrices.pop();
        }

        matrices.push();
        getContextModel().body.rotate(matrices);
        if (Gros.wings) {
            float flap = 0.35f + (float) Math.sin(state.age * 0.12f) * 0.25f;
            int[] top = {-1, -2, -2, -1, 0};
            int[] height = {5, 8, 11, 8, 5};
            for (int side = -1; side <= 1; side += 2) {
                matrices.push();
                matrices.translate(side / 16f, 0f, 3f / 16f);
                matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotation(-side * flap));
                for (int i = 0; i < 5; i++) {
                    float x = side > 0 ? i * 3 : -3 - i * 3;
                    draw(box(x, top[i], 0, 3, height[i], 0.5f), matrices, vc, light, i % 2 == 0 ? 0xFF6E3CC8 : 0xFFBE96FF);
                }
                matrices.pop();
            }
        }
        if (Gros.backpack) {
            draw(box(-3, 2, 2, 6, 8, 3), matrices, vc, light, 0xFF7D5028);
            draw(box(-2, 6, 5, 4, 3, 1), matrices, vc, light, 0xFF19191E);
        }
        if (Gros.cape) draw(box(-5, 0, 2.1f, 10, 16, 0.5f), matrices, vc, light, 0xFFB41E2F);
        matrices.pop();

        if (Gros.mask) {
            matrices.push();
            getContextModel().head.rotate(matrices);
            draw(box(-4.2f, -4, -4.6f, 8.4f, 3.5f, 0.5f), matrices, vc, light, 0xFF19191E);
            draw(box(-3, -3, -4.8f, 2, 1, 0.2f), matrices, vc, light, 0xFF00E6DC);
            draw(box(1, -3, -4.8f, 2, 1, 0.2f), matrices, vc, light, 0xFF00E6DC);
            matrices.pop();
        }
    }

    private static void draw(ModelPart part, MatrixStack matrices, VertexConsumer vc, int light, int color) {
        part.render(matrices, vc, light, OverlayTexture.DEFAULT_UV, color);
    }
}
