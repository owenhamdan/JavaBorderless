package com.borderless.web.form;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ListInputTest {

    @Test
    void parse_splitsOnCommasAndTrimsEachValue() {
        assertEquals(Set.of("ES", "PT", "GB"), ListInput.parse(" ES ,PT,  GB "));
    }

    @Test
    void parse_keepsTheOrderTheUserTyped() {
        assertEquals(List.of("SQL", "Java", "Git"), List.copyOf(ListInput.parse("SQL, Java, Git")));
    }

    @Test
    void parse_ignoresEmptyEntries() {
        assertEquals(Set.of("Java", "SQL"), ListInput.parse(",Java,, ,SQL,"));
    }

    @Test
    void parse_dropsRepeatedValues() {
        assertEquals(Set.of("ES"), ListInput.parse("ES, ES"));
    }

    @Test
    void parse_keepsSpacesInsideAValue() {
        assertEquals(Set.of("Spring Boot"), ListInput.parse(" Spring Boot "));
    }

    @Test
    void parse_returnsNothing_whenTheBoxIsEmptyBlankOrMissing() {
        assertTrue(ListInput.parse("").isEmpty());
        assertTrue(ListInput.parse("   ").isEmpty());
        assertTrue(ListInput.parse(null).isEmpty());
    }
}
