package com.clientsphere.backend.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String senderEmail;

    public EmailService(JavaMailSender mailSender) {

        this.mailSender = mailSender;
    }

    public void sendVerificationOtp(
            String recipientEmail,
            String otp) {

        if (otp == null || !otp.matches("[0-9]{6}")) {

            throw new IllegalArgumentException(
                "Invalid OTP format"
            );
        }

        try {

            MimeMessage message =
                    mailSender.createMimeMessage();

            MimeMessageHelper helper =
                    new MimeMessageHelper(
                        message,
                        true,
                        "UTF-8"
                    );

            helper.setFrom(senderEmail);

            helper.setTo(recipientEmail);

            helper.setSubject(
                "Client Sphere - Verify Your Email"
            );

            helper.setText(
                buildOtpTemplate(otp),
                true
            );

            mailSender.send(message);

        } catch (MessagingException | MailException e) {

            System.err.println("========== EMAIL ERROR ==========");

            Throwable cause = e;

            while (cause != null) {
                System.err.println(cause.getClass().getName());
                cause = cause.getCause();
            }

            System.err.println("=================================");

            throw new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Unable to send verification email. "
                + "Please try again later."
             );
        }
            
        }

    private String buildOtpTemplate(String otp) {

        return """
            <!DOCTYPE html>
            <html>
            <body style="
                margin:0;
                padding:24px;
                background:#f1f5f9;
                font-family:Arial,sans-serif;
                color:#334155;
            ">

            <div style="
                max-width:600px;
                margin:auto;
                background:#ffffff;
                border-radius:16px;
                overflow:hidden;
            ">

                <div style="
                    background:#21164f;
                    color:white;
                    padding:35px;
                    text-align:center;
                ">

                    <h1 style="margin:0;">
                        CLIENT SPHERE
                    </h1>

                    <p>
                        Customer Relationship Management
                    </p>

                </div>

                <div style="padding:35px;">

                    <h2 style="
                        color:#21164f;
                        text-align:center;
                    ">
                        Verify Your Email Address
                    </h2>

                    <p>Hello,</p>

                    <p>
                        Thank you for joining Client Sphere.
                        Use the verification code below
                        to verify your email address.
                    </p>

                    <div style="
                        background:#f5f3ff;
                        padding:25px;
                        border-radius:12px;
                        text-align:center;
                        margin:25px 0;
                    ">

                        <p>Your verification code</p>

                        <h1 style="
                            color:#7c3aed;
                            font-size:38px;
                            letter-spacing:8px;
                            margin:15px 0;
                        ">
                            %s
                        </h1>

                    </div>

                    <p style="color:#92400e;">
                        This code expires in 5 minutes.
                    </p>

                    <p>
                        For your security, do not share
                        this code with anyone.
                    </p>

                    <p>
                        If you did not request verification,
                        you can ignore this email.
                    </p>

                    <p>
                        Best regards,<br>
                        <strong>Client Sphere Team</strong>
                    </p>

                </div>

                <div style="
                    background:#f8fafc;
                    padding:20px;
                    text-align:center;
                    color:#64748b;
                    font-size:12px;
                ">

                    <p>Client Sphere CRM</p>

                    <p>
                        Automated email.
                        Please do not reply.
                    </p>

                </div>

            </div>

            </body>
            </html>
            """.formatted(otp);
    }
}