package com.itmecasey.modjs.command;

import com.itmecasey.modjs.event.EventGroups;
import com.itmecasey.modjs.game.CommandRegistryEventJS;
import com.itmecasey.modjs.recipe.RecipeChanges;
import com.itmecasey.modjs.script.ScriptManager;
import com.itmecasey.modjs.script.ScriptType;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import java.util.function.Predicate;

/** {@code /modjs reload}, {@code errors}, {@code status} (operators) plus the item commands (everyone). */
public final class ModJSCommands {
    private ModJSCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("modjs");
        Predicate<CommandSourceStack> admin = Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER));
        ItemListCommands.addTo(root);
        com.itmecasey.modjs.probe.DumpCommands.addTo(root, admin);

        root.then(Commands.literal("reload").requires(admin).executes(context -> {
            CommandSourceStack source = context.getSource();
            source.sendSuccess(() -> Component.literal("Reloading data packs and server scripts..."), true);
            source.getServer().getCommands().performPrefixedCommand(source, "reload");
            return 1;
        }));

        root.then(Commands.literal("reload").requires(admin).then(Commands.literal("config")
            .executes(context -> reloadConfigs(context.getSource(), null))
            .then(com.mojang.brigadier.builder.RequiredArgumentBuilder.<CommandSourceStack, String>argument("name", com.mojang.brigadier.arguments.StringArgumentType.word())
                .suggests(net.minecraft.commands.suggestions.SuggestionProviders.serverOnly((server, context, builder) -> net.minecraft.commands.suggestions.SuggestionContext.suggest(com.itmecasey.modjs.config.ConfigManager.names(), builder)))
                .executes(context -> reloadConfigs(context.getSource(), com.mojang.brigadier.arguments.StringArgumentType.getString(context, "name"))))));

        root.then(Commands.literal("errors").requires(admin).executes(context -> {
            CommandSourceStack source = context.getSource();
            int total = 0;
            for (ScriptType type : ScriptType.values()) {
                for (String error : ScriptManager.of(type).errors()) {
                    total++;
                    String line = "[" + type + "] " + error;
                    source.sendSuccess(() -> Component.literal(line), false);
                }
            }
            if (total == 0) {
                source.sendSuccess(() -> Component.literal("No script errors."), false);
            }
            return total;
        }));

        root.then(Commands.literal("trace").requires(admin)
            .then(Commands.literal("on").executes(context -> startTrace(context.getSource(), false))
                .then(Commands.literal("ticks").executes(context -> startTrace(context.getSource(), true))))
            .then(Commands.literal("off").executes(context -> {
                com.itmecasey.modjs.event.EventTrace.stop();
                context.getSource().sendSuccess(() -> Component.literal("Event trace off."), false);
                return 1;
            })));

        root.then(Commands.literal("unify").requires(admin).executes(context -> {
            CommandSourceStack source = context.getSource();
            com.itmecasey.modjs.unify.Unifier unifier = com.itmecasey.modjs.unify.Unifier.current();
            if (!unifier.active()) {
                source.sendSuccess(() -> Component.literal("No unified materials. Use Unify.materials(), Unify.group() or Unify.auto() in scripts."), false);
                return 0;
            }
            for (com.itmecasey.modjs.unify.Unifier.Group group : unifier.groups()) {
                String line = group.tag() + " -> " + group.canonical() + "  (" + group.members().size() + " replaced: " + String.join(", ", group.members()) + ")";
                source.sendSuccess(() -> Component.literal(line), false);
            }
            String totals = unifier.groups().size() + " group(s); recipes rewritten: " + unifier.outputsRewritten() + " outputs, " + unifier.inputsRewritten()
                + " inputs; conversion recipes: " + unifier.conversionRecipes().size();
            source.sendSuccess(() -> Component.literal(totals), false);
            return unifier.groups().size();
        }));

        root.then(Commands.literal("status").requires(admin).executes(context -> {
            CommandSourceStack source = context.getSource();
            for (ScriptType type : ScriptType.values()) {
                ScriptManager manager = ScriptManager.of(type);
                String line = type + ": " + manager.loadedCount() + " script(s), " + manager.errors().size() + " error(s)";
                source.sendSuccess(() -> Component.literal(line), false);
            }
            RecipeChanges changes = RecipeChanges.current();
            String recipes = "Recipes removed: " + changes.removedCount() + ", rewritten: " + changes.replacedCount();
            source.sendSuccess(() -> Component.literal(recipes), false);
            return 1;
        }));

        root.then(Commands.literal("features").executes(context -> {
            CommandSourceStack source = context.getSource();
            java.util.List<String> lines = com.itmecasey.modjs.script.Features.lines(com.itmecasey.modjs.script.Features.current());
            for (String line : lines) {
                source.sendSuccess(() -> Component.literal(line), false);
            }
            return lines.size() - 1;
        }));

        root.then(Commands.literal("library").requires(admin)
            .executes(context -> {
                CommandSourceStack source = context.getSource();
                if (source.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
                    com.itmecasey.modjs.network.ModJSNetwork.sendToPlayer(player, "modjs:open_library", java.util.Map.of());
                    return 1;
                }
                return listLibrary(source);
            })
            .then(Commands.literal("list").executes(context -> listLibrary(context.getSource())))
            .then(Commands.literal("enable").then(com.mojang.brigadier.builder.RequiredArgumentBuilder.<CommandSourceStack, String>argument("id", com.mojang.brigadier.arguments.StringArgumentType.word())
                .suggests(net.minecraft.commands.suggestions.SuggestionProviders.serverOnly((server, context, builder) -> net.minecraft.commands.suggestions.SuggestionContext.suggest(
                    com.itmecasey.modjs.library.ScriptLibrary.list().stream().map(com.itmecasey.modjs.library.ScriptLibrary.Entry::id), builder)))
                .executes(context -> toggleLibrary(context.getSource(), com.mojang.brigadier.arguments.StringArgumentType.getString(context, "id"), "enable"))))
            .then(Commands.literal("disable").then(com.mojang.brigadier.builder.RequiredArgumentBuilder.<CommandSourceStack, String>argument("id", com.mojang.brigadier.arguments.StringArgumentType.word())
                .suggests(net.minecraft.commands.suggestions.SuggestionProviders.serverOnly((server, context, builder) -> net.minecraft.commands.suggestions.SuggestionContext.suggest(
                    com.itmecasey.modjs.library.ScriptLibrary.list().stream().map(com.itmecasey.modjs.library.ScriptLibrary.Entry::id), builder)))
                .executes(context -> toggleLibrary(context.getSource(), com.mojang.brigadier.arguments.StringArgumentType.getString(context, "id"), "disable"))))
            .then(Commands.literal("update").then(com.mojang.brigadier.builder.RequiredArgumentBuilder.<CommandSourceStack, String>argument("id", com.mojang.brigadier.arguments.StringArgumentType.word())
                .suggests(net.minecraft.commands.suggestions.SuggestionProviders.serverOnly((server, context, builder) -> net.minecraft.commands.suggestions.SuggestionContext.suggest(
                    com.itmecasey.modjs.library.ScriptLibrary.list().stream().map(com.itmecasey.modjs.library.ScriptLibrary.Entry::id), builder)))
                .executes(context -> toggleLibrary(context.getSource(), com.mojang.brigadier.arguments.StringArgumentType.getString(context, "id"), "update")))));

        root.then(Commands.literal("recipes").requires(admin)
            .executes(context -> searchRecipes(context.getSource(), ""))
            .then(com.mojang.brigadier.builder.RequiredArgumentBuilder.<CommandSourceStack, String>argument("query", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                .executes(context -> searchRecipes(context.getSource(), com.mojang.brigadier.arguments.StringArgumentType.getString(context, "query")))));

        root.then(Commands.literal("ui").requires(admin).executes(context -> {
            CommandSourceStack source = context.getSource();
            java.util.List<String> lines = com.itmecasey.modjs.script.ScriptInspector.capture().lines();
            if (source.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
                com.itmecasey.modjs.network.ModJSNetwork.sendToPlayer(player, "modjs:open_inspector", lines);
                return 1;
            }
            for (String line : lines) {
                source.sendSuccess(() -> Component.literal(line), false);
            }
            return lines.size();
        }));

        root.then(Commands.literal("profile").requires(admin)
            .executes(c -> sendLines(c.getSource(), com.itmecasey.modjs.event.EventProfiler.report(15)))
            .then(Commands.literal("on").executes(c -> { com.itmecasey.modjs.event.EventProfiler.start(); c.getSource().sendSuccess(() -> Component.literal("ModJS profiler ON."), false); return 1; }))
            .then(Commands.literal("off").executes(c -> { com.itmecasey.modjs.event.EventProfiler.stop(); c.getSource().sendSuccess(() -> Component.literal("ModJS profiler OFF."), false); return 1; }))
            .then(Commands.literal("reset").executes(c -> { com.itmecasey.modjs.event.EventProfiler.reset(); c.getSource().sendSuccess(() -> Component.literal("ModJS profiler reset."), false); return 1; }))
            .then(Commands.literal("report").executes(c -> sendLines(c.getSource(), com.itmecasey.modjs.event.EventProfiler.report(25)))));

        root.then(Commands.literal("test").requires(admin).executes(c -> {
            var res = com.itmecasey.modjs.script.ScriptPackTestRunner.runAll(com.itmecasey.modjs.script.ScriptManager.root());
            return sendLines(c.getSource(), res.lines());
        }));

        root.then(Commands.literal("export").requires(admin)
            .executes(c -> exportPack(c.getSource(), "modjs-pack"))
            .then(com.mojang.brigadier.builder.RequiredArgumentBuilder.<CommandSourceStack, String>argument("name", com.mojang.brigadier.arguments.StringArgumentType.word())
                .executes(c -> exportPack(c.getSource(), com.mojang.brigadier.arguments.StringArgumentType.getString(c, "name")))));

        root.then(Commands.literal("types").requires(admin).executes(c -> {
            try {
                String dts = com.itmecasey.modjs.script.GeneratedTypes.buildDts(net.minecraft.core.registries.BuiltInRegistries.ITEM.keySet().stream().map(Object::toString).toList(), net.minecraft.core.registries.BuiltInRegistries.BLOCK.keySet().stream().map(Object::toString).toList(), net.minecraft.core.registries.BuiltInRegistries.FLUID.keySet().stream().map(Object::toString).toList(), net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.keySet().stream().map(Object::toString).toList(), com.itmecasey.modjs.recipe.RecipeReloadHook.cachedSources().keySet());
                java.nio.file.Path out = com.itmecasey.modjs.script.GeneratedTypes.write(com.itmecasey.modjs.script.ScriptManager.root(), dts);
                c.getSource().sendSuccess(() -> Component.literal("Wrote " + out), false);
                return 1;
            } catch (java.io.IOException e) {
                c.getSource().sendFailure(Component.literal("Failed to write generated_ids.d.ts: " + e.getMessage()));
                return 0;
            }
        }));

        root.then(Commands.literal("reload").requires(admin).then(Commands.literal("client").executes(c -> {
            if (c.getSource().getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
                com.itmecasey.modjs.network.ModJSNetwork.sendToPlayer(player, "modjs:reload_client", java.util.Map.of());
                c.getSource().sendSuccess(() -> Component.literal("Reloading client scripts..."), false);
                return 1;
            }
            c.getSource().sendFailure(Component.literal("Run /modjs reload client as a player.")); return 0;
        })));

        root.then(Commands.literal("dump").then(Commands.literal("recipes").requires(admin)
            .then(com.mojang.brigadier.builder.RequiredArgumentBuilder.<CommandSourceStack, String>argument("modid", com.mojang.brigadier.arguments.StringArgumentType.word())
                .executes(c -> {
                    String modId = com.mojang.brigadier.arguments.StringArgumentType.getString(c, "modid");
                    try {
                        java.nio.file.Path out = com.itmecasey.modjs.recipe.RecipeSnippets.dumpMod(com.itmecasey.modjs.script.ScriptManager.root(), modId, com.itmecasey.modjs.recipe.RecipeReloadHook.cachedSources());
                        c.getSource().sendSuccess(() -> Component.literal("Wrote " + out), false);
                        return 1;
                    } catch (java.io.IOException e) {
                        c.getSource().sendFailure(Component.literal("Failed to dump recipes: " + e.getMessage()));
                        return 0;
                    }
                }))));

        dispatcher.register(root);
        EventGroups.SERVER.post("commandRegistry", new CommandRegistryEventJS(dispatcher));
        CommandCompat.adapt(dispatcher);
    }

    private static int searchRecipes(CommandSourceStack source, String query) {
        java.util.Collection<String> loaded = source.getServer().getRecipeManager().getRecipes().stream()
            .map(h -> h.id().identifier().toString()).toList();
        java.util.List<String> matches = com.itmecasey.modjs.recipe.RecipeDiscovery.search(
            loaded, com.itmecasey.modjs.recipe.RecipeReloadHook.cachedSources(), query, 25);
        if (matches.isEmpty()) {
            source.sendSuccess(() -> Component.literal("No recipes matched '" + query + "'."), false);
            return 0;
        }
        for (String line : matches) {
            source.sendSuccess(() -> Component.literal(line), false);
        }
        source.sendSuccess(() -> Component.literal("Showing " + matches.size() + " matching recipe(s) (max 25)."), false);
        return matches.size();
    }

    private static int sendLines(CommandSourceStack source, java.util.List<String> lines) {
        for (String line : lines) {
            source.sendSuccess(() -> Component.literal(line), false);
        }
        return lines.size();
    }

    private static int exportPack(CommandSourceStack source, String name) {
        try {
            java.nio.file.Path out = com.itmecasey.modjs.library.PackExporter.export(com.itmecasey.modjs.script.ScriptManager.root(), name);
            source.sendSuccess(() -> Component.literal("Exported ModJS pack to " + out), false);
            return 1;
        } catch (java.io.IOException e) {
            source.sendFailure(Component.literal("Failed to export pack: " + e.getMessage()));
            return 0;
        }
    }

    private static int startTrace(CommandSourceStack source, boolean ticks) {
        net.minecraft.server.level.ServerPlayer target = source.getEntity() instanceof net.minecraft.server.level.ServerPlayer p ? p : null;
        com.itmecasey.modjs.event.EventTrace.start(line -> {
            org.slf4j.LoggerFactory.getLogger("modjs").info("TRACE {}", line);
            if (target != null && !target.hasDisconnected()) {
                target.sendSystemMessage(Component.literal(line).withStyle(net.minecraft.ChatFormatting.GRAY));
            }
        }, ticks);
        source.sendSuccess(() -> Component.literal("Event trace on" + (ticks ? " (with ticks)" : "") + ". Use /modjs trace off to stop."), false);
        return 1;
    }

    /** {@code /modjs reload config [name]}: reads the config files of server and common configs again. */
    private static int reloadConfigs(CommandSourceStack source, String name) {
        java.util.List<com.itmecasey.modjs.config.ScriptConfig> targets = new java.util.ArrayList<>();
        if (name == null) {
            targets.addAll(com.itmecasey.modjs.config.ConfigManager.serverSide());
        } else {
            com.itmecasey.modjs.config.ScriptConfig config = com.itmecasey.modjs.config.ConfigManager.get(name);
            if (config == null) {
                source.sendFailure(Component.literal("No config named " + name));
                return 0;
            }
            if (config.side == com.itmecasey.modjs.config.ScriptConfig.Side.CLIENT) {
                source.sendFailure(Component.literal("Config " + name + " is a client config"));
                return 0;
            }
            targets.add(config);
        }
        int changed = 0;
        for (com.itmecasey.modjs.config.ScriptConfig config : targets) {
            if (config.reload()) {
                changed++;
            }
        }
        String text = "Reloaded " + targets.size() + " config(s), " + changed + " changed";
        source.sendSuccess(() -> Component.literal(text), false);
        return targets.size();
    }

    private static int listLibrary(CommandSourceStack source) {
        java.util.List<com.itmecasey.modjs.library.ScriptLibrary.Entry> entries = com.itmecasey.modjs.library.ScriptLibrary.list();
        for (com.itmecasey.modjs.library.ScriptLibrary.Entry e : entries) {
            String status = e.enabled() ? "ON" : "OFF";
            String upd = e.updateAvailable() ? " (update available)" : "";
            String line = "[" + status + "] " + e.id() + " v" + e.manifest().version() + " - " + e.manifest().name() + upd;
            source.sendSuccess(() -> Component.literal(line), false);
        }
        return entries.size();
    }

    private static int toggleLibrary(CommandSourceStack source, String id, String action) {
        try {
            com.itmecasey.modjs.library.ScriptLibrary.Entry entry = switch (action) {
                case "enable" -> com.itmecasey.modjs.library.ScriptLibrary.enable(id);
                case "disable" -> com.itmecasey.modjs.library.ScriptLibrary.disable(id);
                case "update" -> com.itmecasey.modjs.library.ScriptLibrary.update(id);
                default -> throw new IllegalArgumentException("Unknown action " + action);
            };
            String msg = "Library package '" + id + "' (" + action + "d, v" + entry.manifest().version() + ")."
                + (entry.manifest().requiresRestart() ? " Restart game for keybinds/startup scripts." : " Run /modjs reload to apply.");
            source.sendSuccess(() -> Component.literal(msg), true);
            return 1;
        } catch (IllegalArgumentException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
    }
}
