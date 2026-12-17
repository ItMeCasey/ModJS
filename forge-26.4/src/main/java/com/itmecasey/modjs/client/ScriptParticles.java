package com.itmecasey.modjs.client;

import com.itmecasey.modjs.registry.ParticleTypeBuilderJS;
import com.itmecasey.modjs.registry.RegistryManager;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SimpleAnimatedParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.particle.ParticleResources;
import net.minecraft.core.WritableRegistry;
import net.minecraftforge.registries.RegisterEvent;

/** Draws the particle types scripts registered, with the game's sprite sets (the frames listed in {@code particles/<id>.json}). */
@Mod.EventBusSubscriber(modid = "modjs", value = Dist.CLIENT)
public final class ScriptParticles {
    private ScriptParticles() {
    }

    @SubscribeEvent
    @SuppressWarnings("unchecked")
    public static void register(RegisterEvent event) {
        if (!event.getRegistryKey().equals(ClientRegistries.PARTICLE_PROVIDER)) {
            return;
        }
        WritableRegistry<ParticleProvider<?>> registry = (WritableRegistry<ParticleProvider<?>>) (Object) event.getVanillaRegistry();
        for (ParticleTypeBuilderJS def : RegistryManager.particleTypes()) {
            ParticleType<?> type = BuiltInRegistries.PARTICLE_TYPE.getValue(Identifier.parse(def.fullId()));
            if (type instanceof SimpleParticleType simple) {
                // opened by the access transformer: the game creates the sprite set and fills it on each resource reload
                ParticleResources.SpriteParticleRegistration<SimpleParticleType> factory = sprites -> new Provider(def, sprites);
                ParticleResources.register(registry, simple, factory);
            }
        }
    }

    private static final class Provider implements ParticleProvider<SimpleParticleType> {
        private final ParticleTypeBuilderJS def;
        private final SpriteSet sprites;

        Provider(ParticleTypeBuilderJS def, SpriteSet sprites) {
            this.def = def;
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z, double xAux, double yAux, double zAux,
                                       RandomSource random) {
            return new ScriptParticle(level, x, y, z, xAux, yAux, zAux, sprites, def);
        }
    }

    /** One particle: the frames play over its lifetime, it fades out in the second half and shines at full brightness. */
    private static final class ScriptParticle extends SimpleAnimatedParticle {
        ScriptParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za, SpriteSet sprites, ParticleTypeBuilderJS def) {
            super(level, x, y, z, sprites, def.gravity());
            this.xd = xa;
            this.yd = ya;
            this.zd = za;
            this.lifetime = def.lifetime();
            this.quadSize = def.scale();
            this.setSpriteFromAge(sprites);
        }
    }
}
