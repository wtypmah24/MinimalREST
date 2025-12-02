package utils;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class JsonUtilsTest {

    @Test
    public void testToJson_simpleStrings() {
        Map<String, Object> map = Map.of(
                "login", "user",
                "role", "ADMIN"
        );

        String json = JsonUtils.toJson(map);

        assertTrue(json.contains("\"login\":\"user\""));
        assertTrue(json.contains("\"role\":\"ADMIN\""));
        assertEquals(2, json.chars().filter(ch -> ch == ':').count());
    }

    @Test
    public void testToJson_numbersAndNull() {
        Map<String, Object> map = new HashMap<>();
        map.put("age", 25);
        map.put("score", 12.5);
        map.put("misc", null);

        String json = JsonUtils.toJson(map);

        assertTrue(json.contains("\"age\":25"));
        assertTrue(json.contains("\"score\":12.5"));
        assertTrue(json.contains("\"misc\":null"));
    }

    @Test
    public void testToJson_stringEscaping() {
        Map<String, Object> map = Map.of(
                "msg", "Hello \"world\" \\ test"
        );

        String json = JsonUtils.toJson(map);

        assertTrue(json.contains("\\\"world\\\""));
        assertTrue(json.contains("\\\\"));
    }

    @Test
    public void testParseFlatStringValues_basic() {
        String json = "{\"login\":\"user\",\"password\":\"123\"}";
        Map<String, String> result = JsonUtils.parseFlatStringValues(json);

        assertEquals("user", result.get("login"));
        assertEquals("123", result.get("password"));
        assertEquals(2, result.size());
    }

    @Test
    public void testParseFlatStringValues_numbers() {
        String json = "{\"age\":25,\"score\":12.5}";
        Map<String, String> result = JsonUtils.parseFlatStringValues(json);

        assertEquals("25", result.get("age"));
        assertEquals("12.5", result.get("score"));
        assertEquals(2, result.size());
    }

    @Test
    public void testParseFlatStringValues_null() {
        String json = "{\"a\":null}";
        Map<String, String> result = JsonUtils.parseFlatStringValues(json);

        assertEquals("null", result.get("a"));
    }

    @Test
    public void testParseFlatStringValues_emptyObject() {
        Map<String, String> result = JsonUtils.parseFlatStringValues("{}");
        assertTrue(result.isEmpty());
    }

    @Test
    public void testParseFlatStringValues_missingBraces() {
        assertTrue(JsonUtils.parseFlatStringValues("login:\"user\"").isEmpty());
        assertTrue(JsonUtils.parseFlatStringValues("").isEmpty());
        assertTrue(JsonUtils.parseFlatStringValues(null).isEmpty());
    }

    @Test
    public void testParseFlatStringValues_stringEscaping() {
        String json = "{\"msg\":\"Hello \\\"world\\\" \\\\ test\"}";
        Map<String, String> result = JsonUtils.parseFlatStringValues(json);

        assertEquals("Hello \"world\" \\ test", result.get("msg"));
    }

    @Test
    public void testParseFlatStringValues_extraSpaces() {
        String json = "{  \"a\"  :  \"1\"  , \"b\" :  \"2\" }";
        Map<String, String> result = JsonUtils.parseFlatStringValues(json);

        assertEquals("1", result.get("a"));
        assertEquals("2", result.get("b"));
    }
}