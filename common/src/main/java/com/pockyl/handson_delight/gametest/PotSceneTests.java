package com.pockyl.handson_delight.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.pockyl.diegesis.api.scene.SceneDefinition;
import com.pockyl.diegesis.impl.scene.NodeTemplates;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

/**
 * Every pot station's scene has what Farmer's Delight's pot does with it: the soup's surface that gives back what went in without
 * floating, and a hand and a spill for each ingredient slot. A pot whose scene misses one silently loses that part of the pot.
 */
public final class PotSceneTests {
    /** The scenes drawn by the pot's own behaviour. */
    private static final String[] POT_SCENES = {"cooking_pot", "copper_pot", "monster_pot", "alchemist_pot"};

    /** Every scene of the mod: a scene the library cannot read opens no station, and only a client would say so. */
    private static final String[] SCENES = {"alchemist_pot", "basin", "cfb_oven", "chiller", "chopping_block", "cooking_pot", "copper_pot",
            "cutting_board", "dough_shaping", "ed_oven", "ed_vat", "fiery_pot", "grill", "hearth_big_keg", "hearth_cask", "hearth_keg",
            "keg", "kettle", "melting_pot", "mixing_bowl", "monster_pot", "oven", "skillet", "standing_keg", "stove", "ubes_baking_mat", "vat", "youkai_board",
            "youkai_kettle", "youkai_short_pot", "youkai_small_pot", "youkai_steamer", "youkai_stockpot", "youkai_tank"};

    private PotSceneTests() {
    }

    /**
     * The library reads every scene: its nodes, and what it says of the cook's model (a grip names a node the scene has, a pose
     * and a gesture are known ones). Read as the library reads it on a client: templates and repeats first, then its codec.
     */
    public static void everySceneIsRead(GameTestHelper helper) {
        for (String scene : SCENES) {
            String path = "/assets/handson_delight/diegesis/scenes/" + scene + ".json";
            try (InputStream in = PotSceneTests.class.getResourceAsStream(path)) {
                helper.assertTrue(in != null, "scene " + path + " is there");
                JsonElement root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                DataResult<SceneDefinition> read = NodeTemplates.expand(root, PotSceneTests::template)
                        .flatMap(expanded -> SceneDefinition.CODEC.parse(JsonOps.INSTANCE, expanded));
                // The error alone: a scene that is half read comes with all of itself after it.
                String error = read.error().map(partial -> partial.message()).orElse("");
                helper.assertTrue(read.error().isEmpty(), "the scene " + scene + " is read: " + error.substring(0, Math.min(400, error.length())));
            } catch (java.io.IOException e) {
                helper.fail("scene " + path + " could not be read: " + e);
            }
        }
        helper.succeed();
    }

    /** A node template of this mod or of the library, off the classpath; null for none. */
    private static JsonObject template(ResourceLocation id) {
        String path = "/assets/" + id.getNamespace() + "/" + NodeTemplates.DIR + "/" + id.getPath() + ".json";
        try (InputStream in = PotSceneTests.class.getResourceAsStream(path)) {
            return in == null ? null : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException e) {
            return null;
        }
    }

    public static void everyPotSceneHasEveryPart(GameTestHelper helper) {
        for (String scene : POT_SCENES) {
            Set<String> ids = nodeIds(helper, scene);
            int slots = 0;
            while (ids.contains("item_" + slots)) {
                slots++;
            }
            helper.assertTrue(slots > 0, scene + " has ingredient slots");
            helper.assertTrue(ids.contains("sunk"), scene + " has the soup's surface that gives back what sank");
            for (int i = 0; i < slots; i++) {
                helper.assertTrue(ids.contains("hand_" + i) && ids.contains("spill_" + i), scene + " has a hand and a spill for slot " + i);
            }
        }
        helper.succeed();
    }

    private static Set<String> nodeIds(GameTestHelper helper, String scene) {
        String path = "/assets/handson_delight/diegesis/scenes/" + scene + ".json";
        Set<String> ids = new HashSet<>();
        try (InputStream in = PotSceneTests.class.getResourceAsStream(path)) {
            helper.assertTrue(in != null, "scene " + path + " is there");
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonArray nodes = root.getAsJsonArray("nodes");
            for (JsonElement node : nodes) {
                ids.add(node.getAsJsonObject().get("id").getAsString());
            }
        } catch (java.io.IOException e) {
            helper.fail("scene " + path + " could not be read: " + e);
        }
        return ids;
    }
}
