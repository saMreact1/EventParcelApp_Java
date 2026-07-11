package com.samreact.eventparcel.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.frontend-url:http://localhost:4200}")
    private String frontendUrl;

    @Async
    public void sendInvitationEmail(String to, String guestName, String eventTitle, String invitationToken) {
        String subject = "You're invited to " + eventTitle;
        String rsvpUrl = frontendUrl + "/rsvp/" + invitationToken;
        String htmlBody = buildInvitationHtml(guestName, eventTitle, rsvpUrl);

        sendHtmlEmail(to, subject, htmlBody);
    }

    @Async
    public void sendOrderConfirmation(String to, String guestName, String eventTitle, String orderCode, String totalAmount) {
        String subject = "Order Confirmed — " + eventTitle;
        String htmlBody = buildOrderConfirmationHtml(guestName, eventTitle, orderCode, totalAmount);

        sendHtmlEmail(to, subject, htmlBody);
    }

    @Async
    public void sendPaymentReceipt(String to, String guestName, String eventTitle, String orderCode, String amount) {
        String subject = "Payment Receipt — " + eventTitle;
        String htmlBody = buildPaymentReceiptHtml(guestName, eventTitle, orderCode, amount);

        sendHtmlEmail(to, subject, htmlBody);
    }

    @Async
    public void sendDeliveryNotification(String to, String guestName, String eventTitle, String orderCode, String trackingCode, String trackingUrl) {
        String subject = "Your Order Has Been Shipped — " + eventTitle;
        String htmlBody = buildDeliveryNotificationHtml(guestName, eventTitle, orderCode, trackingCode, trackingUrl);

        sendHtmlEmail(to, subject, htmlBody);
    }

    private void sendHtmlEmail(String to, String subject, String htmlBody) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom("Event Parcel <noreply@eventparcel.com>");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            mailSender.send(message);
            log.info("Email sent to {} — {}", to, subject);
        } catch (MessagingException e) {
            log.error("Failed to send email to {}: {}", to, e.getMessage());
        }
    }

    private String buildInvitationHtml(String guestName, String eventTitle, String rsvpUrl) {
        return """
            <!DOCTYPE html>
            <html>
            <head><meta charset="UTF-8"></head>
            <body style="margin:0;padding:0;background:#f4f4f5;font-family:'Helvetica Neue',Arial,sans-serif;">
              <div style="max-width:520px;margin:40px auto;background:#ffffff;border-radius:12px;overflow:hidden;box-shadow:0 1px 3px rgba(0,0,0,0.1);">
                <div style="background:#8B1A1A;padding:32px 40px;">
                  <h1 style="color:#ffffff;font-size:22px;margin:0;">Event Parcel</h1>
                </div>
                <div style="padding:40px;">
                  <h2 style="color:#111827;font-size:20px;margin:0 0 8px;">You're Invited!</h2>
                  <p style="color:#6b7280;font-size:15px;margin:0 0 24px;">Hi <strong>%s</strong>,</p>
                  <p style="color:#6b7280;font-size:15px;margin:0 0 24px;">You've been invited to <strong>%s</strong>. Please let us know if you can make it!</p>
                  <a href="%s" style="display:inline-block;background:#8B1A1A;color:#ffffff;font-size:15px;font-weight:600;text-decoration:none;padding:14px 32px;border-radius:8px;">RSVP Now</a>
                  <p style="color:#9ca3af;font-size:13px;margin:32px 0 0;">If the button doesn't work, copy and paste this link:<br><a href="%s" style="color:#8B1A1A;">%s</a></p>
                </div>
                <div style="padding:16px 40px;background:#f9fafb;border-top:1px solid #e5e7eb;">
                  <p style="color:#9ca3af;font-size:12px;margin:0;">Event Parcel — Aso-Ebi Management Platform</p>
                </div>
              </div>
            </body>
            </html>
            """.formatted(guestName, eventTitle, rsvpUrl, rsvpUrl, rsvpUrl);
    }

    private String buildOrderConfirmationHtml(String guestName, String eventTitle, String orderCode, String totalAmount) {
        return """
            <!DOCTYPE html>
            <html>
            <head><meta charset="UTF-8"></head>
            <body style="margin:0;padding:0;background:#f4f4f5;font-family:'Helvetica Neue',Arial,sans-serif;">
              <div style="max-width:520px;margin:40px auto;background:#ffffff;border-radius:12px;overflow:hidden;box-shadow:0 1px 3px rgba(0,0,0,0.1);">
                <div style="background:#8B1A1A;padding:32px 40px;">
                  <h1 style="color:#ffffff;font-size:22px;margin:0;">Event Parcel</h1>
                </div>
                <div style="padding:40px;">
                  <h2 style="color:#111827;font-size:20px;margin:0 0 8px;">Order Confirmed</h2>
                  <p style="color:#6b7280;font-size:15px;margin:0 0 24px;">Hi <strong>%s</strong>,</p>
                  <p style="color:#6b7280;font-size:15px;margin:0 0 24px;">Your order for <strong>%s</strong> has been confirmed.</p>
                  <div style="background:#f9fafb;border:1px solid #e5e7eb;border-radius:8px;padding:16px;margin:0 0 24px;">
                    <p style="margin:0 0 8px;color:#6b7280;font-size:14px;">Order Code</p>
                    <p style="margin:0;font-size:18px;font-weight:700;color:#111827;">%s</p>
                    <p style="margin:12px 0 0;color:#6b7280;font-size:14px;">Total: <strong style="color:#111827;">%s</strong></p>
                  </div>
                </div>
                <div style="padding:16px 40px;background:#f9fafb;border-top:1px solid #e5e7eb;">
                  <p style="color:#9ca3af;font-size:12px;margin:0;">Event Parcel — Aso-Ebi Management Platform</p>
                </div>
              </div>
            </body>
            </html>
            """.formatted(guestName, eventTitle, orderCode, totalAmount);
    }

    private String buildPaymentReceiptHtml(String guestName, String eventTitle, String orderCode, String amount) {
        return """
            <!DOCTYPE html>
            <html>
            <head><meta charset="UTF-8"></head>
            <body style="margin:0;padding:0;background:#f4f4f5;font-family:'Helvetica Neue',Arial,sans-serif;">
              <div style="max-width:520px;margin:40px auto;background:#ffffff;border-radius:12px;overflow:hidden;box-shadow:0 1px 3px rgba(0,0,0,0.1);">
                <div style="background:#8B1A1A;padding:32px 40px;">
                  <h1 style="color:#ffffff;font-size:22px;margin:0;">Event Parcel</h1>
                </div>
                <div style="padding:40px;">
                  <h2 style="color:#111827;font-size:20px;margin:0 0 8px;">Payment Received</h2>
                  <p style="color:#6b7280;font-size:15px;margin:0 0 24px;">Hi <strong>%s</strong>,</p>
                  <p style="color:#6b7280;font-size:15px;margin:0 0 24px;">We've received your payment for <strong>%s</strong>.</p>
                  <div style="background:#f0fdf4;border:1px solid #bbf7d0;border-radius:8px;padding:16px;margin:0 0 24px;">
                    <p style="margin:0;font-size:22px;font-weight:700;color:#166534;">%s</p>
                    <p style="margin:8px 0 0;color:#166534;font-size:14px;">Order: %s</p>
                  </div>
                </div>
                <div style="padding:16px 40px;background:#f9fafb;border-top:1px solid #e5e7eb;">
                  <p style="color:#9ca3af;font-size:12px;margin:0;">Event Parcel — Aso-Ebi Management Platform</p>
                </div>
              </div>
            </body>
            </html>
            """.formatted(guestName, eventTitle, amount, orderCode);
    }

    private String buildDeliveryNotificationHtml(String guestName, String eventTitle, String orderCode, String trackingCode, String trackingUrl) {
        return """
            <!DOCTYPE html>
            <html>
            <head><meta charset="UTF-8"></head>
            <body style="margin:0;padding:0;background:#f4f4f5;font-family:'Helvetica Neue',Arial,sans-serif;">
              <div style="max-width:520px;margin:40px auto;background:#ffffff;border-radius:12px;overflow:hidden;box-shadow:0 1px 3px rgba(0,0,0,0.1);">
                <div style="background:#8B1A1A;padding:32px 40px;">
                  <h1 style="color:#ffffff;font-size:22px;margin:0;">Event Parcel</h1>
                </div>
                <div style="padding:40px;">
                  <h2 style="color:#111827;font-size:20px;margin:0 0 8px;">Your Order Has Been Shipped!</h2>
                  <p style="color:#6b7280;font-size:15px;margin:0 0 24px;">Hi <strong>%s</strong>,</p>
                  <p style="color:#6b7280;font-size:15px;margin:0 0 24px;">Great news! Your order for <strong>%s</strong> has been shipped and is on its way to you.</p>
                  <div style="background:#f9fafb;border:1px solid #e5e7eb;border-radius:8px;padding:16px;margin:0 0 24px;">
                    <p style="margin:0 0 8px;color:#6b7280;font-size:14px;">Order Code</p>
                    <p style="margin:0;font-size:18px;font-weight:700;color:#111827;">%s</p>
                    <p style="margin:12px 0 0;color:#6b7280;font-size:14px;">Tracking Code: <strong style="color:#111827;font-family:monospace;">%s</strong></p>
                  </div>
                  <a href="%s" style="display:inline-block;background:#8B1A1A;color:#ffffff;font-size:15px;font-weight:600;text-decoration:none;padding:14px 32px;border-radius:8px;">Track Your Delivery</a>
                  <p style="color:#9ca3af;font-size:13px;margin:32px 0 0;">If the button doesn't work, copy and paste this link:<br><a href="%s" style="color:#8B1A1A;">%s</a></p>
                </div>
                <div style="padding:16px 40px;background:#f9fafb;border-top:1px solid #e5e7eb;">
                  <p style="color:#9ca3af;font-size:12px;margin:0;">Event Parcel — Aso-Ebi Management Platform</p>
                </div>
              </div>
            </body>
            </html>
            """.formatted(guestName, eventTitle, orderCode, trackingCode, trackingUrl, trackingUrl, trackingUrl);
    }
}
