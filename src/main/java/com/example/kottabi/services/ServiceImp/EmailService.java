package com.example.kottabi.services.ServiceImp;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.MailException;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

/** Password emails, in Arabic and French. The page is src/main/resources/email/password.html. */
@Slf4j
@Service
public class EmailService {

    private static final String BUTTON = """
            <tr><td align="center" style="padding-top:24px;"><a href="{{url}}" style="display:inline-block;background-color:#0f3d2e;color:#ffffff;font-size:15px;line-height:20px;text-decoration:none;padding:12px 28px;border-radius:6px;">تسجيل الدخول &nbsp;|&nbsp; Se connecter</a></td></tr>""";

    private final JavaMailSender mailSender;
    private final String from;
    private final String frontendUrl;

    public EmailService(
            JavaMailSender mailSender,
            @Value("${spring.mail.username}") String from,
            @Value("${kottabi.frontend-url:}") String frontendUrl
    ) {
        this.mailSender = mailSender;
        this.from = from;
        this.frontendUrl = frontendUrl;
    }

    /**
     * Welcome email of a new account. Runs on a background thread so SMTP latency doesn't block the request.
     * Call it only after the account is saved. A failure is logged, not thrown.
     */
    @Async
    public void sendPassword(String email, String username, String password) {
        try {
            send(email, username, password,
                    "مرحبًا بك في كتّابي", "Bienvenue sur Kottabi",
                    "أُنشئ حسابك في كتّابي. ادخل بهذه المعلومات:",
                    "Votre compte Kottabi est créé. Connectez-vous avec ces informations :");
        } catch (MailException e) {
            log.error("Could not send the password email to {}", email, e);
        }
    }

    /** Password reset. Waits for the mail server and throws MailException when it refuses the message. */
    public void sendPasswordNow(String email, String username, String password) {
        send(email, username, password,
                "كلمة مرور جديدة", "Nouveau mot de passe",
                "أعادت إدارة الكتّاب تعيين كلمة مرورك. كلمة المرور القديمة لم تعد صالحة.",
                "L'administration du kottab a réinitialisé votre mot de passe. L'ancien ne fonctionne plus.");
    }

    private void send(String email, String username, String password,
                      String titleAr, String titleFr, String introAr, String introFr) {
        String button = frontendUrl.isBlank() ? "" : BUTTON.replace("{{url}}", HtmlUtils.htmlEscape(frontendUrl + "/login"));
        // Plain text for mail apps that don't show HTML.
        String text = introAr + "\n" + introFr + "\n\n"
                + "اسم المستخدم | Nom d'utilisateur : " + username + "\n"
                + "كلمة المرور المؤقتة | Mot de passe temporaire : " + password + "\n\n"
                + (frontendUrl.isBlank() ? "" : frontendUrl + "/login\n\n")
                + "عند أول دخول سيُطلب منك اختيار كلمة مرور جديدة.\n"
                + "À la première connexion, vous devrez choisir un nouveau mot de passe.\n";
        try {
            String html = new ClassPathResource("email/password.html").getContentAsString(StandardCharsets.UTF_8)
                    .replace("{{titleAr}}", titleAr)
                    .replace("{{titleFr}}", titleFr)
                    .replace("{{introAr}}", introAr)
                    .replace("{{introFr}}", introFr)
                    .replace("{{button}}", button)
                    .replace("{{password}}", HtmlUtils.htmlEscape(password))
                    .replace("{{username}}", HtmlUtils.htmlEscape(username));

            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from, "Kottabi");
            helper.setTo(email);
            helper.setSubject(titleAr + " | " + titleFr);
            helper.setText(text, html);
            helper.addInline("logo", new ClassPathResource("email/logo.png"));
            mailSender.send(message);
        } catch (MessagingException | IOException e) {
            throw new MailPreparationException("Could not build the password email", e);
        }
    }
}
