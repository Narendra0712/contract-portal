package com.example.portal;

import com.example.portal.pdf.PdfPasswordPolicy;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class PdfPasswordPolicyTests {

    private static final LocalDate DOB = LocalDate.of(1990, 6, 15);

    @Test
    void firstFourLettersPlusDdMmYy() {
        assertEquals("SAMP150690", PdfPasswordPolicy.derive("Sample Customer", DOB, "upper").get());
        assertEquals("samp150690", PdfPasswordPolicy.derive("Sample Customer", DOB, "lower").get());
        assertEquals("Samp150690", PdfPasswordPolicy.derive("Sample Customer", DOB, "keep").get());
    }

    @Test
    void onlyLettersCountAndTwoDigitYearIsPadded() {
        assertEquals("AKSH050105", PdfPasswordPolicy.derive("A. K. Sharma", LocalDate.of(2005, 1, 5), "upper").get());
    }

    @Test
    void noPasswordWhenNameOrDobIsMissingOrTooShort() {
        assertFalse(PdfPasswordPolicy.derive(null, DOB, "upper").isPresent());
        assertFalse(PdfPasswordPolicy.derive("Sample", null, "upper").isPresent());
        assertFalse(PdfPasswordPolicy.derive("Al", DOB, "upper").isPresent());
    }
}
