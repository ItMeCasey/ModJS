package com.itmecasey.modjs;

import com.itmecasey.modjs.client.ClientBridge;
import com.itmecasey.modjs.command.ModJSCommands;
import com.itmecasey.modjs.event.EventGroups;
import com.itmecasey.modjs.event.EventJS;
import com.itmecasey.modjs.fabric.FabricBiomeModifiers;
import com.itmecasey.modjs.fabric.FabricEvents;
import com.itmecasey.modjs.fabric.reg.DeferredRegister;
import com.itmecasey.modjs.format.ModernFormat;
import com.itmecasey.modjs.format.VersionFormat;
import com.itmecasey.modjs.game.GameEvents;
import com.itmecasey.modjs.game.GameRuleBinding;
import com.itmecasey.modjs.game.SelfTest;
import com.itmecasey.modjs.game.TextBinding;
import com.itmecasey.modjs.game.UtilsBinding;
import com.itmecasey.modjs.network.ModJSNetwork;
import com.itmecasey.modjs.network.NetworkBinding;
import com.itmecasey.modjs.registry.ContentRegistry;
import com.itmecasey.modjs.registry.RegistryManager;
import com.itmecasey.modjs.script.ExtraBindings;
import com.itmecasey.modjs.script.PlatformBinding;
import com.itmecasey.modjs.script.ScriptFolders;
import com.itmecasey.modjs.script.ScriptManager;
import com.itmecasey.modjs.script.ScriptType;
import com.mojang.logging.LogUtils;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.ScriptableObject;
import org.slf4j.Logger;

/**
 * Fabric entry point. Fabric runs every mod's {@code main} entrypoint before any {@code client} or {@code server} one, so ModJS sets
 * itself up in {@code main} and runs startup scripts and registers their content in the side's entrypoint: by then every other mod has
 * had the chance to add globals through {@link ExtraBindings#register} and to register the blocks and items scripts refer to.
 */
public class ModJS implements ModInitializer {
    public static final String MOD_ID = ModJSInfo.MOD_ID;
    private static final Logger LOGGER = LogUtils.getLogger();
    private static boolean started;

    @Override
    public void onInitialize() {
        FabricLoader loader = FabricLoader.getInstance();
        com.itmecasey.modjs.format.LoaderNames.use("fabric");
        VersionFormat.use(new ModernFormat());
        PlatformBinding.configure("26.1.2", loader.getEnvironmentType() == EnvType.CLIENT, loader::isModLoaded);
        ExtraBindings.register((type, cx, scope) -> {
            ScriptableObject.putProperty(scope, "Utils", Context.javaToJS(new UtilsBinding(), scope));
            ScriptableObject.putProperty(scope, "Text", Context.javaToJS(new TextBinding(), scope));
            ScriptableObject.putProperty(scope, "GameRule", Context.javaToJS(new GameRuleBinding(), scope));
            ScriptableObject.putProperty(scope, "Scoreboard", Context.javaToJS(new com.itmecasey.modjs.game.ScoreboardBinding(), scope));
            ScriptableObject.putProperty(scope, "Dimensions", Context.javaToJS(new com.itmecasey.modjs.game.DimensionManager(), scope));
            ScriptableObject.putProperty(scope, "Network", Context.javaToJS(new NetworkBinding(), scope));
        });
        com.itmecasey.modjs.unify.ColorSampler.setFinder(com.itmecasey.modjs.unify.ModTextureFinder.create());
        ScriptManager.setRoot(loader.getGameDir().resolve(MOD_ID));
        ModJSConfig.register(loader.getConfigDir());
        FabricEvents.register();
        com.itmecasey.modjs.fabric.PersistentEntityData.init();
        ModJSNetwork.init();
    }

    private static synchronized void start(boolean client) {
        if (started) {
            return;
        }
        started = true;
        LOGGER.info("ModJS loading scripts from {}", ScriptManager.root());
        ScriptFolders.prepare(ScriptManager.root());

        // Startup scripts run once, now, before the registries freeze, so they can register content.
        ScriptManager.of(ScriptType.STARTUP).reload();
        RegistryManager.collect();
        ContentRegistry.register();
        DeferredRegister.registerAllNow();
        ContentRegistry.afterRegistration();
        com.itmecasey.modjs.unify.UnifyLootModifier.register();
        FabricBiomeModifiers.register();

        com.itmecasey.modjs.script.ModJSContextFactory.addWrapAdapter(com.itmecasey.modjs.game.BlockFacades::adapt);
        GameEvents.register();
        com.itmecasey.modjs.worldcraft.WorldCraftHooks.register();
        GameEvents.registerComponentChanges();
        com.itmecasey.modjs.game.ExtraGameEvents.register();
        SelfTest.register();

        // ModJS adds its commands after other mods have added theirs, so script commands see the whole tree.
        Identifier late = Identifier.fromNamespaceAndPath(MOD_ID, "late");
        CommandRegistrationCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, late);
        CommandRegistrationCallback.EVENT.register(late, (dispatcher, registries, environment) -> ModJSCommands.register(dispatcher));

        // Fabric has no setup phases after the entrypoints: init and postInit fire here, in that order, with registries filled.
        com.itmecasey.modjs.game.BlockModifier.apply();
        EventGroups.STARTUP.post("init", new EventJS());
        EventGroups.STARTUP.post("postInit", new EventJS());
    }

    /** Client entrypoint. */
    public static final class Client implements ClientModInitializer {
        @Override
        public void onInitializeClient() {
            start(true);
            ClientBridge.register();
        }
    }

    /** Dedicated server entrypoint. */
    public static final class Server implements DedicatedServerModInitializer {
        @Override
        public void onInitializeServer() {
            start(false);
        }
    }
}
