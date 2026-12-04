package com.kcalgoal.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MiniJsonTest {

    @Test
    void readsObjectsArraysAndValues() {
        Map<String, Object> m = MiniJson.parseObject(
                " {\"a\": \"x\", \"n\": 12.5, \"t\": true, \"f\": false, \"z\": null, \"arr\": [\"p\", \"q\"], \"o\": {\"k\": 1}} ");
        assertEquals("x", m.get("a"));
        assertEquals(12.5, (Double) m.get("n"), 1e-9);
        assertEquals(Boolean.TRUE, m.get("t"));
        assertEquals(Boolean.FALSE, m.get("f"));
        assertNull(m.get("z"));
        assertTrue(m.containsKey("z"));
        assertEquals(List.of("p", "q"), m.get("arr"));
        assertEquals(1.0, (Double) ((Map<?, ?>) m.get("o")).get("k"), 1e-9);
    }

    @Test
    void readsEscapes() {
        Map<String, Object> m = MiniJson.parseObject("{\"s\":\"a\\\"b\\\\c\\n\\u0041\"}");
        assertEquals("a\"b\\c\nA", m.get("s"));
    }

    @Test
    void emptyContainersWork() {
        assertTrue(MiniJson.parseObject("{}").isEmpty());
        assertEquals(List.of(), MiniJson.parseObject("{\"a\":[]}").get("a"));
    }

    @Test
    void badJsonIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> MiniJson.parse("{\"a\":"));
        assertThrows(IllegalArgumentException.class, () -> MiniJson.parse("{\"a\":1} extra"));
        assertThrows(IllegalArgumentException.class, () -> MiniJson.parse("{a:1}"));
        assertThrows(IllegalArgumentException.class, () -> MiniJson.parse("[1,"));
        assertThrows(IllegalArgumentException.class, () -> MiniJson.parseObject("[1]"));
        assertThrows(IllegalArgumentException.class, () -> MiniJson.parse("\"open"));
    }
}
