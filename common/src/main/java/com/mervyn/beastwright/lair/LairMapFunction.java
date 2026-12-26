package com.mervyn.beastwright.lair;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSyntaxException;
import com.mervyn.beastwright.registry.BWMaps;
import net.minecraft.core.BlockPos;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.Set;

public class LairMapFunction extends LootItemConditionalFunction {

    private final LairMap lairs;

    private LairMapFunction(LootItemCondition[] conditions, LairMap lairs) {
        super(conditions);
        this.lairs = lairs;
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        return lairs.draw(context.getLevel(), BlockPos.containing(context.getParam(LootContextParams.ORIGIN)));
    }

    @Override
    public Set<LootContextParam<?>> getReferencedContextParams() {
        return Set.of(LootContextParams.ORIGIN);
    }

    @Override
    public LootItemFunctionType getType() {
        return BWMaps.LAIR_MAP.get();
    }

    public static class Serializer extends LootItemConditionalFunction.Serializer<LairMapFunction> {

        @Override
        public void serialize(JsonObject json, LairMapFunction function, JsonSerializationContext context) {
            super.serialize(json, function, context);
            json.addProperty("lairs", function.lairs.getSerializedName());
        }

        @Override
        public LairMapFunction deserialize(JsonObject json, JsonDeserializationContext context, LootItemCondition[] conditions) {
            String name = GsonHelper.getAsString(json, "lairs");
            LairMap lairs = LairMap.CODEC.byName(name);
            if (lairs == null) {
                throw new JsonSyntaxException("Unknown lair map " + name);
            }
            return new LairMapFunction(conditions, lairs);
        }
    }
}
