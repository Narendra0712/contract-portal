package com.example.portal.pdf;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;

/**
 * The rule that turns a customer's userdetails row into the PDF open-password:
 * <pre>first four letters of the name  +  date of birth as DDMMYY</pre>
 * Example: "Sample Customer", born 15/06/1990 -> {@code SAMP150690} (with the default upper-case setting).
 * Only letters count (spaces, dots, digits are skipped, so "A K Sharma" gives AKSH). A name with fewer than
 * four letters, or a missing date of birth, gives no password - the caller must then refuse to create the PDF.
 */
public final class PdfPasswordPolicy {

    private static final DateTimeFormatter DDMMYY = DateTimeFormatter.ofPattern("ddMMyy");

    private PdfPasswordPolicy() {
    }

    /** @param letterCase "upper" (default), "lower" or "keep" (name letters exactly as stored) */
    public static Optional<String> derive(String fullName, LocalDate dateOfBirth, String letterCase) {
        if (fullName == null || dateOfBirth == null) {
            return Optional.empty();
        }
        StringBuilder letters = new StringBuilder(4);
        for (int i = 0; i < fullName.length() && letters.length() < 4; i++) {
            char ch = fullName.charAt(i);
            if (Character.isLetter(ch)) {
                letters.append(ch);
            }
        }
        if (letters.length() < 4) {
            return Optional.empty();
        }
        String prefix = letters.toString();
        if ("lower".equalsIgnoreCase(letterCase)) {
            prefix = prefix.toLowerCase(Locale.ROOT);
        } else if (!"keep".equalsIgnoreCase(letterCase)) {
            prefix = prefix.toUpperCase(Locale.ROOT);
        }
        return Optional.of(prefix + dateOfBirth.format(DDMMYY));
    }
}
