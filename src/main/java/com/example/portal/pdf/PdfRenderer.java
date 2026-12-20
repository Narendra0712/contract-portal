package com.example.portal.pdf;

/** Turns contract data into a PDF that can only be opened with the given password. */
public interface PdfRenderer {

    byte[] render(ContractNoteData data, String openPassword);
}
