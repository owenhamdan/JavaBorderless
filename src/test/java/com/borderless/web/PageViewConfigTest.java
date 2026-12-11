package com.borderless.web;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.thymeleaf.spring6.view.ThymeleafViewResolver;

/** Unit test: the configuration switches off Thymeleaf's guess of the content type. */
class PageViewConfigTest {

    @Test
    void pagesAlwaysAnswerWithTheirOwnContentType() {
        ThymeleafViewResolver pages = new ThymeleafViewResolver();
        assertFalse(pages.getForceContentType(), "Thymeleaf guesses from the address by default");

        new PageViewConfig(pages);

        assertTrue(pages.getForceContentType());
    }
}
