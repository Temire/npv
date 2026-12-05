package org.pario.npv.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Every platform template is HTML, so delivery must not fall back to plain text
 * and show recipients raw markup.
 */
class EmailBodyFormatTest {

    @Test
    void detectsPlatformTemplatesAsHtml() {
        assertThat(EmailNotificationService.isHtml("""
                <html>
                  <body>
                    <p>Congratulations, your document upload for the property: Plot 4 has been approved</p>
                  </body>
                </html>
                """)).isTrue();
        assertThat(EmailNotificationService.isHtml("<p>Your code is <strong>123456</strong></p>")).isTrue();
    }

    @Test
    void treatsPlainBodiesAsPlainText() {
        assertThat(EmailNotificationService.isHtml(
                "Account: a@b.com\nName: Ada\nReply to: a@b.com\n\nPlease help.")).isFalse();
        assertThat(EmailNotificationService.isHtml("")).isFalse();
        assertThat(EmailNotificationService.isHtml(null)).isFalse();
    }

    @Test
    void buildsReadablePlainTextAlternative() {
        var plain = EmailNotificationService.toPlainText("""
                <html>
                  <body>
                    <p>Your code is <strong>123456</strong></p>
                    <p>It expires in 10 minutes.<br>Do not share it.</p>
                  </body>
                </html>
                """);

        assertThat(plain).contains("Your code is 123456")
                .contains("It expires in 10 minutes.")
                .contains("Do not share it.")
                .doesNotContain("<")
                .doesNotContain(">");
    }

    @Test
    void stripsScriptAndDecodesEntities() {
        var plain = EmailNotificationService.toPlainText(
                "<body><script>alert('x')</script><p>Tom &amp; Ada &lt;tom@example.com&gt;</p></body>");

        assertThat(plain).isEqualTo("Tom & Ada <tom@example.com>");
    }
}
