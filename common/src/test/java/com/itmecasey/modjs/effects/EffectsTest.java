package com.itmecasey.modjs.effects;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EffectsTest {
    @Test
    void soundCommandsCarryTheDimensionPositionRangeAndLevels() {
        assertEquals("execute in minecraft:overworld positioned 10.5 64 -3 run playsound minecraft:entity.player.levelup master @a[distance=..16] 10.5 64 -3 1 1",
            Effects.playSound("minecraft:overworld", "minecraft:entity.player.levelup", "master", 10.5, 64, -3, 1, 1));
        assertEquals("execute in minecraft:the_nether positioned 0 0 0 run playsound mypack:boom hostile @a[distance=..48] 0 0 0 3 0.5",
            Effects.playSound("minecraft:the_nether", "mypack:boom", "HOSTILE", 0, 0, 0, 3, 0.5));
        assertEquals("execute as Steve at @s run playsound mypack:ding player @s ~ ~ ~ 1 2 1", Effects.playSoundTo("Steve", "mypack:ding", "player", 1, 5));
    }

    @Test
    void particleCommandsKeepTheVanillaParticleText() {
        assertEquals("execute in minecraft:overworld run particle minecraft:flame 1 2 3 0.5 0.5 0.5 0.1 20 normal",
            Effects.spawnParticles("minecraft:overworld", "minecraft:flame", 1, 2, 3, 20, 0.5, 0.5, 0.5, 0.1, false));
        assertEquals("execute in minecraft:overworld run particle minecraft:dust{color:[1.0,0.0,0.0],scale:1.0} 0 0 0 0 0 0 0 1 force",
            Effects.spawnParticles("minecraft:overworld", "minecraft:dust{color:[1.0,0.0,0.0],scale:1.0}", 0, 0, 0, 1, 0, 0, 0, 0, true));
    }

    @Test
    void advancementCommands() {
        assertEquals("advancement grant Steve only mypack:story/ruby", Effects.grantAdvancement("Steve", "mypack:story/ruby", null));
        assertEquals("advancement revoke Steve only mypack:story/ruby step_one", Effects.revokeAdvancement("Steve", "mypack:story/ruby", "step_one"));
    }

    @Test
    void badValuesAreRefusedSoAnArgumentCannotBecomeAnotherCommand() {
        assertThrows(IllegalArgumentException.class, () -> Effects.playSound("minecraft:overworld", "x run say hi", "master", 0, 0, 0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> Effects.playSound("minecraft:overworld\nsay hi", "mypack:a", "master", 0, 0, 0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> Effects.playSound("minecraft:overworld", "mypack:a", "loud", 0, 0, 0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> Effects.playSound("minecraft:overworld", "mypack:a", "master", Double.NaN, 0, 0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> Effects.playSoundTo("@a", "mypack:a", "master", 1, 1));
        assertThrows(IllegalArgumentException.class, () -> Effects.spawnParticles("minecraft:overworld", "minecraft:flame\nstop", 0, 0, 0, 1, 0, 0, 0, 0, false));
        assertThrows(IllegalArgumentException.class, () -> Effects.grantAdvancement("Steve; stop", "a:b", null));
        assertThrows(IllegalArgumentException.class, () -> Effects.grantAdvancement("Steve", "a:b", "x y"));
    }
}
