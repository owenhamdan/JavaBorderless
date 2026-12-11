package com.borderless.web.view;

import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Turns the two-letter country codes the system stores into names people recognise.
 * Templates use it as {@code @countries}. The names come from the JDK, so no list is kept here.
 */
@Component
public class Countries {

    /** A country code with its English name, for the suggestions on the forms. */
    public record Country(String code, String name) {
    }

    private final List<Country> all = Arrays.stream(Locale.getISOCountries())
            .map(code -> new Country(code, name(code)))
            .sorted(Comparator.comparing(Country::name))
            .toList();

    /** The JDK's placeholder name for the code ZZ, which stands for "no real country". */
    private static final String PLACEHOLDER_NAME = "Unknown Region";

    /** "ES" gives "Spain". A code the JDK does not know is returned unchanged. */
    public String name(String code) {
        String normalized = normalize(code);
        String name = new Locale("", normalized).getDisplayCountry(Locale.ENGLISH);
        return name.isBlank() || name.equals(PLACEHOLDER_NAME) ? normalized : name;
    }

    /** "ES" gives "Spain (ES)". A code the JDK does not know is shown on its own. */
    public String label(String code) {
        String normalized = normalize(code);
        String name = name(normalized);
        return name.equals(normalized) ? normalized : name + " (" + normalized + ")";
    }

    /** Every ISO country, sorted by name. */
    public List<Country> all() {
        return all;
    }

    private static String normalize(String code) {
        return code == null ? "" : code.strip().toUpperCase(Locale.ROOT);
    }
}
