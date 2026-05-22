package com.example.auctionmanagementsystem.service;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.util.Properties;
import java.util.Random;

/**
 * Sends transactional emails via Gmail SMTP.
 *
 * <p>Currently supports OTP delivery for the password-reset flow.
 * Replace {@code SENDER_EMAIL} and {@code SENDER_PASSWORD} with a valid Gmail
 * address and its corresponding App Password before deploying.
 */
public final class EmailService {

    // ---------------------------------------------------------------------------
    // Configuration
    // ---------------------------------------------------------------------------

    private static final String SMTP_HOST = "smtp.gmail.com";
    private static final int SMTP_PORT = 587;
    private static final String SENDER_EMAIL = "duc2112602003@gmail.com";
    private static final String SENDER_PASSWORD = "qyvj lmbd azul ssxg";

    /** OTP validity window in milliseconds (10 minutes). */
    public static final long OTP_EXPIRE_MS = 10 * 60 * 1000L;

    private EmailService() {}

    // ---------------------------------------------------------------------------
    // Public API
    // ---------------------------------------------------------------------------

    /**
     * Generates a zero-padded, six-digit OTP string.
     *
     * @return a six-character numeric string, e.g. {@code "042731"}
     */
    public static String generateCode() {
        return String.format("%06d", new Random().nextInt(1_000_000));
    }

    /**
     * Sends a password-reset OTP to the specified address.
     *
     * @param toEmail recipient email address
     * @param code    the six-digit OTP
     * @return {@code true} if the message was accepted by the SMTP server
     */
    public static boolean sendResetCode(String toEmail, String code) {
        try {
            Session session = buildSession();
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(SENDER_EMAIL, "Auction House"));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail));
            message.setSubject("🔑 Your Password Reset Code — Auction House");
            message.setContent(buildEmailBody(code), "text/html; charset=utf-8");
            Transport.send(message);
            System.out.println("[EmailService] OTP sent to: " + toEmail);
            return true;
        } catch (Exception e) {
            System.err.println("[EmailService] Failed to send email: " + e.getMessage());
            return false;
        }
    }

    // ---------------------------------------------------------------------------
    // Private helpers
    // ---------------------------------------------------------------------------

    private static Session buildSession() {
        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", SMTP_HOST);
        props.put("mail.smtp.port", String.valueOf(SMTP_PORT));
        props.put("mail.smtp.ssl.trust", SMTP_HOST);

        return Session.getInstance(
                props,
                new Authenticator() {
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(SENDER_EMAIL, SENDER_PASSWORD);
                    }
                });
    }

    private static String buildEmailBody(String code) {
        return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta charset="UTF-8">
          <meta name="viewport" content="width=device-width, initial-scale=1.0">
        </head>
        <body style="margin:0;padding:0;background:#0D1018;font-family:Georgia,serif;">
          <table width="100%%" cellpadding="0" cellspacing="0"
                 style="background:#0D1018;padding:40px 0;">
            <tr><td align="center">
              <table width="520" cellpadding="0" cellspacing="0"
                     style="background:#1A1F2E;border-radius:16px;
                            border:1px solid rgba(255,255,255,0.06);">
                <tr>
                  <td align="center"
                      style="background:linear-gradient(135deg,#D4A83A,#F0C060);
                             padding:32px 40px;">
                    <h1 style="margin:0;color:#0D1018;font-size:24px;">
                      🏛 Auction House
                    </h1>
                  </td>
                </tr>
                <tr>
                  <td style="padding:40px;">
                    <h2 style="margin:0 0 12px;color:#F2F0EC;font-size:20px;">
                      Password Reset Request
                    </h2>
                    <p style="color:rgba(168,164,156,0.80);font-size:14px;
                              line-height:1.6;margin:0 0 28px;">
                      Use the code below. It expires in
                      <strong style="color:#F0C060;">10 minutes</strong>.
                    </p>
                    <div style="background:#0D1018;border:2px solid #D4A83A;
                                border-radius:12px;padding:24px;text-align:center;
                                margin-bottom:28px;">
                      <p style="margin:0 0 8px;color:rgba(168,164,156,0.60);
                                font-size:12px;letter-spacing:2px;">
                        VERIFICATION CODE
                      </p>
                      <p style="margin:0;color:#F0C060;font-size:42px;
                                font-weight:bold;letter-spacing:12px;">
                        %s
                      </p>
                    </div>
                    <p style="color:rgba(168,164,156,0.55);font-size:13px;">
                      If you did not request this, please ignore this email.
                    </p>
                  </td>
                </tr>
                <tr>
                  <td style="background:rgba(0,0,0,0.20);padding:20px 40px;
                             border-top:1px solid rgba(255,255,255,0.05);">
                    <p style="margin:0;color:rgba(168,164,156,0.40);
                              font-size:12px;text-align:center;">
                      © 2024 Auction House. All rights reserved.
                    </p>
                  </td>
                </tr>
              </table>
            </td></tr>
          </table>
        </body>
        </html>
        """.formatted(code);
    }
}