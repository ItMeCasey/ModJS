package com.itmecasey.modjs.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.advancements.predicates.MinMaxBounds;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.DoubleArgument;
import net.minecraft.commands.arguments.FloatArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.LongArgument;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.CustomSuggestion;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionProviderCheck;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Minecraft 26.4 copies the command tree into a parsing tree and a suggestion tree when the dispatcher is done, and the copy
 * only accepts the game's permission checks as requirements, its own argument types and its own suggestion providers. Scripts
 * (and ModJS) register plain Brigadier nodes, so those are adapted here: Brigadier's argument types become the game's wrappers,
 * suggestion functions run server-side, and any other requirement is checked when the command runs.
 */
public final class CommandCompat {
    private static CommandDispatcher<CommandSourceStack> tree = new CommandDispatcher<>();

    private CommandCompat() {
    }

    /** The command tree as it was registered, before the game copied it. */
    public static CommandDispatcher<CommandSourceStack> tree() {
        return tree;
    }

    public static void adapt(CommandDispatcher<CommandSourceStack> dispatcher) {
        tree = dispatcher;
        fixRedirects(dispatcher.getRoot());
        Map<CommandNode<CommandSourceStack>, Boolean> seen = new IdentityHashMap<>();
        for (CommandNode<CommandSourceStack> child : dispatcher.getRoot().getChildren()) {
            visit(child, List.of(), seen);
        }
    }

    /**
     * The game's copy refuses a redirect to a node that is not in the tree (a renamed command points at its old node) and a
     * redirect to another redirect (an alias of an alias).
     */
    private static void fixRedirects(CommandNode<CommandSourceStack> root) {
        Map<CommandNode<CommandSourceStack>, Boolean> reachable = new IdentityHashMap<>();
        collect(root, reachable);
        boolean changed = true;
        while (changed) {
            changed = false;
            for (CommandNode<CommandSourceStack> node : new ArrayList<>(reachable.keySet())) {
                CommandNode<CommandSourceStack> target = node.getRedirect();
                if (target == null) {
                    continue;
                }
                if (target.getRedirect() != null && target.getRedirect() != target) {
                    set(CommandNode.class, node, "redirect", target.getRedirect());
                    changed = true;
                } else if (!reachable.containsKey(target)) {
                    set(CommandNode.class, node, "redirect", null);
                    set(CommandNode.class, node, "modifier", null);
                    set(CommandNode.class, node, "forks", false);
                    if (node.getCommand() == null && target.getCommand() != null) {
                        set(CommandNode.class, node, "command", target.getCommand());
                    }
                    for (CommandNode<CommandSourceStack> child : target.getChildren()) {
                        node.addChild(child);
                        collect(child, reachable);
                    }
                    changed = true;
                }
            }
        }
    }

    private static void collect(CommandNode<CommandSourceStack> node, Map<CommandNode<CommandSourceStack>, Boolean> into) {
        if (into.put(node, Boolean.TRUE) == null) {
            for (CommandNode<CommandSourceStack> child : node.getChildren()) {
                collect(child, into);
            }
        }
    }

    private static void visit(CommandNode<CommandSourceStack> node, List<Predicate<CommandSourceStack>> inherited, Map<CommandNode<CommandSourceStack>, Boolean> seen) {
        if (seen.put(node, Boolean.TRUE) != null) {
            return;
        }
        List<Predicate<CommandSourceStack>> checks = inherited;
        Predicate<CommandSourceStack> requirement = node.getRequirement();
        if (!(requirement instanceof PermissionProviderCheck<?>) && requirement != DEFAULT) {
            checks = new ArrayList<>(inherited);
            checks.add(requirement);
            set(CommandNode.class, node, "requirement", Commands.hasPermission(PermissionCheck.AlwaysPass.INSTANCE));
        }
        Command<CommandSourceStack> command = node.getCommand();
        if (command != null && !checks.isEmpty()) {
            List<Predicate<CommandSourceStack>> all = checks;
            set(CommandNode.class, node, "command", (Command<CommandSourceStack>) context -> {
                for (Predicate<CommandSourceStack> check : all) {
                    if (!check.test(context.getSource())) {
                        throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand().create();
                    }
                }
                return command.run(context);
            });
        }
        if (node instanceof ArgumentCommandNode<CommandSourceStack, ?> argument) {
            ArgumentType<?> type = argument.getType();
            ArgumentType<?> wrapped = wrap(type);
            if (wrapped != type) {
                set(ArgumentCommandNode.class, node, "type", wrapped);
            }
            SuggestionProvider<CommandSourceStack> suggestions = argument.getCustomSuggestions();
            if (suggestions != null && !(suggestions instanceof CustomSuggestion.BrigadierWrapper<?>)) {
                set(ArgumentCommandNode.class, node, "customSuggestions", SuggestionProviders.serverOnly((server, context, builder) -> {
                    @SuppressWarnings("unchecked")
                    CommandContext<CommandSourceStack> bridged = ((CommandContext<CommandSourceStack>) (CommandContext<?>) context)
                        .copyFor(server.createCommandSourceStack());
                    return suggestions.getSuggestions(bridged, builder);
                }));
            }
        }
        for (CommandNode<CommandSourceStack> child : node.getChildren()) {
            visit(child, checks, seen);
        }
    }

    /** The requirement Brigadier gives a node that was built without one. */
    @SuppressWarnings("unchecked")
    private static final Predicate<CommandSourceStack> DEFAULT = Commands.literal("test").getRequirement();

    private static ArgumentType<?> wrap(ArgumentType<?> type) {
        if (type instanceof SerializableArgument.BrigadierWrapper<?>) {
            return type;
        }
        if (type instanceof StringArgumentType string) {
            return switch (string.getType()) {
                case SINGLE_WORD -> StringArgument.word();
                case QUOTABLE_PHRASE -> StringArgument.string();
                case GREEDY_PHRASE -> StringArgument.greedyString();
            };
        }
        if (type instanceof BoolArgumentType) {
            return BooleanArgument.bool();
        }
        if (type instanceof IntegerArgumentType t) {
            return IntegerArgument.integer(t.getMinimum(), t.getMaximum());
        }
        if (type instanceof LongArgumentType t) {
            return LongArgument.longArg(t.getMinimum(), t.getMaximum());
        }
        if (type instanceof FloatArgumentType t) {
            return FloatArgument.floatArg(t.getMinimum(), t.getMaximum());
        }
        if (type instanceof DoubleArgumentType t) {
            return DoubleArgument.doubleArg(t.getMinimum(), t.getMaximum());
        }
        return type;
    }

    private static void set(Class<?> owner, Object node, String name, Object value) {
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            field.set(node, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not adapt a command for Minecraft 26.4: " + e, e);
        }
    }
}
