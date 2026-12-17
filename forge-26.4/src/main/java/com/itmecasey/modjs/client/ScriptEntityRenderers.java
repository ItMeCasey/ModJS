package com.itmecasey.modjs.client;

import com.itmecasey.modjs.registry.EntityBuilderJS;
import com.itmecasey.modjs.registry.RegistryManager;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.animal.pig.PigModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Draws scripted entities with one of the game's models and the script's texture. */
@Mod.EventBusSubscriber(modid = "modjs", value = Dist.CLIENT)
public final class ScriptEntityRenderers {
    private ScriptEntityRenderers() {
    }

    @SuppressWarnings("unchecked")
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        if (!event.getRegistryKey().equals(ClientRegistries.ENTITY_RENDERER)) {
            return;
        }
        for (EntityBuilderJS def : RegistryManager.entities()) {
            EntityType<Mob> type = (EntityType<Mob>) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(def.fullId()));
            Identifier texture = Identifier.parse(def.textureId());
            // the renderer is built after each resource reload, when the custom model files have been read
            event.register(ClientRegistries.ENTITY_RENDERER, Identifier.parse(def.fullId()), () -> (EntityRendererProvider<Mob>) context -> {
                com.itmecasey.modjs.model.EntityModels.Bundle bundle = com.itmecasey.modjs.model.EntityModels.get(def.fullId());
                if (bundle != null) {
                    return new Custom(context, texture, bundle, def.width());
                }
                return def.model().equals("pig") ? new PigLike(context, texture) : new Humanoid(context, texture);
            });
        }
    }

    private static final class Humanoid extends HumanoidMobRenderer<Mob, HumanoidRenderState, HumanoidModel<HumanoidRenderState>> {
        private final Identifier texture;

        Humanoid(EntityRendererProvider.Context context, Identifier texture) {
            super(context, new HumanoidModel<HumanoidRenderState>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.5F);
            this.texture = texture;
            ArmorModelSet<HumanoidModel<HumanoidRenderState>> armor = ArmorModelSet.bake(ModelLayers.ZOMBIE_ARMOR, context.getModelSet(), HumanoidModel::new);
            addLayer(new HumanoidArmorLayer<>(this, armor, armor, context.getEquipmentRenderer()));
        }

        @Override
        public HumanoidRenderState createRenderState() {
            return new HumanoidRenderState();
        }

        @Override
        public Identifier getTextureLocation(HumanoidRenderState state) {
            return texture;
        }
    }

    private static final class PigLike extends MobRenderer<Mob, LivingEntityRenderState, PigModel> {
        private final Identifier texture;

        PigLike(EntityRendererProvider.Context context, Identifier texture) {
            super(context, new PigModel(context.bakeLayer(ModelLayers.PIG)), 0.7F);
            this.texture = texture;
        }

        @Override
        public LivingEntityRenderState createRenderState() {
            return new LivingEntityRenderState();
        }

        @Override
        public Identifier getTextureLocation(LivingEntityRenderState state) {
            return texture;
        }
    }

    private static final class Custom extends MobRenderer<Mob, CustomEntityModel.State, CustomEntityModel> {
        private final Identifier texture;

        Custom(EntityRendererProvider.Context context, Identifier texture, com.itmecasey.modjs.model.EntityModels.Bundle bundle, float width) {
            super(context, CustomEntityModel.create(bundle.model(), bundle.animations()), Math.max(0.2F, width * 0.5F));
            this.texture = texture;
        }

        @Override
        public CustomEntityModel.State createRenderState() {
            return new CustomEntityModel.State();
        }

        @Override
        public void extractRenderState(Mob entity, CustomEntityModel.State state, float partialTicks) {
            super.extractRenderState(entity, state, partialTicks);
            state.attackTime = entity.getSwingAnimation(partialTicks);
        }

        @Override
        public Identifier getTextureLocation(CustomEntityModel.State state) {
            return texture;
        }
    }
}
