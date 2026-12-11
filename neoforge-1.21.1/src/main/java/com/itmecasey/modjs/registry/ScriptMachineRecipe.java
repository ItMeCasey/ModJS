package com.itmecasey.modjs.registry;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.itmecasey.modjs.recipe.MachineMatcher;
import com.itmecasey.modjs.recipe.MachineRecipe;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * A recipe of a type scripts registered with {@code StartupEvents.registry('recipe_type', ...)}. It holds the loader-free
 * {@link MachineRecipe} data; there is no code per recipe. {@link Kind} is the type and serializer pair one script type gets.
 */
public final class ScriptMachineRecipe implements Recipe<RecipeInput> {
    /** What registering one script recipe type creates: its recipe type, its serializer, and its limits. */
    public static final class Kind {
        private final String id;
        private final int maxInputs;
        private final int maxOutputs;
        private RecipeType<ScriptMachineRecipe> type;
        private RecipeSerializer<ScriptMachineRecipe> serializer;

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
            MapCodec<ScriptMachineRecipe> codec = codec(this);
            StreamCodec<RegistryFriendlyByteBuf, ScriptMachineRecipe> streamCodec = streamCodec(this);
            this.serializer = new RecipeSerializer<>() {
                @Override
                public MapCodec<ScriptMachineRecipe> codec() {
                    return codec;
                }

                @Override
                public StreamCodec<RegistryFriendlyByteBuf, ScriptMachineRecipe> streamCodec() {
                    return streamCodec;
                }
            };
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

    /** The four fields of a recipe as JSON, before they are checked. */
    private record Raw(JsonElement ingredients, JsonElement results, JsonElement time, JsonElement data) {
    }

    private final Kind kind;
    private final MachineRecipe data;

    ScriptMachineRecipe(Kind kind, MachineRecipe data) {
        this.kind = kind;
        this.data = data;
    }

    public Kind kind() {
        return kind;
    }

    public MachineRecipe data() {
        return data;
    }

    private static MapCodec<ScriptMachineRecipe> codec(Kind kind) {
        MapCodec<Raw> fields = RecordCodecBuilder.mapCodec(i -> i.group(
            ExtraCodecs.JSON.fieldOf("ingredients").forGetter(Raw::ingredients),
            ExtraCodecs.JSON.optionalFieldOf("results", new JsonArray()).forGetter(Raw::results),
            ExtraCodecs.JSON.optionalFieldOf("time", new JsonPrimitive(0)).forGetter(Raw::time),
            ExtraCodecs.JSON.optionalFieldOf("data", new JsonObject()).forGetter(Raw::data)
        ).apply(i, Raw::new));
        return fields.flatXmap(raw -> {
            JsonObject json = new JsonObject();
            json.add("ingredients", raw.ingredients());
            json.add("results", raw.results());
            json.add("time", raw.time());
            json.add("data", raw.data());
            try {
                return DataResult.success(new ScriptMachineRecipe(kind, MachineRecipe.parse(kind.id, json, kind.maxInputs, kind.maxOutputs)));
            } catch (IllegalArgumentException e) {
                return DataResult.error(() -> kind.id + ": " + e.getMessage());
            }
        }, recipe -> {
            JsonObject json = recipe.data.toJson();
            return DataResult.success(new Raw(json.get("ingredients"), json.get("results"), json.get("time"),
                json.has("data") ? json.get("data") : new JsonObject()));
        });
    }

    private static StreamCodec<RegistryFriendlyByteBuf, ScriptMachineRecipe> streamCodec(Kind kind) {
        return StreamCodec.of(
            (buf, recipe) -> buf.writeUtf(recipe.data.toJson().toString(), 1 << 20),
            buf -> {
                JsonObject json = JsonParser.parseString(buf.readUtf(1 << 20)).getAsJsonObject();
                return new ScriptMachineRecipe(kind, MachineRecipe.parse(kind.id, json, 0, 0));
            });
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        List<MachineMatcher.Stack> offered = new ArrayList<>();
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (!stack.isEmpty()) {
                offered.add(new MachineMatcher.Stack(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount()));
            }
        }
        return MachineMatcher.matches(data, offered, MachineRecipeSource.TAGS);
    }

    /** The first result, or an empty stack for a recipe without results. */
    @Override
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
        if (data.results().isEmpty()) {
            return ItemStack.EMPTY;
        }
        MachineRecipe.Output first = data.results().get(0);
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(first.id())).map(item -> new ItemStack(item, first.count())).orElse(ItemStack.EMPTY);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return assemble(null, registries);
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<? extends Recipe<RecipeInput>> getSerializer() {
        return kind.serializer;
    }

    @Override
    public RecipeType<? extends Recipe<RecipeInput>> getType() {
        return kind.type;
    }
}
