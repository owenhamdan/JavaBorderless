package com.borderless.config;

import com.borderless.eligibility.EligibilityEngine;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Makes the Role 02 eligibility engine available as a Spring bean.
 * The engine is a plain Java class, so Spring cannot find it by itself.
 */
@Configuration
public class EngineConfig {

    @Bean
    public EligibilityEngine eligibilityEngine() {
        // Default rule order: work authorization, sponsorship, qualifications.
        return new EligibilityEngine();
    }
}
