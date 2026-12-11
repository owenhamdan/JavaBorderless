package com.borderless.web.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CountriesTest {

    private final Countries countries = new Countries();

    @ParameterizedTest
    @CsvSource({"ES, Spain", "GB, United Kingdom", "MX, Mexico", "CA, Canada"})
    void name_givesTheEnglishNameOfTheSeedCountries(String code, String name) {
        assertEquals(name, countries.name(code));
    }

    @Test
    void name_acceptsLowerCaseAndSpaces() {
        assertEquals("Spain", countries.name(" es "));
    }

    @Test
    void name_returnsTheCodeItself_whenTheCountryIsUnknown() {
        assertEquals("QQ", countries.name("qq"));
    }

    @Test
    void nameAndLabel_showOnlyTheCode_forTheJdkPlaceholderCountry() {
        // The JDK calls ZZ "Unknown Region"; a person should just see the code they typed.
        assertEquals("ZZ", countries.name("zz"));
        assertEquals("ZZ", countries.label("ZZ"));
    }

    @Test
    void label_showsNameAndCode() {
        assertEquals("Spain (ES)", countries.label("es"));
    }

    @Test
    void label_showsOnlyTheCode_whenTheCountryIsUnknown() {
        assertEquals("QQ", countries.label("QQ"));
    }

    @Test
    void nameAndLabel_doNotFail_whenTheCodeIsMissing() {
        assertEquals("", countries.name(null));
        assertEquals("", countries.label(null));
        assertEquals("", countries.label("  "));
    }

    @Test
    void all_listsEveryCountrySortedByName() {
        List<Countries.Country> all = countries.all();
        List<String> names = all.stream().map(Countries.Country::name).toList();

        assertTrue(all.contains(new Countries.Country("ES", "Spain")));
        assertTrue(all.size() > 200);
        assertEquals(names.stream().sorted().toList(), names);
    }
}
