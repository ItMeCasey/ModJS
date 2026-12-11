package com.itmecasey.modjs.registry;

import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.List;
import java.util.Optional;

/** Turns the properties a script declared with {@code .property(...)} into game {@link Property} objects. */
final class ScriptStateProperties {
    private ScriptStateProperties() {
    }

    static Property<?> create(BlockStateProperty def) {
        return switch (def.kind()) {
            case INT -> IntegerProperty.create(def.name(), def.min(), def.max());
            case BOOL -> BooleanProperty.create(def.name());
            case ENUM -> new NamedProperty(def.name(), def.values());
        };
    }

    /** A property whose values are names, such as {@code idle}, {@code active}, {@code broken}. */
    static final class NamedProperty extends Property<String> {
        private final List<String> values;

        NamedProperty(String name, List<String> values) {
            super(name, String.class);
            this.values = List.copyOf(values);
        }

        @Override
        public List<String> getPossibleValues() {
            return values;
        }

        @Override
        public int getInternalIndex(String value) {
            return values.indexOf(value);
        }

        @Override
        public String getName(String value) {
            return value;
        }

        @Override
        public Optional<String> getValue(String name) {
            return values.contains(name) ? Optional.of(name) : Optional.empty();
        }

        @Override
        public boolean equals(Object other) {
            return this == other || (other instanceof NamedProperty named && getName().equals(named.getName()) && values.equals(named.values));
        }

        @Override
        public int generateHashCode() {
            return 31 * super.generateHashCode() + values.hashCode();
        }
    }
}
