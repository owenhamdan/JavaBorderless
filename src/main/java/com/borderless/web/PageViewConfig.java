package com.borderless.web;

import org.springframework.context.annotation.Configuration;
import org.thymeleaf.spring6.view.ThymeleafViewResolver;

/**
 * Makes every page answer as HTML, whatever the address looks like.
 *
 * <p>By default Thymeleaf guesses the content type from the end of the address, so the
 * error page for {@code /css/missing.css} or {@code /candidates/1.json} would be labelled
 * as a stylesheet or as JSON although its body is HTML. Every template in this
 * application is an HTML page, so the guess is switched off.
 */
@Configuration
public class PageViewConfig {

    public PageViewConfig(ThymeleafViewResolver pages) {
        pages.setForceContentType(true);
    }
}
