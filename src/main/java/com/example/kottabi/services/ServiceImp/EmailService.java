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

/** Password and reset-code emails, in Arabic and French. The page is src/main/resources/email/password.html. */
@Slf4j
@Service
public class EmailService {

    private static final String BUTTON = """
            <tr><td align="center" style="padding-top:24px;"><a href="{{url}}" style="display:inline-block;background-color:#0f3d2e;color:#ffffff;font-size:15px;line-height:20px;text-decoration:none;padding:12px 28px;border-radius:6px;">تسجيل الدخول &nbsp;|&nbsp; Se connecter</a></td></tr>""";

    private record Texts(String titleAr, String titleFr, String introAr, String introFr,
                         String labelAr, String labelFr, String noteAr, String noteFr, boolean button) {}

    private static final Texts NEW_ACCOUNT = new Texts(
            "مرحبًا بك في كتّابي", "Bienvenue sur Kottabi",
            "أُنشئ حسابك في كتّابي. ادخل بهذه المعلومات:",
            "Votre compte Kottabi est créé. Connectez-vous avec ces informations :",
            "كلمة المرور المؤقتة", "Mot de passe temporaire",
            "عند أول دخول سيُطلب منك اختيار كلمة مرور جديدة. لا تُعطِ كلمة مرورك لأحد.",
            "À la première connexion, vous devrez choisir un nouveau mot de passe. Ne le communiquez à personne.",
            true);

    private static final Texts RESET_BY_ADMIN = new Texts(
            "كلمة مرور جديدة", "Nouveau mot de passe",
            "أعادت إدارة الكتّاب تعيين كلمة مرورك. كلمة المرور القديمة لم تعد صالحة.",
            "L'administration du kottab a réinitialisé votre mot de passe. L'ancien ne fonctionne plus.",
            NEW_ACCOUNT.labelAr(), NEW_ACCOUNT.labelFr(), NEW_ACCOUNT.noteAr(), NEW_ACCOUNT.noteFr(), true);

    private static final Texts RESET_CODE = new Texts(
            "رمز استعادة كلمة المرور", "Code de réinitialisation",
            "وصلنا طلب لاستعادة كلمة مرور هذا الحساب. أدخل هذا الرمز في صفحة الدخول:",
            "Une réinitialisation du mot de passe de ce compte a été demandée. Saisissez ce code sur la page de connexion :",
            "الرمز", "Code",
            "الرمز صالح لمدة 15 دقيقة. إن لم تطلبه فتجاهل هذه الرسالة، ولن تتغير كلمة مرورك.",
            "Le code est valable 15 minutes. Si vous n'avez rien demandé, ignorez cet email : votre mot de passe ne change pas.",
            false);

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
            send(email, username, password, NEW_ACCOUNT);
        } catch (MailException e) {
            log.error("Could not send the password email to {}", email, e);
        }
    }

    /** Password reset. Waits for the mail server and throws MailException when it refuses the message. */
    public void sendPasswordNow(String email, String username, String password) {
        send(email, username, password, RESET_BY_ADMIN);
    }

    /** "Forgot password" code. Async and silent on failure: the answer must not reveal whether the account exists. */
    @Async
    public void sendResetCode(String email, String username, String code) {
        try {
            send(email, username, code, RESET_CODE);
        } catch (MailException e) {
            log.error("Could not send the reset code email to {}", email, e);
        }
    }

    private void send(String email, String username, String secret, Texts t) {
        String button = !t.button() || frontendUrl.isBlank() ? "" : BUTTON.replace("{{url}}", HtmlUtils.htmlEscape(frontendUrl + "/login"));
        // Plain text for mail apps that don't show HTML.
        String text = t.introAr() + "\n" + t.introFr() + "\n\n"
                + "اسم المستخدم | Nom d'utilisateur : " + username + "\n"
                + t.labelAr() + " | " + t.labelFr() + " : " + secret + "\n\n"
                + (button.isEmpty() ? "" : frontendUrl + "/login\n\n")
                + t.noteAr() + "\n" + t.noteFr() + "\n";
        try {
            String html = new ClassPathResource("email/password.html").getContentAsString(StandardCharsets.UTF_8)
                    .replace("{{titleAr}}", t.titleAr())
                    .replace("{{titleFr}}", t.titleFr())
                    .replace("{{introAr}}", t.introAr())
                    .replace("{{introFr}}", t.introFr())
                    .replace("{{labelAr}}", t.labelAr())
                    .replace("{{labelFr}}", t.labelFr())
                    .replace("{{noteAr}}", t.noteAr())
                    .replace("{{noteFr}}", t.noteFr())
                    .replace("{{button}}", button)
                    .replace("{{secret}}", HtmlUtils.htmlEscape(secret))
                    .replace("{{username}}", HtmlUtils.htmlEscape(username));

            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from, "Kottabi");
            helper.setTo(email);
            helper.setSubject(t.titleAr() + " | " + t.titleFr());
            helper.setText(text, html);
            helper.addInline("logo", new ClassPathResource("email/logo.png"));
            mailSender.send(message);
        } catch (MessagingException | IOException e) {
            throw new MailPreparationException("Could not build the password email", e);
        }
    }
}
