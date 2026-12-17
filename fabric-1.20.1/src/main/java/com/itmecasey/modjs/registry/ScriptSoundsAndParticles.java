package com.itmecasey.modjs.registry;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import com.itmecasey.modjs.fabric.reg.DeferredRegister;

/**
 * Registers the sound events and particle types scripts declared. Runs from {@link ContentRegistry#register}. The audio and the pictures
 * come from the assets folder; {@link RegistryManager} writes {@code sounds.json} and the {@code particles/<id>.json} files.
 */
final class ScriptSoundsAndParticles {
    private static final NsRegisters<SoundEvent> SOUNDS = new NsRegisters<>(ns -> DeferredRegister.create(net.minecraft.core.registries.Registries.SOUND_EVENT, ns));
    private static final NsRegisters<ParticleType<?>> PARTICLES = new NsRegisters<>(ns -> DeferredRegister.create(net.minecraft.core.registries.Registries.PARTICLE_TYPE, ns));

    private ScriptSoundsAndParticles() {
    }

    static void register() {
        for (SoundEventBuilderJS sound : RegistryManager.soundEvents()) {
            SoundEventBuilderJS def = sound;
            SOUNDS.register(def.namespace(), def.id(), () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(def.namespace(), def.id())));
        }
        for (ParticleTypeBuilderJS particle : RegistryManager.particleTypes()) {
            ParticleTypeBuilderJS def = particle;
            PARTICLES.register(def.namespace(), def.id(), () -> new SimpleParticleType(def.isAlwaysShow()));
        }
        SOUNDS.registerAll(r -> r.register());
        PARTICLES.registerAll(r -> r.register());
    }
}
