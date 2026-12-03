package cromocon.spectralascension.compat;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Il pre-filtro che scorre il JSON deve dare lo stesso risultato di {@code toString().contains(...)}. */
class AlloyRecipeGateTest {
    private static boolean viaToString(JsonElement json) {
        String text = json.toString();
        return AlloyRecipeGate.ALLOYS.stream().anyMatch(a -> text.contains("allthemodium:" + a + "_ingot"));
    }

    @Test
    void sameAsToString() {
        String[] samples = {
                "{\"type\":\"minecraft:crafting_shaped\",\"result\":{\"id\":\"allthemodium:vibranium_allthemodium_alloy_ingot\",\"count\":1}}",
                "{\"result\":{\"item\":\"allthemodium:unobtainium_vibranium_alloy_ingot\"}}",
                "{\"ingredients\":[{\"item\":\"minecraft:iron_ingot\"},[\"x\",\"allthemodium:unobtainium_allthemodium_alloy_ingot\"]]}",
                "{\"allthemodium:vibranium_allthemodium_alloy_ingot\":3}",
                "{\"result\":{\"id\":\"allthemodium:allthemodium_ingot\"}}",
                "{\"result\":{\"id\":\"allthemodium:vibranium_allthemodium_alloy_nugget\"}}",
                "{\"a\":1,\"b\":true,\"c\":null,\"d\":[]}",
                "\"allthemodium:vibranium_allthemodium_alloy_ingot\"",
                "[]", "5", "null",
        };
        int hits = 0;
        for (String sample : samples) {
            JsonElement json = JsonParser.parseString(sample);
            assertEquals(viaToString(json), AlloyRecipeGate.mentionsIngot(json), sample);
            if (AlloyRecipeGate.mentionsIngot(json)) hits++;
        }
        assertEquals(5, hits);
        assertTrue(hits > 0);
    }
}
