package com.example.kottabi.services.ServiceImp;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    /**
     * Runs on a background thread so SMTP latency doesn't block the request.
     * Call it only after the account is saved. A failure is logged, not thrown.
     */
    @Async
    public void sendPassword(String email, String password) {
        try {
            sendPasswordNow(email, password);
        } catch (MailException e) {
            log.error("Could not send the password email to {}", email, e);
        }
    }

    /** Waits for the mail server and throws MailException when it refuses the message. */
    public void sendPasswordNow(String email, String password) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(email);
        message.setSubject("Your Kottabi password");
        message.setText(
                "Welcome to Kottabi!\n\n" +
                        "Your generated password is: " + password
        );
        mailSender.send(message);
    }
}
