package com.borderless.dto;

/** Shared validation rule for two-letter country codes such as "ES" or "GB". */
final class CountryCode {

    static final String REGEX = "\\s*[A-Za-z]{2}\\s*";
    static final String MESSAGE = "must be a two-letter country code, for example ES";

    private CountryCode() {
    }
}
