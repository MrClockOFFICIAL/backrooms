package net.lal.backrooms.rdd.client;

import com.mojang.serialization.MapCodec;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.achieve.Sets;
import net.lal.backrooms.mixin.ItemConditionsAccessor;
import net.lal.backrooms.rdd.Lore;
import net.lal.backrooms.rdd.Rdd;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** The papers from the poolrooms and the Water Damage have been in the water [ANSWER 30 Dec]: tide marks, and the ink has run a little. */
public record WetPaper() implements ConditionalItemModelProperty {
    public static final MapCodec<WetPaper> CODEC = MapCodec.unit(new WetPaper());

    public static void init() { ItemConditionsAccessor.backrooms$types().put(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "wet_paper"), CODEC); }

    /** (Some belong nowhere, like the build guide.) */
    public static boolean wet(int doc) {
        String at = Lore.placeOf(doc);
        return at != null && Sets.WET.contains(at);
    }

    @Override
    public boolean get(ItemStack s, ClientLevel l, LivingEntity e, int seed, ItemDisplayContext c) {
        Integer d = s.get(Rdd.DOCUMENT);
        return d != null && wet(d);
    }

    @Override
    public MapCodec<WetPaper> type() { return CODEC; }
}
