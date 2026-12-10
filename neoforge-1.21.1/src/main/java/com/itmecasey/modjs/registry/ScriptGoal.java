package com.itmecasey.modjs.registry;

import com.itmecasey.modjs.script.ModJSContextFactory;
import com.itmecasey.modjs.script.ScriptManager;
import com.itmecasey.modjs.script.ScriptType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Function;
import org.mozilla.javascript.RhinoException;
import org.mozilla.javascript.Scriptable;

import java.util.EnumSet;

/** A goal written in a script: {@code canUse(mob)} decides when it starts, and {@code start}, {@code tick}, {@code canContinue} and {@code stop} are optional. */
final class ScriptGoal extends Goal {
    private final MobJS helper;
    private final EntityBuilderJS.ScriptGoal functions;
    private boolean failed;

    ScriptGoal(PathfinderMob mob, EntityBuilderJS.ScriptGoal functions) {
        this.helper = new MobJS(mob);
        this.functions = functions;
        EnumSet<Flag> flags = EnumSet.noneOf(Flag.class);
        for (String flag : functions.flags()) {
            switch (flag) {
                case "move" -> flags.add(Flag.MOVE);
                case "look" -> flags.add(Flag.LOOK);
                case "jump" -> flags.add(Flag.JUMP);
                case "target" -> flags.add(Flag.TARGET);
                default -> {
                }
            }
        }
        setFlags(flags);
    }

    private Object call(Function function) {
        if (function == null || failed) {
            return null;
        }
        Scriptable scope = ScriptManager.of(ScriptType.STARTUP).scope();
        try {
            return ModJSContextFactory.INSTANCE.call(cx -> function.call(cx, scope, scope, new Object[] {Context.javaToJS(helper, scope)}));
        } catch (RhinoException e) {
            // a goal that throws is switched off, so one mistake does not fill the log every tick
            failed = true;
            ScriptManager.of(ScriptType.STARTUP).reportError("entity goal", e);
            return null;
        }
    }

    @Override
    public boolean canUse() {
        return Context.toBoolean(call(functions.canUse()));
    }

    @Override
    public boolean canContinueToUse() {
        return functions.canContinue() != null ? Context.toBoolean(call(functions.canContinue())) : canUse();
    }

    @Override
    public void start() {
        call(functions.start());
    }

    @Override
    public void tick() {
        call(functions.tick());
    }

    @Override
    public void stop() {
        call(functions.stop());
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }
}
