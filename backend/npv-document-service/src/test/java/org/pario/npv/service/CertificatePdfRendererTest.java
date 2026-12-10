package org.pario.npv.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.pario.npv.api.response.CertificateContentResponse;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The certificate of submission PDF (PAR-4): the base design on page 1, the specified schedule
 * after it, and the stamp code on both, all drawn from the composed certificate content.
 */
class CertificatePdfRendererTest {

    private static final String CODE = "3FA9C0D1E2B47788";

    private final CertificatePdfRenderer renderer = new CertificatePdfRenderer("Nigeria Property Vault");

    private CertificateContentResponse.CertificateContentResponseBuilder content() {
        return CertificateContentResponse.builder()
                .certificateNo("NPV-20261203-AB12CD34")
                .propertyId(42L)
                .registeredDate(LocalDateTime.of(2026, 12, 3, 10, 15))
                .owner("Ada Obi")
                .registeredBy("Chidi Eze")
                .location("12 Allen Avenue, Ikeja, Lagos")
                .statement("This Certificate of Submission shows that on 3 December 2026, the interest of Ada Obi "
                        + "in land located at 12 Allen Avenue, Ikeja, Lagos was registered by Chidi Eze.")
                .documentsSubmitted(List.of(
                        "Survey plan showing the land said to belong to Ada Obi at 12 Allen Avenue, Ikeja, Lagos.",
                        "Deed of assignment between Emeka Okonkwo as seller and Ada Obi as buyer for the purchase "
                                + "of 12 Allen Avenue, Ikeja, Lagos."))
                .signatory("Nigeria Property Vault")
                .verificationCode(CODE)
                .verificationUrl("https://npv.pario.ng/verify-certificate?certificateNo=NPV-20261203-AB12CD34&code=" + CODE);
    }

    private static String pageText(PDDocument document, int page) throws IOException {
        PDFTextStripper stripper = new PDFTextStripper();
        stripper.setStartPage(page);
        stripper.setEndPage(page);
        return stripper.getText(document).replaceAll("\\s+", " ");
    }

    @Test
    void rendersTheDesignOnAnA4CoverAndTheScheduleAfterIt() throws IOException {
        byte[] pdf = renderer.render(content().build());

        assertTrue(new String(pdf, 0, 5, java.nio.charset.StandardCharsets.US_ASCII).startsWith("%PDF-"));
        try (PDDocument document = Loader.loadPDF(pdf)) {
            assertEquals(2, document.getNumberOfPages());
            for (PDPage page : document.getPages()) {
                assertEquals(PDRectangle.A4.getWidth(), page.getMediaBox().getWidth(), 0.5);
                assertEquals(PDRectangle.A4.getHeight(), page.getMediaBox().getHeight(), 0.5);
            }
            assertEquals("Certificate of Submission NPV-20261203-AB12CD34", document.getDocumentInformation().getTitle());

            String cover = pageText(document, 1);
            assertTrue(cover.contains("This Certificate of Submission"), cover);
            assertTrue(cover.contains("The address of the listed property"), cover);
            assertTrue(cover.contains("CERTIFICATE OF SUBMISSION"), cover);
            assertTrue(cover.contains("FROM NIGERIA PROPERTY VAULT"), cover);
            // The statement under the script heading, without repeating the heading.
            assertTrue(cover.contains("shows that on 3 December 2026, the interest of Ada Obi"), cover);
            assertTrue(cover.contains("ADA OBI"), cover);
            assertTrue(cover.contains("12 Allen Avenue, Ikeja, Lagos"), cover);
            assertTrue(cover.matches(".*NPV: ?NPV-20261203-AB12CD34.*"), cover);
            assertTrue(cover.contains("03 - 12 - 2026"), cover);
            assertTrue(cover.contains("Stamp code " + CODE), cover);

            String schedule = pageText(document, 2);
            assertTrue(schedule.contains("Unique title identification number NPV-20261203-AB12CD34"), schedule);
            assertTrue(schedule.contains("Date of registration 3 December 2026"), schedule);
            assertTrue(schedule.contains("Registered by Chidi Eze"), schedule);
            assertTrue(schedule.contains("Documents Submitted"), schedule);
            assertTrue(schedule.contains("1. Survey plan showing the land said to belong to Ada Obi"), schedule);
            assertTrue(schedule.contains("2. Deed of assignment between Emeka Okonkwo as seller"), schedule);
            assertTrue(schedule.contains("3FA9 C0D1 E2B4 7788"), schedule);
            // The address is broken across lines to stay inside the frame; it is all there.
            assertTrue(schedule.replace(" ", "").contains(
                    "https://npv.pario.ng/verify-certificate?certificateNo=NPV-20261203-AB12CD34&code=" + CODE), schedule);
        }
    }

    @Test
    void embedsEveryFontItDraws() throws IOException {
        try (PDDocument document = Loader.loadPDF(renderer.render(content().build()))) {
            int fonts = 0;
            for (PDPage page : document.getPages()) {
                for (COSName name : page.getResources().getFontNames()) {
                    PDFont font = page.getResources().getFont(name);
                    assertTrue(font.isEmbedded(), font.getName() + " is not embedded");
                    fonts++;
                }
            }
            assertTrue(fonts >= 4, "expected the title, script and body fonts, found " + fonts);
        }
    }

    @Test
    void theBrandLineFollowsConfiguration() throws IOException {
        byte[] pdf = new CertificatePdfRenderer("My Property Vault").render(content().build());
        try (PDDocument document = Loader.loadPDF(pdf)) {
            String cover = pageText(document, 1);
            assertTrue(cover.contains("FROM MY PROPERTY VAULT"), cover);
            assertEquals("My Property Vault", document.getDocumentInformation().getAuthor());
        }
    }

    @Test
    void aCertificateWithoutAStampCodeSaysSoAndDrawsNoBarcode() throws IOException {
        byte[] pdf = renderer.render(content().verificationCode(null)
                .verificationUrl("https://npv.pario.ng/verify-certificate?certificateNo=NPV-20261203-AB12CD34").build());
        try (PDDocument document = Loader.loadPDF(pdf)) {
            assertFalse(pageText(document, 1).contains("Stamp code"));
            assertTrue(pageText(document, 2).contains("No stamp code is available for this certificate."));
        }
    }

    @Test
    void sparseContentStillRendersWithNeutralWording() throws IOException {
        byte[] pdf = renderer.render(CertificateContentResponse.builder().certificateNo("NPV-1").build());
        try (PDDocument document = Loader.loadPDF(pdf)) {
            String cover = pageText(document, 1);
            assertTrue(cover.contains("THE REGISTERED OWNER"), cover);
            assertTrue(cover.contains("The address on record"), cover);
            String schedule = pageText(document, 2);
            assertTrue(schedule.contains("No supporting document is recorded against this submission."), schedule);
            assertTrue(schedule.contains("Date of registration Not stated"), schedule);
        }
    }

    @Test
    void aLongScheduleFlowsOntoFurtherPagesWithoutLosingALine() throws IOException {
        List<String> lines = new ArrayList<>();
        IntStream.rangeClosed(1, 40).forEach(index -> lines.add("Further supporting document number " + index
                + " submitted for 12 Allen Avenue, Ikeja, Lagos, recorded against this registration."));
        byte[] pdf = renderer.render(content().documentsSubmitted(lines).build());
        try (PDDocument document = Loader.loadPDF(pdf)) {
            assertTrue(document.getNumberOfPages() > 2, "expected the schedule to continue");
            String all = new PDFTextStripper().getText(document).replaceAll("\\s+", " ");
            for (int index = 1; index <= 40; index++) {
                assertTrue(all.contains(index + ". Further supporting document number " + index + " "), "line " + index);
            }
            assertTrue(all.contains("Signed by"));
        }
    }

    @Test
    void namesAndAddressesOutsideTheFontsDegradeInsteadOfFailing() throws IOException {
        byte[] pdf = renderer.render(content()
                .owner("Adébáyọ̀ Ọláolúwa 王伟")
                .location("Plot 7,\nỌ̀wọ̀ Road\tAkure")
                .build());
        try (PDDocument document = Loader.loadPDF(pdf)) {
            String cover = pageText(document, 1);
            assertTrue(cover.contains("ADÉBÁY"), cover);
            assertTrue(cover.contains("Road Akure"), cover);
        }
    }

    @Test
    void longAddressesAreWrappedInsideTheFrame() throws IOException {
        String address = "Block 14, Plot 22, Lekki Phase One Residential Scheme, off Admiralty Way, "
                + "behind the Civic Centre, Eti-Osa Local Government Area, Lagos State, Nigeria";
        byte[] pdf = renderer.render(content().location(address).build());
        try (PDDocument document = Loader.loadPDF(pdf)) {
            String cover = pageText(document, 1);
            assertTrue(cover.contains("Lekki Phase One Residential Scheme"), cover);
            assertTrue(cover.contains("Lagos State, Nigeria"), cover);
        }
    }

    @Test
    void aTokenWiderThanTheLineIsBrokenRatherThanOverflowing() throws IOException {
        try (PDDocument document = new PDDocument()) {
            PDFont font = org.apache.pdfbox.pdmodel.font.PDType0Font.load(document,
                    getClass().getResourceAsStream("/certificate/fonts/Lato-Regular.ttf"));
            String url = "https://npv.pario.ng/verify-certificate?certificateNo=NPV-20261203-AB12CD34&code=" + CODE;
            List<String> lines = renderer.wrap(font, "Verify at " + url, 20, 400);
            assertTrue(lines.size() > 2, lines.toString());
            for (String line : lines) {
                assertTrue(font.getStringWidth(line) / 1000f * 20 <= 400, line);
            }
            assertEquals("Verify at " + url, lines.get(0) + " " + String.join("", lines.subList(1, lines.size())));
        }
    }

    @Test
    void code39FramesTheValueAndDropsWhatItCannotCarry() {
        assertEquals("*3FA9*", CertificatePdfRenderer.Code39.symbols("3fa9"));
        assertEquals("*AB*", CertificatePdfRenderer.Code39.symbols("a*b!"));
        assertEquals("", CertificatePdfRenderer.Code39.symbols("!!"));
        assertTrue(CertificatePdfRenderer.Code39.bars("!!").isEmpty());

        // Five bars per symbol, and the last bar ends exactly at the computed width.
        List<float[]> bars = CertificatePdfRenderer.Code39.bars(CODE);
        assertEquals((CODE.length() + 2) * 5, bars.size());
        float[] last = bars.get(bars.size() - 1);
        assertEquals(CertificatePdfRenderer.Code39.width(CODE), last[0] + last[1], 0.001);
    }
}
