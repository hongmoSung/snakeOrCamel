package io.snakeorcamel.jsonprettier;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class JsonUtilTest {

    @Test
    void formatsObjectPreservingNullsAndHtmlCharacters() {
        String input = "{\"key\":null,\"html\":\"<b>a&b=c</b>\",\"nested\":{\"ok\":true}}";
        String expected = """
                {
                  "key": null,
                  "html": "<b>a&b=c</b>",
                  "nested": {
                    "ok": true
                  }
                }""";

        JsonUtil.FormatResult result = JsonUtil.format(input);

        assertEquals(expected, result.formatted());
        assertEquals(-1, result.arrayCount());
        assertEquals(expected, JsonUtil.prettify(input));
        assertEquals(-1, JsonUtil.getArrayCount(input));
    }

    @Test
    void formatsArrayAndCountsTopLevelItemsOnly() {
        String input = "[{\"items\":[1,2,3]},{\"items\":[]}]";

        JsonUtil.FormatResult result = JsonUtil.format(input);

        assertEquals(2, result.arrayCount());
        assertEquals(2, JsonUtil.getArrayCount(input));
        assertTrue(result.formatted().startsWith("[\n"));
    }

    @Test
    void handlesEmptyArrayAndPrimitives() {
        JsonUtil.FormatResult emptyArray = JsonUtil.format("[]");
        assertEquals("[]", emptyArray.formatted());
        assertEquals(0, emptyArray.arrayCount());

        JsonUtil.FormatResult primitive = JsonUtil.format("\"hello\"");
        assertEquals("\"hello\"", primitive.formatted());
        assertEquals(-1, primitive.arrayCount());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\n\t"})
    void returnsEmptyAndNegativeCountForBlankInput(String input) {
        JsonUtil.FormatResult result = JsonUtil.format(input);

        assertEquals("", result.formatted());
        assertEquals(-1, result.arrayCount());
        assertEquals("", JsonUtil.prettify(input));
        assertEquals(-1, JsonUtil.getArrayCount(input));
    }

    @Test
    void rejectsInvalidJsonWithSinglePrefix() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> JsonUtil.format("{\"name\":"));

        assertTrue(ex.getMessage().startsWith("Invalid JSON: "));
        assertFalse(ex.getMessage().startsWith("Invalid JSON: Invalid JSON:"));
        assertEquals(-1, JsonUtil.getArrayCount("{\"name\":"));
    }
}
