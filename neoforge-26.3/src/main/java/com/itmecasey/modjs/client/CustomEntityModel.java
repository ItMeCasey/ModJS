package com.itmecasey.modjs.client;

import com.itmecasey.modjs.model.BedrockAnimation;
import com.itmecasey.modjs.model.BedrockGeometry;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

import java.util.Map;

/** An entity model made from a Bedrock geometry file, posed each frame by the file's animations. */
final class CustomEntityModel extends EntityModel<CustomEntityModel.State> {
    private static final float DEGREES = (float) (Math.PI / 180.0);

    /** The living entity state plus how far into a swing the mob is. */
    static final class State extends LivingEntityRenderState {
        float attackTime;
    }

    private final Map<String, net.minecraft.client.model.geom.ModelPart> bones;
    private final BedrockAnimation.StateSet animations;
    private final double[] scratch = new double[9];

    private CustomEntityModel(CustomModelBuilder built, BedrockAnimation.StateSet animations) {
        super(built.root);
        this.bones = built.bones;
        this.animations = animations;
    }

    static CustomEntityModel create(BedrockGeometry.Model spec, BedrockAnimation.StateSet animations) {
        return new CustomEntityModel(new CustomModelBuilder(spec), animations);
    }

    @Override
    public void setupAnim(State state) {
        resetPose();
        net.minecraft.client.model.geom.ModelPart head = bones.get("head");
        if (head != null) {
            head.yRot += state.yRot * DEGREES;
            head.xRot += state.xRot * DEGREES;
        }
        for (String bone : animations.bones()) {
            net.minecraft.client.model.geom.ModelPart part = bones.get(bone);
            if (part == null) {
                continue;
            }
            animations.evaluate(bone, state.ageInTicks / 20.0, Math.min(1.0, state.walkAnimationSpeed * 2.0), state.attackTime, scratch);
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
}
