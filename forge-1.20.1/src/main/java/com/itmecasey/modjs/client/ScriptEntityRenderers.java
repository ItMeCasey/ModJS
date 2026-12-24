package com.itmecasey.modjs.client;

import com.itmecasey.modjs.ResourceIds;
import com.itmecasey.modjs.registry.EntityBuilderJS;
import com.itmecasey.modjs.registry.RegistryManager;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PigModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Draws scripted entities with one of the game's models and the script's texture. */
@Mod.EventBusSubscriber(modid = "modjs", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ScriptEntityRenderers {
    private ScriptEntityRenderers() {
    }

    @SuppressWarnings("unchecked")
    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        for (EntityBuilderJS def : RegistryManager.entities()) {
            EntityType<Mob> type = (EntityType<Mob>) BuiltInRegistries.ENTITY_TYPE.get(ResourceIds.of(def.fullId()));
            ResourceLocation texture = ResourceIds.of(def.textureId());
            // the renderer is built after each resource reload, when the custom model files have been read
            event.registerEntityRenderer(type, context -> {
                com.itmecasey.modjs.model.EntityModels.Bundle bundle = com.itmecasey.modjs.model.EntityModels.get(def.fullId());
                if (bundle != null) {
                    return new Custom(context, texture, bundle, def.width());
                }
                return def.model().equals("pig") ? new PigLike(context, texture) : new Humanoid(context, texture);
            });
        }
    }

    private static final class Humanoid extends HumanoidMobRenderer<Mob, HumanoidModel<Mob>> {
        private final ResourceLocation texture;

        Humanoid(EntityRendererProvider.Context context, ResourceLocation texture) {
            super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.5F);
            this.texture = texture;
            addLayer(new HumanoidArmorLayer<>(this, new HumanoidModel<>(context.bakeLayer(ModelLayers.ZOMBIE_INNER_ARMOR)),
                new HumanoidModel<>(context.bakeLayer(ModelLayers.ZOMBIE_OUTER_ARMOR)), context.getModelManager()));
        }

        @Override
        public ResourceLocation getTextureLocation(Mob entity) {
            return texture;
        }
    }

    private static final class PigLike extends MobRenderer<Mob, PigModel<Mob>> {
        private final ResourceLocation texture;

        PigLike(EntityRendererProvider.Context context, ResourceLocation texture) {
            super(context, new PigModel<>(context.bakeLayer(ModelLayers.PIG)), 0.7F);
            this.texture = texture;
        }

        @Override
        public ResourceLocation getTextureLocation(Mob entity) {
            return texture;
        }
    }

    private static final class Custom extends MobRenderer<Mob, CustomEntityModel> {
        private final ResourceLocation texture;

        Custom(EntityRendererProvider.Context context, ResourceLocation texture, com.itmecasey.modjs.model.EntityModels.Bundle bundle, float width) {
            super(context, new CustomEntityModel(bundle.model(), bundle.animations()), Math.max(0.2F, width * 0.5F));
            this.texture = texture;
        }

        @Override
        public ResourceLocation getTextureLocation(Mob entity) {
            return texture;
        }
    }
}
