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
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.particle.ParticleResources;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.bus.api.IEventBus;
import net.minecraft.core.registries.Registries;

/** Draws the particle types scripts registered, with the game's sprite sets (the frames listed in {@code particles/<id>.json}). */
public final class ScriptParticles {
    private ScriptParticles() {
    }

    public static void register(IEventBus modBus) {
        java.util.Map<String, DependentDeferredRegister.ParticleProviders> registers = new java.util.HashMap<>();
        for (ParticleTypeBuilderJS def : RegistryManager.particleTypes()) {
            Identifier id = Identifier.parse(def.fullId());
            DeferredHolder<ParticleType<?>, SimpleParticleType> type = DeferredHolder.create(Registries.PARTICLE_TYPE, id);
            ParticleResources.SpriteParticleRegistration<SimpleParticleType> factory = sprites -> new Provider(def, sprites);
            registers.computeIfAbsent(id.getNamespace(), DependentDeferredRegister::createParticleProviders).registerSpriteRegistration(type, factory);
        }
        registers.values().forEach(r -> r.register(modBus));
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
