package org.pario.npv.service;

import org.apache.fontbox.ttf.TTFParser;
import org.apache.fontbox.ttf.TrueTypeFont;
import org.apache.pdfbox.io.RandomAccessReadBuffer;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState;
import org.pario.npv.api.response.CertificateContentResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.text.Normalizer;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Draws the certificate of submission as a PDF, following the base design template
 * ({@code CERTIFICATE UPDATE.png}, PAR-4).
 *
 * <p><strong>Page 1</strong> is the design: purple frame over a tiled vault watermark, the vault
 * logo, the title, the registration statement, the "I hereby certify that" ribbon with the
 * claimant's name, the property address, and a footer of the certificate number, a seal carrying
 * the approval date and the signature block. Under the certificate number it adds what the
 * product owner asked for to authenticate a certificate: the stamp code and its barcode.
 *
 * <p><strong>Page 2 onward</strong> is the schedule the specification requires and the design has
 * no room for: the unique title identification number, the documents actually submitted, the
 * signatory, and the stamp code with the address where it can be checked.
 *
 * <p>All wording comes from {@link CertificateContentResponse}, so the PDF says exactly what the
 * content endpoint and the verification page say. Layout is expressed in the design's own pixel
 * grid (1464 x 2000) and scaled onto A4, so a change to the design can be carried over by reading
 * coordinates off the image. Fonts are embedded (SIL OFL, see {@code certificate/fonts}); text in
 * a script a font cannot draw degrades to its unaccented form rather than failing the download.
 */
@Component
public class CertificatePdfRenderer {

    static final Color PURPLE = new Color(0x72, 0x0B, 0x73);
    private static final Color GREY = new Color(0x4A, 0x4A, 0x4A);
    private static final Color INK = new Color(0x11, 0x11, 0x11);

    /** The design's watermark is barely there; the source tile is stronger, so it is drawn translucent. */
    private static final float WATERMARK_ALPHA = 0.45f;

    private static final float DESIGN_WIDTH = 1464f;
    private static final float DESIGN_HEIGHT = 2000f;
    private static final PDRectangle PAGE = PDRectangle.A4;
    private static final float SCALE = PAGE.getWidth() / DESIGN_WIDTH;
    private static final float OFFSET_Y = (PAGE.getHeight() - DESIGN_HEIGHT * SCALE) / 2f;

    private static final DateTimeFormatter SEAL_DATE = DateTimeFormatter.ofPattern("dd - MM - yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter LONG_DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);
    private static final String STATEMENT_LEAD = "This Certificate of Submission";

    private static final Map<String, byte[]> RESOURCES = new ConcurrentHashMap<>();

    private final String brandName;

    public CertificatePdfRenderer(@Value("${certificate.brand-name:Nigeria Property Vault}") String brandName) {
        this.brandName = brandName == null || brandName.isBlank() ? "Nigeria Property Vault" : brandName.trim();
    }

    /** The certificate as PDF bytes. */
    public byte[] render(CertificateContentResponse content) {
        try (PDDocument document = new PDDocument()) {
            Assets assets = new Assets(document);
            describe(document, content);
            drawCover(document, assets, content);
            drawSchedule(document, assets, content);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            document.save(out);
            return out.toByteArray();
        } catch (IOException failure) {
            throw new UncheckedIOException("Could not render the certificate of submission", failure);
        }
    }

    private void describe(PDDocument document, CertificateContentResponse content) {
        PDDocumentInformation info = document.getDocumentInformation();
        info.setTitle("Certificate of Submission " + text(content.getCertificateNo()));
        info.setAuthor(brandName);
        info.setSubject("Certificate of Submission");
        info.setCreator(brandName);
        Calendar created = new GregorianCalendar(TimeZone.getTimeZone("UTC"));
        info.setCreationDate(created);
    }

    // ------------------------------------------------------------------ page 1: the design

    private void drawCover(PDDocument document, Assets a, CertificateContentResponse content) throws IOException {
        PDPage page = new PDPage(PAGE);
        document.addPage(page);
        try (PDPageContentStream s = new PDPageContentStream(document, page)) {
            drawFrame(s, a);
            image(s, a.logo, 668, 220, 127, 170);

            // Title, two lines; the brand line shrinks rather than overflowing the frame.
            centredFitted(s, a.title, PURPLE, "CERTIFICATE OF SUBMISSION", 62, 1240, 520);
            centredFitted(s, a.title, PURPLE, "FROM " + brandName.toUpperCase(Locale.ENGLISH), 62, 1240, 605);

            centredFitted(s, a.script, GREY, STATEMENT_LEAD, 58, 1100, 795);
            String tail = statementTail(content);
            float size = sizeToFit(a.body, tail, 31, 24, 900, 4);
            List<String> statement = wrap(a.body, tail, size, 900);
            float baseline = 872;
            for (String line : statement) {
                centred(s, a.body, INK, line, size, baseline);
                baseline += size * 1.25f;
            }

            image(s, a.banner, 490, 1028, 482, 56);
            centred(s, a.script, Color.WHITE, "I hereby certify that", 26, 1066);

            String owner = text(content.getOwner());
            centredFitted(s, a.title, PURPLE, (owner.isEmpty() ? "the registered owner" : owner).toUpperCase(Locale.ENGLISH),
                    40, 1200, 1160);
            centred(s, a.script, GREY, "is hereby the certified ownership of the listed property", 22, 1226);

            centredFitted(s, a.script, GREY, "The address of the listed property", 56, 1100, 1355);
            String location = text(content.getLocation());
            String place = location.isEmpty() ? "The address on record" : location;
            float addressSize = sizeToFit(a.body, place, 30, 22, 1150, 3);
            List<String> address = wrap(a.body, place, addressSize, 1150);
            baseline = 1430;
            for (String line : address) {
                centred(s, a.body, INK, line, addressSize, baseline);
                baseline += addressSize * 1.3f;
            }

            drawFooter(s, a, content);
        }
    }

    private void drawFooter(PDPageContentStream s, Assets a, CertificateContentResponse content) throws IOException {
        // Certificate number, bottom left, "NPV:" in bold as in the design.
        String number = text(content.getCertificateNo());
        float labelSize = 30;
        String label = "NPV:";
        float labelWidth = width(a.bodyBold, label, labelSize) + 10;
        float numberSize = fit(a.body, number, 28, 18, 400 - labelWidth);
        write(s, a.bodyBold, INK, label, labelSize, 200, 1825);
        write(s, a.body, INK, number, numberSize, 200 + labelWidth, 1825);

        // The stamp: code and barcode, so a printed certificate can be checked against the register.
        String code = text(content.getVerificationCode());
        if (!code.isEmpty()) {
            barcode(s, code, 200, 1848, 300, 46);
            write(s, a.body, INK, "Stamp code " + code, 17, 200, 1916);
        }

        // Seal with the approval date.
        image(s, a.seal, 620, 1668, 226, 221);
        if (content.getRegisteredDate() != null) {
            centred(s, a.bodyBold, Color.WHITE, SEAL_DATE.format(content.getRegisteredDate()), 24, 1789);
        }

        // Signature block.
        image(s, a.signature, 1055, 1668, 260, 123);
        float signSize = fit(a.title, brandName.toUpperCase(Locale.ENGLISH), 28, 16, 400);
        float signWidth = width(a.title, brandName.toUpperCase(Locale.ENGLISH), signSize);
        write(s, a.title, INK, brandName.toUpperCase(Locale.ENGLISH), signSize, 1168 - signWidth / 2f, 1830);
    }

    // ------------------------------------------------------------------ page 2+: the schedule

    private void drawSchedule(PDDocument document, Assets a, CertificateContentResponse content) throws IOException {
        Flow flow = new Flow(document, a);
        flow.start();
        flow.centredLine(a.title, PURPLE, "CERTIFICATE OF SUBMISSION", 46);
        flow.centredLine(a.script, GREY, "Schedule of registration", 36);
        flow.gap(20);

        flow.paragraph(a.body, INK, text(content.getStatement()), 26);
        flow.gap(14);
        flow.field(a, "Unique title identification number", text(content.getCertificateNo()));
        flow.field(a, "Date of registration", content.getRegisteredDate() == null
                ? "Not stated" : LONG_DATE.format(content.getRegisteredDate()));
        flow.field(a, "Registered by", text(content.getRegisteredBy()).isEmpty() ? "Not stated" : content.getRegisteredBy());
        flow.gap(20);

        flow.line(a.bodyBold, PURPLE, "Documents Submitted", 30);
        List<String> documents = content.getDocumentsSubmitted() == null ? List.of() : content.getDocumentsSubmitted();
        if (documents.isEmpty()) {
            flow.paragraph(a.body, INK, "No supporting document is recorded against this submission.", 25);
        }
        for (int index = 0; index < documents.size(); index++) {
            flow.numbered(a.body, (index + 1) + ".", documents.get(index), 25);
        }

        flow.gap(30);
        flow.signatureBlock(content);
        flow.finish();
    }

    /** Lays text down the schedule pages, starting a new framed page when one is full. */
    private final class Flow {
        private static final float LEFT = 150;
        private static final float RIGHT = 1314;
        private static final float TOP = 200;
        private static final float BOTTOM = 1860;

        private final PDDocument document;
        private final Assets a;
        private PDPageContentStream s;
        private float y;

        Flow(PDDocument document, Assets a) {
            this.document = document;
            this.a = a;
        }

        void start() throws IOException {
            PDPage page = new PDPage(PAGE);
            document.addPage(page);
            s = new PDPageContentStream(document, page);
            drawFrame(s, a);
            image(s, a.logo, 700, 90, 64, 86);
            y = TOP;
        }

        void finish() throws IOException {
            if (s != null) {
                s.close();
                s = null;
            }
        }

        void ensure(float height) throws IOException {
            if (y + height > BOTTOM) {
                finish();
                start();
            }
        }

        void gap(float height) {
            y += height;
        }

        void centredLine(PDFont font, Color colour, String value, float size) throws IOException {
            ensure(size * 1.4f);
            y += size;
            centredFitted(s, font, colour, value, size, RIGHT - LEFT, y);
            y += size * 0.4f;
        }

        void line(PDFont font, Color colour, String value, float size) throws IOException {
            ensure(size * 1.5f);
            y += size;
            write(s, font, colour, value, size, LEFT, y);
            y += size * 0.5f;
        }

        void paragraph(PDFont font, Color colour, String value, float size) throws IOException {
            for (String part : wrap(font, value, size, RIGHT - LEFT)) {
                ensure(size * 1.45f);
                y += size * 1.45f;
                write(s, font, colour, part, size, LEFT, y);
            }
        }

        void numbered(PDFont font, String marker, String value, float size) throws IOException {
            float indent = 50;
            List<String> parts = wrap(font, value, size, RIGHT - LEFT - indent);
            for (int index = 0; index < parts.size(); index++) {
                ensure(size * 1.45f);
                y += size * 1.45f;
                if (index == 0) {
                    write(s, a.bodyBold, INK, marker, size, LEFT, y);
                }
                write(s, font, INK, parts.get(index), size, LEFT + indent, y);
            }
            y += size * 0.35f;
        }

        void field(Assets assets, String label, String value) throws IOException {
            float size = 25;
            float column = 460;
            List<String> parts = wrap(assets.body, value, size, RIGHT - LEFT - column);
            for (int index = 0; index < parts.size(); index++) {
                ensure(size * 1.45f);
                y += size * 1.45f;
                if (index == 0) {
                    write(s, assets.bodyBold, INK, label, size, LEFT, y);
                }
                write(s, assets.body, INK, parts.get(index), size, LEFT + column, y);
            }
        }

        void signatureBlock(CertificateContentResponse content) throws IOException {
            String code = text(content.getVerificationCode());
            String url = text(content.getVerificationUrl());
            List<String> urlLines = url.isEmpty() ? List.of() : wrap(a.body, "Verify at " + url, 20, 560);
            float height = 300 + urlLines.size() * 28;
            ensure(height);
            float top = y;

            write(s, a.bodyBold, INK, "Signed by", 25, LEFT, top + 30);
            image(s, a.signature, LEFT, top + 45, 220, 104);
            String signatory = text(content.getSignatory()).isEmpty() ? brandName : content.getSignatory().trim();
            write(s, a.title, PURPLE, signatory.toUpperCase(Locale.ENGLISH), fit(a.title, signatory.toUpperCase(Locale.ENGLISH), 26, 16, 520), LEFT, top + 180);

            float stampLeft = RIGHT - 560;
            if (!code.isEmpty()) {
                write(s, a.bodyBold, INK, "Stamp code", 25, stampLeft, top + 30);
                barcode(s, code, stampLeft, top + 50, 560, 80);
                write(s, a.body, INK, spaced(code), 22, stampLeft, top + 162);
            } else {
                write(s, a.body, INK, "No stamp code is available for this certificate.", 20, stampLeft, top + 30);
            }
            float line = top + 200;
            for (String part : urlLines) {
                write(s, a.body, GREY, part, 20, stampLeft, line);
                line += 28;
            }
            y = Math.max(top + 200, line);
        }
    }

    // ------------------------------------------------------------------ drawing primitives

    private void drawFrame(PDPageContentStream s, Assets a) throws IOException {
        float x = px(37);
        float top = py(48);
        float bottom = py(1950);
        // Tiled watermark first, faint and clipped to the frame, then the frame over it, as in the design.
        s.saveGraphicsState();
        s.addRect(x, bottom, px(1427) - x, top - bottom);
        s.clip();
        PDExtendedGraphicsState faint = new PDExtendedGraphicsState();
        faint.setNonStrokingAlphaConstant(WATERMARK_ALPHA);
        s.setGraphicsStateParameters(faint);
        for (int row = 0; row < 11; row++) {
            for (int column = 0; column < 10; column++) {
                image(s, a.watermark, 72 + column * 139.5f, 86 + row * 180, 74, 101);
            }
        }
        s.restoreGraphicsState();
        s.setStrokingColor(PURPLE);
        s.setLineWidth(3 * SCALE);
        s.addRect(x, bottom, px(1427) - x, top - bottom);
        s.stroke();
    }

    /** A Code 39 barcode of {@code value}, the same symbology the web certificate used. */
    void barcode(PDPageContentStream s, String value, float left, float top, float width, float height) throws IOException {
        List<float[]> bars = Code39.bars(value);
        if (bars.isEmpty()) {
            return;
        }
        float total = Code39.width(value);
        float unit = width / total;
        // Quiet white background so the bars scan over the watermark.
        s.setNonStrokingColor(Color.WHITE);
        s.addRect(px(left - 6), py(top + height + 4), (width + 12) * SCALE, (height + 8) * SCALE);
        s.fill();
        s.setNonStrokingColor(INK);
        for (float[] bar : bars) {
            s.addRect(px(left + bar[0] * unit), py(top + height), bar[1] * unit * SCALE, height * SCALE);
        }
        s.fill();
    }

    private void image(PDPageContentStream s, PDImageXObject image, float left, float top, float width, float height)
            throws IOException {
        s.drawImage(image, px(left), py(top + height), width * SCALE, height * SCALE);
    }

    private void write(PDPageContentStream s, PDFont font, Color colour, String value, float size, float left, float baseline)
            throws IOException {
        String safe = drawable(font, value);
        if (safe.isEmpty()) {
            return;
        }
        s.beginText();
        s.setNonStrokingColor(colour);
        s.setFont(font, size * SCALE);
        s.newLineAtOffset(px(left), py(baseline));
        s.showText(safe);
        s.endText();
    }

    private void centred(PDPageContentStream s, PDFont font, Color colour, String value, float size, float baseline)
            throws IOException {
        write(s, font, colour, value, size, DESIGN_WIDTH / 2f - width(font, value, size) / 2f, baseline);
    }

    private void centredFitted(PDPageContentStream s, PDFont font, Color colour, String value, float size, float maxWidth,
                               float baseline) throws IOException {
        centred(s, font, colour, value, fit(font, value, size, size * 0.5f, maxWidth), baseline);
    }

    // ------------------------------------------------------------------ text measurement

    /** The largest size between {@code min} and {@code max} at which {@code value} fits. */
    private float fit(PDFont font, String value, float max, float min, float maxWidth) {
        float size = max;
        while (size > min && width(font, value, size) > maxWidth) {
            size -= 1;
        }
        return size;
    }

    /** The largest size whose wrap fits in {@code maxLines}; the last resort is the minimum size. */
    private float sizeToFit(PDFont font, String value, float max, float min, float maxWidth, int maxLines) {
        float size = max;
        while (size > min && wrap(font, value, size, maxWidth).size() > maxLines) {
            size -= 1;
        }
        return size;
    }

    List<String> wrap(PDFont font, String value, float size, float maxWidth) {
        List<String> lines = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String word : text(value).split("\\s+")) {
            if (word.isEmpty()) {
                continue;
            }
            // A token wider than the line (a URL) is broken across lines rather than overflowing.
            while (width(font, word, size) > maxWidth && word.length() > 1) {
                int cut = word.length() - 1;
                while (cut > 1 && width(font, word.substring(0, cut), size) > maxWidth) {
                    cut--;
                }
                if (current.length() > 0) {
                    lines.add(current.toString());
                    current.setLength(0);
                }
                lines.add(word.substring(0, cut));
                word = word.substring(cut);
            }
            String candidate = current.length() == 0 ? word : current + " " + word;
            if (width(font, candidate, size) <= maxWidth || current.length() == 0) {
                current.setLength(0);
                current.append(candidate);
            } else {
                lines.add(current.toString());
                current.setLength(0);
                current.append(word);
            }
        }
        if (current.length() > 0) {
            lines.add(current.toString());
        }
        return lines;
    }

    private float width(PDFont font, String value, float size) {
        try {
            return font.getStringWidth(drawable(font, value)) / 1000f * size;
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }

    /**
     * {@code value} reduced to what {@code font} can draw: control characters become spaces, a
     * character the font lacks is replaced by its unaccented form when that exists, else by "?".
     * A name in a script the certificate fonts do not cover must not make the download fail.
     */
    static String drawable(PDFont font, String value) {
        StringBuilder out = new StringBuilder();
        text(value).codePoints().forEach(codePoint -> {
            if (Character.isISOControl(codePoint) || Character.isWhitespace(codePoint)) {
                out.append(' ');
                return;
            }
            String character = new String(Character.toChars(codePoint));
            if (encodable(font, character)) {
                out.append(character);
                return;
            }
            String plain = Normalizer.normalize(character, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
            out.append(!plain.isEmpty() && encodable(font, plain) ? plain : "?");
        });
        return out.toString();
    }

    private static boolean encodable(PDFont font, String character) {
        try {
            font.encode(character);
            return true;
        } catch (IllegalArgumentException | IOException unsupported) {
            return false;
        }
    }

    private String statementTail(CertificateContentResponse content) {
        String statement = text(content.getStatement());
        // The design prints "This Certificate of Submission" as its own script heading and the
        // rest of the statement under it.
        if (statement.startsWith(STATEMENT_LEAD)) {
            statement = statement.substring(STATEMENT_LEAD.length()).trim();
        }
        return statement;
    }

    private static String spaced(String code) {
        return code.replaceAll("(.{4})(?!$)", "$1 ");
    }

    private static float px(float designX) {
        return designX * SCALE;
    }

    private static float py(float designY) {
        return PAGE.getHeight() - OFFSET_Y - designY * SCALE;
    }

    private static String text(String value) {
        return value == null ? "" : value.trim();
    }

    // ------------------------------------------------------------------ resources

    /** Fonts and images bound to one document, as PDFBox requires. */
    private static final class Assets {
        final PDFont title;
        final PDFont script;
        final PDFont body;
        final PDFont bodyBold;
        final PDImageXObject logo;
        final PDImageXObject watermark;
        final PDImageXObject seal;
        final PDImageXObject banner;
        final PDImageXObject signature;

        Assets(PDDocument document) throws IOException {
            title = font(document, "fonts/OldStandard-Bold.ttf");
            script = font(document, "fonts/LobsterTwo-BoldItalic.ttf");
            body = font(document, "fonts/Lato-Regular.ttf");
            bodyBold = font(document, "fonts/Lato-Bold.ttf");
            logo = picture(document, "images/logo.png");
            watermark = picture(document, "images/certificate-bg.png");
            seal = picture(document, "images/seal.png");
            banner = picture(document, "images/banner.png");
            signature = picture(document, "images/signature.png");
        }

        /**
         * Glyph substitution is switched off: PDFBox would otherwise draw ligatures ("ti", "tt",
         * "Th") whose text mapping comes out wrong, so the certificate could not be searched,
         * copied or read aloud correctly.
         */
        private static PDFont font(PDDocument document, String path) throws IOException {
            TrueTypeFont font = new TTFParser().parse(new RandomAccessReadBuffer(resource(path)));
            font.setEnableGsub(false);
            document.registerTrueTypeFontForClosing(font);
            return PDType0Font.load(document, font, true);
        }

        private static PDImageXObject picture(PDDocument document, String path) throws IOException {
            return PDImageXObject.createFromByteArray(document, resource(path), path);
        }

        private static byte[] resource(String path) {
            return RESOURCES.computeIfAbsent(path, key -> {
                try (InputStream in = CertificatePdfRenderer.class.getResourceAsStream("/certificate/" + key)) {
                    if (in == null) {
                        throw new IllegalStateException("Certificate resource missing: " + key);
                    }
                    return in.readAllBytes();
                } catch (IOException failure) {
                    throw new UncheckedIOException(failure);
                }
            });
        }
    }

    /** Code 39: n = narrow, w = wide, alternating bar and space, starting with a bar. */
    static final class Code39 {
        private static final Map<Character, String> PATTERNS = Map.ofEntries(
                Map.entry('0', "nnnwwnwnn"), Map.entry('1', "wnnwnnnnw"), Map.entry('2', "nnwwnnnnw"),
                Map.entry('3', "wnwwnnnnn"), Map.entry('4', "nnnwwnnnw"), Map.entry('5', "wnnwwnnnn"),
                Map.entry('6', "nnwwwnnnn"), Map.entry('7', "nnnwnnwnw"), Map.entry('8', "wnnwnnwnn"),
                Map.entry('9', "nnwwnnwnn"), Map.entry('A', "wnnnnwnnw"), Map.entry('B', "nnwnnwnnw"),
                Map.entry('C', "wnwnnwnnn"), Map.entry('D', "nnnnwwnnw"), Map.entry('E', "wnnnwwnnn"),
                Map.entry('F', "nnwnwwnnn"), Map.entry('G', "nnnnnwwnw"), Map.entry('H', "wnnnnwwnn"),
                Map.entry('I', "nnwnnwwnn"), Map.entry('J', "nnnnwwwnn"), Map.entry('K', "wnnnnnnww"),
                Map.entry('L', "nnwnnnnww"), Map.entry('M', "wnwnnnnwn"), Map.entry('N', "nnnnwnnww"),
                Map.entry('O', "wnnnwnnwn"), Map.entry('P', "nnwnwnnwn"), Map.entry('Q', "nnnnnnwww"),
                Map.entry('R', "wnnnnnwwn"), Map.entry('S', "nnwnnnwwn"), Map.entry('T', "nnnnwnwwn"),
                Map.entry('U', "wwnnnnnnw"), Map.entry('V', "nwwnnnnnw"), Map.entry('W', "wwwnnnnnn"),
                Map.entry('X', "nwnnwnnnw"), Map.entry('Y', "wwnnwnnnn"), Map.entry('Z', "nwwnwnnnn"),
                Map.entry('-', "nwnnnnwnw"), Map.entry('.', "wwnnnnwnn"), Map.entry(' ', "nwwnnnwnn"),
                Map.entry('*', "nwnnwnwnn"));
        private static final float NARROW = 2;
        private static final float WIDE = 5;

        private Code39() {
        }

        /** Characters to encode, framed by the start/stop character; unencodable ones dropped. */
        static String symbols(String value) {
            StringBuilder symbols = new StringBuilder("*");
            for (char character : text(value).toUpperCase(Locale.ENGLISH).toCharArray()) {
                if (character != '*' && PATTERNS.containsKey(character)) {
                    symbols.append(character);
                }
            }
            return symbols.length() == 1 ? "" : symbols.append('*').toString();
        }

        /** Each bar as {x, width} in module units. */
        static List<float[]> bars(String value) {
            List<float[]> bars = new ArrayList<>();
            String symbols = symbols(value);
            float x = 0;
            for (int index = 0; index < symbols.length(); index++) {
                if (index > 0) {
                    x += NARROW;
                }
                String pattern = PATTERNS.get(symbols.charAt(index));
                for (int position = 0; position < pattern.length(); position++) {
                    float size = pattern.charAt(position) == 'w' ? WIDE : NARROW;
                    if (position % 2 == 0) {
                        bars.add(new float[]{x, size});
                    }
                    x += size;
                }
            }
            return bars;
        }

        static float width(String value) {
            String symbols = symbols(value);
            if (symbols.isEmpty()) {
                return 0;
            }
            float character = 3 * WIDE + 6 * NARROW;
            return symbols.length() * character + (symbols.length() - 1) * NARROW;
        }
    }
}
