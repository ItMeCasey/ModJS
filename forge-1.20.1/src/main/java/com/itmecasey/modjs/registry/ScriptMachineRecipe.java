package com.itmecasey.modjs.registry;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.itmecasey.modjs.recipe.MachineMatcher;
import com.itmecasey.modjs.recipe.MachineRecipe;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * A recipe of a type scripts registered with {@code StartupEvents.registry('recipe_type', ...)}. It holds the loader-free
 * {@link MachineRecipe} data; there is no code per recipe. {@link Kind} is the type and serializer pair one script type gets.
 */
public final class ScriptMachineRecipe implements Recipe<Container> {
    /** What registering one script recipe type creates: its recipe type, its serializer, and its limits. */
    public static final class Kind {
        private final String id;
        private final int maxInputs;
        private final int maxOutputs;
        private final RecipeType<ScriptMachineRecipe> type;
        private final RecipeSerializer<ScriptMachineRecipe> serializer;

        Kind(RecipeTypeBuilderJS builder) {
            this.id = builder.fullId();
            this.maxInputs = builder.maxInputs();
            this.maxOutputs = builder.maxOutputs();
            this.type = new RecipeType<>() {
                @Override
                public String toString() {
                    return id;
                }
            };
            this.serializer = new Serializer(this);
        }

        public String id() {
            return id;
        }

        public RecipeType<ScriptMachineRecipe> type() {
            return type;
        }

        public RecipeSerializer<ScriptMachineRecipe> serializer() {
            return serializer;
        }
    }

    /** Reads a recipe from datapack JSON and from the network. */
    private static final class Serializer implements RecipeSerializer<ScriptMachineRecipe> {
        private final Kind kind;

        Serializer(Kind kind) {
            this.kind = kind;
        }

        @Override
        public ScriptMachineRecipe fromJson(ResourceLocation recipeId, JsonObject json) {
            try {
                return new ScriptMachineRecipe(kind, recipeId, MachineRecipe.parse(kind.id, json, kind.maxInputs, kind.maxOutputs));
            } catch (IllegalArgumentException e) {
                throw new JsonParseException(kind.id + ": " + e.getMessage(), e);
            }
        }

        @Override
        public ScriptMachineRecipe fromNetwork(ResourceLocation recipeId, FriendlyByteBuf buf) {
            JsonObject json = JsonParser.parseString(buf.readUtf(1 << 20)).getAsJsonObject();
            return new ScriptMachineRecipe(kind, recipeId, MachineRecipe.parse(kind.id, json, 0, 0));
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, ScriptMachineRecipe recipe) {
            buf.writeUtf(recipe.data.toJson().toString(), 1 << 20);
        }
    }

    private final Kind kind;
    private final ResourceLocation id;
    private final MachineRecipe data;

    ScriptMachineRecipe(Kind kind, ResourceLocation id, MachineRecipe data) {
        this.kind = kind;
        this.id = id;
        this.data = data;
    }

    public Kind kind() {
        return kind;
    }

    public MachineRecipe data() {
        return data;
    }

    @Override
    public boolean matches(Container input, Level level) {
        List<MachineMatcher.Stack> offered = new ArrayList<>();
        for (int i = 0; i < input.getContainerSize(); i++) {
            ItemStack stack = input.getItem(i);
            if (!stack.isEmpty()) {
                offered.add(new MachineMatcher.Stack(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount()));
            }
        }
        return MachineMatcher.matches(data, offered, MachineRecipeSource.TAGS);
    }

    /** The first result, or an empty stack for a recipe without results. */
    @Override
    public ItemStack assemble(Container input, RegistryAccess access) {
        return getResultItem(access).copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess access) {
        if (data.results().isEmpty()) {
            return ItemStack.EMPTY;
        }
        MachineRecipe.Output first = data.results().get(0);
        ResourceLocation itemId = ResourceLocation.tryParse(first.id());
        return itemId == null ? ItemStack.EMPTY : BuiltInRegistries.ITEM.getOptional(itemId).map(item -> new ItemStack(item, first.count())).orElse(ItemStack.EMPTY);
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return kind.serializer;
    }

    @Override
    public RecipeType<?> getType() {
        return kind.type;
    }
}
