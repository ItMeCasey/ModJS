package com.itmecasey.modjs;

import com.itmecasey.modjs.script.BlockStatePredicateBinding;
import com.itmecasey.modjs.script.ColorBinding;
import com.itmecasey.modjs.script.FluidBinding;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CommonHelpersTest {
    @Test
    void colorParsesAndBlends() {
        ColorBinding color = new ColorBinding();
        assertEquals(0xFFFF5555, color.of("red"));
        assertEquals(0xFF00AAFF, color.of("#0af"));
        assertEquals(0xFF112233, color.of("#112233"));
        assertEquals(0x80112233, color.of("#80112233"));
        assertEquals("#112233", color.hex(0x112233));
        assertEquals("#40112233", color.hexAlpha(color.withAlpha("#112233", 0x40)));
        assertEquals(0xFF808080, color.lerp("#000000", "#FFFFFF", 0.5));
        assertThrows(IllegalArgumentException.class, () -> color.of("not_a_color"));
    }

    @Test
    void fluidBuildsDescriptors() {
        FluidBinding fluid = new FluidBinding();
        var water = fluid.of("water");
        assertEquals("minecraft:water", water.fluid);
        assertEquals(1000, water.amount);

        var lava = fluid.tag("#c:lava", 250);
        assertEquals("c:lava", lava.tag);
        assertEquals(250, lava.amount);
        var serialized = com.itmecasey.modjs.json.JsonUtil.toJson(water).getAsJsonObject();
        assertEquals("minecraft:water", serialized.get("fluid").getAsString());
        assertEquals(1000, serialized.get("amount").getAsInt());
        assertThrows(IllegalArgumentException.class, () -> fluid.of("water", 0));
    }

    @Test
    void blockStatePredicateMatches() {
        BlockStatePredicateBinding pred = new BlockStatePredicateBinding();
        assertTrue(pred.any().test("minecraft:stone"));
        assertFalse(pred.none().test("minecraft:stone"));

        var wheat = pred.of("wheat[age=7]");
        assertTrue(wheat.test("minecraft:wheat", Map.of("age", "7")));
        assertFalse(wheat.test("minecraft:wheat", Map.of("age", "3")));
        assertEquals("minecraft:wheat[age=7]", wheat.toString());

        var tag = pred.of("#logs");
        assertEquals("minecraft:logs", tag.tag());
        assertEquals("#minecraft:logs", tag.toString());
        assertThrows(IllegalArgumentException.class, () -> pred.of("stone[facing=up"));
    }
}
