package mm;

import java.util.function.Function;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public class Mod implements ModInitializer {
    public static final String[] SCHOOLS = {"fire", "earth", "water", "storm", "necro"};
    public static final String[] BOSS_NAMES = {"ash_lord", "stone_titan", "leviathan", "storm_lord", "archlich"};
    public static EntityType<SpellEntity> SPELL;
    public static EntityType<MinionEntity> MINION;
    @SuppressWarnings("unchecked")
    public static final EntityType<BossEntity>[] BOSSES = new EntityType[5];
    public static final Item[] TOTEMS = new Item[5];
    public static final Item[] RELICS = new Item[5];
    public static final SimpleParticleType[] SPARKS = new SimpleParticleType[5];

    public static Identifier id(String path) {
        return Identifier.of("magicschools", path);
    }

    static <T extends Entity> EntityType<T> entity(String name, EntityType.EntityFactory<T> factory, float w, float h, int interval) {
        RegistryKey<EntityType<?>> key = RegistryKey.of(RegistryKeys.ENTITY_TYPE, id(name));
        return Registry.register(Registries.ENTITY_TYPE, key, EntityType.Builder.create(factory, SpawnGroup.MISC).dimensions(w, h).maxTrackingRange(10).trackingTickInterval(interval).build(key));
    }

    static Item item(String name, Function<Item.Settings, Item> factory, int max) {
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, id(name));
        Item made = Registry.register(Registries.ITEM, key, factory.apply(new Item.Settings().registryKey(key).maxCount(max)));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> entries.add(made));
        return made;
    }

    @Override
    public void onInitialize() {
        Magic.init();
        SPELL = entity("spell", SpellEntity::new, 0.5f, 0.5f, 1);
        MINION = entity("minion", MinionEntity::new, 0.6f, 1.95f, 2);
        FabricDefaultAttributeRegistry.register(MINION, MinionEntity.attributes());
        float[][] dims = {{1.3f, 2.0f}, {1.5f, 2.2f}, {1.4f, 1.8f}, {0.9f, 2.3f}, {0.7f, 2.6f}};
        for (int i = 0; i < 5; i++) {
            final int school = i;
            BOSSES[i] = entity(BOSS_NAMES[i], (type, world) -> new BossEntity(type, world, school), dims[i][0], dims[i][1], 2);
            FabricDefaultAttributeRegistry.register(BOSSES[i], BossEntity.attributes(school));
            TOTEMS[i] = item("totem_" + SCHOOLS[i], s -> new TotemItem(s, school), 16);
            RELICS[i] = item("relic_" + SCHOOLS[i], s -> new RelicItem(s, school), 1);
            SPARKS[i] = Registry.register(Registries.PARTICLE_TYPE, id("spark_" + SCHOOLS[i]), FabricParticleTypes.simple());
        }
        PayloadTypeRegistry.playC2S().register(Act.ID, Act.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Act.ID, (payload, context) -> Magic.act(context.player(), payload.kind(), payload.val()));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (handler.player.getAttached(Magic.DATA) == null) handler.player.setAttached(Magic.DATA, Magic.NONE);
        });
        ServerTickEvents.END_SERVER_TICK.register(Magic::tick);
        ServerTickEvents.END_SERVER_TICK.register(Crater::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> Crater.clear());
        ServerLivingEntityEvents.AFTER_DEATH.register(Magic::death);
    }
}
