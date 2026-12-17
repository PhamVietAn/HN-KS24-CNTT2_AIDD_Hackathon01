package com.pawcare.service;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class SystemDate {
    private final LocalDate today;
    public SystemDate(@Value("${pawcare.today:2026-12-20}") String configuredToday) {
        today = parse(configuredToday, "PAWCARE_TODAY");
    }
    public LocalDate today() { return today; }

    public LocalDate parse(String value, String field) {
        if (value == null || !value.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {
            throw invalid(field);
        }
        try {
            LocalDate date = LocalDate.parse(value);
            if (date.getYear() < 1000) throw invalid(field);
            return date;
        } catch (DateTimeParseException exception) {
            throw invalid(field);
        }
    }

    private ApiException invalid(String field) {
        return new ApiException(HttpStatus.BAD_REQUEST, field + " must be a valid date in YYYY-MM-DD format");
    }
}
