package io.snakeorcamel.jsonprettier;

import com.google.gson.*;

public final class JsonUtil {

    private JsonUtil() {}

    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .serializeNulls()
            .disableHtmlEscaping()
            .create();

    public record FormatResult(String formatted, int arrayCount) {}

    public static FormatResult format(String json) {
        if (json == null || json.trim().isEmpty()) {
            return new FormatResult("", -1);
        }

        try {
            JsonElement jsonElement = JsonParser.parseString(json);
            int arrayCount =
                    jsonElement.isJsonArray() ? jsonElement.getAsJsonArray().size() : -1;
            return new FormatResult(GSON.toJson(jsonElement), arrayCount);
        } catch (JsonParseException e) {
            throw new IllegalArgumentException("Invalid JSON: " + e.getMessage(), e);
        }
    }

    public static String prettify(String json) {
        return format(json).formatted();
    }

    public static int getArrayCount(String json) {
        if (json == null || json.trim().isEmpty()) {
            return -1;
        }

        try {
            JsonElement jsonElement = JsonParser.parseString(json);
            if (jsonElement.isJsonArray()) {
                JsonArray array = jsonElement.getAsJsonArray();
                return array.size();
            }
            return -1;
        } catch (JsonParseException e) {
            return -1;
        }
    }
}
