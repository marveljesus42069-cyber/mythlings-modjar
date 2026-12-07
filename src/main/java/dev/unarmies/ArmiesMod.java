package dev.unarmies;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

public class ArmiesMod implements ModInitializer {
    public static final String MOD_ID = "unstableunits";
    /** Per-soldier data parsed from armies.json (generated from the Bedrock addon). */
    public static final Map<String, JsonObject> DATA = new LinkedHashMap<>();
    public static final Map<String, EntityType<ArmyEntity>> TYPES = new LinkedHashMap<>();

    public static Identifier id(String path) { return Identifier.fromNamespaceAndPath(MOD_ID, path); }

    public static JsonObject readJson(String name) {
        try (Reader r = new InputStreamReader(ArmiesMod.class.getResourceAsStream("/" + name), StandardCharsets.UTF_8)) {
            return new Gson().fromJson(r, JsonObject.class);
        } catch (Exception e) { throw new RuntimeException("Cannot read " + name, e); }
    }

    @Override
    public void onInitialize() {
        JsonObject all = readJson("armies.json");
        for (String name : all.keySet()) {
            JsonObject d = all.getAsJsonObject(name);
            DATA.put(name, d);
            ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id(name));
            EntityType<ArmyEntity> type = Registry.register(BuiltInRegistries.ENTITY_TYPE, key,
                    EntityType.Builder.of(ArmyEntity::new, MobCategory.CREATURE)
                            .sized(d.get("w").getAsFloat(), d.get("h").getAsFloat())
                            .clientTrackingRange(10).build(key));
            TYPES.put(name, type);
            FabricDefaultAttributeRegistry.register(type, ArmyEntity.attributes(d));
        }
        ArmyItems.register();
        Control.register();
        Control.init();
        Cannons.init(); Abilities.init(); OrbitalRods.init();
        Rods.init();
        Structures.init();
        Ships.init();
        net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> { Ships.commands(dispatcher); Abilities.commands(dispatcher); Abilities.warCommands(dispatcher); Abilities.civilCommands(dispatcher); });
        CreativeModeTab tab = FabricCreativeModeTab.builder()
                .title(Component.translatable("itemGroup.unstableunits"))
                .icon(() -> new ItemStack(ArmyItems.ITEMS.values().iterator().next()))
                .displayItems((params, out) -> ArmyItems.ITEMS.values().forEach(out::accept)).build();
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("main"), tab);
    }
}
