package com.finpilot.auth.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class AccountMailService {

    private final JavaMailSender mailSender;
    private final String sender;
    private final String frontendOrigin;

    public AccountMailService(
            JavaMailSender mailSender,
            @Value("${finpilot.mail.from}") String sender,
            @Value("${finpilot.auth.frontend-origin}") String frontendOrigin
    ) {
        this.mailSender = mailSender;
        this.sender = sender;
        this.frontendOrigin = frontendOrigin.replaceAll("/+$", "");
    }

    public void sendVerification(String email, String token) {
        send(
                email,
                "Verify your FinPilot AI email",
                "Verify your email within 24 hours using this link:\n\n"
                        + frontendOrigin + "/verify-email?token=" + token
        );
    }

    public void sendPasswordReset(String email, String token) {
        send(
                email,
                "Reset your FinPilot AI password",
                "Reset your password within 1 hour using this link:\n\n"
                        + frontendOrigin + "/reset-password?token=" + token
        );
    }

    private void send(String email, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(sender);
        message.setTo(email);
        message.setSubject(subject);
        message.setText(body);
        mailSender.send(message);
    }
}
