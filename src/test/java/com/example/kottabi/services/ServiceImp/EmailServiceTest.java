package com.example.kottabi.services.ServiceImp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSender;

class EmailServiceTest {

	private final JavaMailSender sender = mock(JavaMailSender.class);
	private final MimeMessage message = new MimeMessage((Session) null);

	private String[] textAndHtml(String frontendUrl, String username) throws Exception {
		when(sender.createMimeMessage()).thenReturn(message);
		new EmailService(sender, "kottab@x.ma", frontendUrl).sendPasswordNow("eleve@x.ma", username, "aB3dE6gH9k");
		verify(sender).send(message);
		message.saveChanges();
		var related = (jakarta.mail.Multipart) ((jakarta.mail.Multipart) message.getContent()).getBodyPart(0).getContent();
		var alternative = (jakarta.mail.Multipart) related.getBodyPart(0).getContent();
		assertEquals("<logo>", related.getBodyPart(1).getHeader("Content-ID")[0]);
		return new String[] { (String) alternative.getBodyPart(0).getContent(), (String) alternative.getBodyPart(1).getContent() };
	}

	@Test
	void carriesUsernamePasswordAndLoginButton() throws Exception {
		String[] parts = textAndHtml("https://kottabi.example.com", "eleve.test");

		for (String part : parts) {
			assertTrue(part.contains("eleve.test"));
			assertTrue(part.contains("aB3dE6gH9k"));
			assertTrue(part.contains("https://kottabi.example.com/login"));
		}
		assertFalse(parts[1].contains("{{"), "a placeholder was not filled");
		assertEquals("Kottabi", ((InternetAddress) message.getFrom()[0]).getPersonal());
		assertFalse(message.getSubject().contains("aB3dE6gH9k"));
		Files.writeString(Path.of("target/password-email.html"), parts[1]); // open it in a browser to see the design
	}

	@Test
	void resetCodeEmailCarriesTheCodeAndNoButton() throws Exception {
		when(sender.createMimeMessage()).thenReturn(message);
		new EmailService(sender, "kottab@x.ma", "https://kottabi.example.com").sendResetCode("eleve@x.ma", "eleve.test", "042917");
		message.saveChanges();
		var related = (jakarta.mail.Multipart) ((jakarta.mail.Multipart) message.getContent()).getBodyPart(0).getContent();
		String html = (String) ((jakarta.mail.Multipart) related.getBodyPart(0).getContent()).getBodyPart(1).getContent();

		assertTrue(html.contains("042917"));
		assertFalse(html.contains("{{"), "a placeholder was not filled");
		assertFalse(html.contains("/login"));
		assertFalse(message.getSubject().contains("042917"));
		Files.writeString(Path.of("target/reset-code-email.html"), html);
	}

	@Test
	void escapesTheUsernameAndHasNoButtonWithoutAnAddress() throws Exception {
		String html = textAndHtml("", "<b>x</b>")[1];

		assertTrue(html.contains("&lt;b&gt;x&lt;/b&gt;"));
		assertFalse(html.contains("<b>x</b>"));
		assertFalse(html.contains("/login"));
	}
}
