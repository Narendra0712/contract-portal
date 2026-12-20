package com.example.portal.pdf;

/** The customer's name or date of birth is missing in the userdetails table, so no (unprotected) PDF is produced. */
public class MissingPdfPasswordException extends IllegalArgumentException {

    public MissingPdfPasswordException(String accountNo) {
        super("The PDF password cannot be built for account " + accountNo
                + " (name or date of birth missing in the customer details), so the document was not created.");
    }
}
