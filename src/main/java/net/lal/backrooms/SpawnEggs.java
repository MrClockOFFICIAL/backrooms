package net.lal.backrooms;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;

/**
 * Spawn eggs for the mobs that did not have one (12 Dec, author's request: "spawn eggs for every mob added"). The older six (Momo,
 * Bacteria, Animation, Worker, Smiler, Baylin) keep theirs; {@link #ALL} lists every egg the mod has, in tab order. Not given eggs, on
 * purpose: the Momo apparition (a visual), the car, the dust wall, the Black Block and the thrown camp things (not mobs).
 */
public final class SpawnEggs {
    /** The eggs made here, by mob id. */
    public static final Map<String, Item> NEW = new LinkedHashMap<>();
    public static final List<Item> ALL = new ArrayList<>();

    public static void init() {
        add("wallflower", net.lal.backrooms.collective.CollectiveEntities.WALLFLOWER);
        add("robo_man", net.lal.backrooms.level94.Level94Entities.ROBO_MAN);
        add("animated_king", net.lal.backrooms.level94.Level94Entities.KING);
        add("deathmoth", net.lal.backrooms.level94.Level94Entities.DEATHMOTH);
        add("clock_man", net.lal.backrooms.clock.ClockMen.TYPE);
        add("momoling", net.lal.backrooms.momo.MomoEntities.MOMOLING);
        add("slime_blob", net.lal.backrooms.momo.MomoEntities.SLIME_BLOB);
        add("slime_walker", net.lal.backrooms.momo.MomoEntities.SLIME_WALKER);
        add("lodger", net.lal.backrooms.lodger.LodgerEntities.LODGER);
        add("still_life", net.lal.backrooms.stilllife.StillLives.TYPE);
        add("partygoer", net.lal.backrooms.fun.FunDirector.PARTYGOER);
        add("partypooper", net.lal.backrooms.fun.FunDirector.PARTYPOOPER);
        add("oosna", net.lal.backrooms.lattice.Oosna.TYPE);
        ALL.addAll(List.of(net.lal.backrooms.momo.MomoEntities.MOMO_SPAWN_EGG, net.lal.backrooms.bacteria.BacteriaEntities.BACTERIA_SPAWN_EGG,
                net.lal.backrooms.level94.Level94Entities.ANIMATION_SPAWN_EGG, net.lal.backrooms.level1.Level1Entities.WORKER_SPAWN_EGG, net.lal.backrooms.level1.Level1Entities.SURVIVOR_SPAWN_EGG,
                net.lal.backrooms.level1.Level1Entities.SMILER_SPAWN_EGG, net.lal.backrooms.baylin.BaylinEntities.BAYLIN_SPAWN_EGG));
        ALL.addAll(NEW.values());
    }

    private static void add(String id, EntityType<? extends Mob> type) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, id + "_spawn_egg"));
        NEW.put(id, Registry.register(BuiltInRegistries.ITEM, key, new SpawnEggItem(new Item.Properties().setId(key).spawnEgg(type))));
    }

    private SpawnEggs() {}
}
