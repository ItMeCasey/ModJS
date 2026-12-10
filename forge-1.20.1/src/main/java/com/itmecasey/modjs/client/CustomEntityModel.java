package com.itmecasey.modjs.client;

import com.itmecasey.modjs.model.BedrockAnimation;
import com.itmecasey.modjs.model.BedrockGeometry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Mob;

import java.util.Map;

/** An entity model made from a Bedrock geometry file, posed each frame by the file's animations. */
final class CustomEntityModel extends EntityModel<Mob> {
    private static final float DEGREES = (float) (Math.PI / 180.0);
    private final ModelPart root;
    private final Map<String, ModelPart> bones;
    private final java.util.List<ModelPart> all = new java.util.ArrayList<>();
    private final BedrockAnimation.StateSet animations;
    private final double[] scratch = new double[9];

    CustomEntityModel(BedrockGeometry.Model spec, BedrockAnimation.StateSet animations) {
        CustomModelBuilder built = new CustomModelBuilder(spec);
        this.root = built.root;
        this.bones = built.bones;
        this.animations = animations;
        all.add(root);
        all.addAll(bones.values());
        root.getAllParts().forEach(part -> {
            if (!all.contains(part)) {
                all.add(part);
            }
        });
    }

    @Override
    public void setupAnim(Mob entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        for (ModelPart part : all) {
            part.resetPose();
        }
        ModelPart head = bones.get("head");
        if (head != null) {
            head.yRot += netHeadYaw * DEGREES;
            head.xRot += headPitch * DEGREES;
        }
        for (String bone : animations.bones()) {
            ModelPart part = bones.get(bone);
            if (part == null) {
                continue;
            }
            animations.evaluate(bone, ageInTicks / 20.0, Math.min(1.0, limbSwingAmount * 2.0), attackTime, scratch);
            part.xRot += (float) Math.toRadians(scratch[0]);
            part.yRot += (float) Math.toRadians(scratch[1]);
            part.zRot += (float) Math.toRadians(scratch[2]);
            part.x += (float) scratch[3];
            part.y -= (float) scratch[4];
            part.z += (float) scratch[5];
            part.xScale *= (float) scratch[6];
            part.yScale *= (float) scratch[7];
            part.zScale *= (float) scratch[8];
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
