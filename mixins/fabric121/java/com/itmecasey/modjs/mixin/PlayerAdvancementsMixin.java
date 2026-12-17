package com.itmecasey.modjs.mixin;

import com.itmecasey.modjs.fabric.Bus;
import com.itmecasey.modjs.fabric.event.AdvancementEvent;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

/** Posts {@code AdvancementEvent.AdvancementEarnEvent} when the last criterion of an advancement is granted. */
@Mixin(PlayerAdvancements.class)
public abstract class PlayerAdvancementsMixin {
    @Shadow private ServerPlayer player;

    @Shadow public abstract AdvancementProgress getOrStartProgress(AdvancementHolder advancement);

    @WrapMethod(method = "award")
    private boolean modjs$earned(AdvancementHolder advancement, String criterion, Operation<Boolean> original) {
        boolean wasDone = getOrStartProgress(advancement).isDone();
        boolean granted = original.call(advancement, criterion);
        if (granted && !wasDone && getOrStartProgress(advancement).isDone()) {
            Bus.post(new AdvancementEvent.AdvancementEarnEvent(this.player, advancement));
        }
        return granted;
    }
}
