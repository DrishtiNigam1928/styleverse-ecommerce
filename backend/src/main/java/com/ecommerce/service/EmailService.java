package com.ecommerce.service;

import com.ecommerce.entity.Address;
import com.ecommerce.entity.Order;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import jakarta.mail.internet.MimeMessage;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    @Async
    public void sendOrderConfirmation(Order order) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail);
            helper.setTo(order.getUser().getEmail());
            helper.setSubject("Order Confirmed - #" + order.getOrderNumber());
            helper.setText(buildOrderConfirmationHtml(order), true);
            mailSender.send(message);
        } catch (Exception e) {
            // Log error but don't fail the order
        }
    }

    @Async
    public void sendOrderStatusUpdate(Order order, String statusMessage) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail);
            helper.setTo(order.getUser().getEmail());
            helper.setSubject("Order Update - #" + order.getOrderNumber());
            helper.setText(buildStatusUpdateHtml(order, statusMessage), true);
            mailSender.send(message);
        } catch (Exception e) {
            // Log error
        }
    }

    @Async
    public void sendDeliveryAssignment(Order order) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail);
            helper.setTo(order.getDeliveryPerson().getEmail());
            helper.setSubject("New Delivery Assignment - Order #" + order.getOrderNumber());
            helper.setText(buildDeliveryAssignmentHtml(order), true);
            mailSender.send(message);
        } catch (Exception e) {
            // Log error
        }
    }

    private String buildOrderConfirmationHtml(Order order) {
        StringBuilder sb = new StringBuilder();
        sb.append("<div style='font-family:Arial,sans-serif;max-width:600px;margin:0 auto;'>");
        sb.append("<div style='background:#1a1a2e;padding:20px;text-align:center;'>");
        sb.append("<h1 style='color:#e94560;'>StyleVerse</h1>");
        sb.append("</div>");
        sb.append("<div style='padding:30px;background:#f9f9f9;'>");
        sb.append("<h2>Thank you for your order, ").append(order.getUser().getName()).append("!</h2>");
        sb.append("<p>Your order <strong>#").append(order.getOrderNumber()).append("</strong> has been confirmed.</p>");
        sb.append("<table style='width:100%;border-collapse:collapse;'>");
        sb.append("<tr style='background:#1a1a2e;color:white;'>");
        sb.append("<th style='padding:10px;text-align:left;'>Item</th>");
        sb.append("<th style='padding:10px;'>Size</th><th style='padding:10px;'>Qty</th>");
        sb.append("<th style='padding:10px;text-align:right;'>Price</th></tr>");
        order.getItems().forEach(item -> {
            sb.append("<tr style='border-bottom:1px solid #ddd;'>");
            sb.append("<td style='padding:10px;'>").append(item.getProductName()).append("</td>");
            sb.append("<td style='padding:10px;text-align:center;'>").append(item.getSize()).append("</td>");
            sb.append("<td style='padding:10px;text-align:center;'>").append(item.getQuantity()).append("</td>");
            sb.append("<td style='padding:10px;text-align:right;'>₹").append(item.getTotalPrice()).append("</td>");
            sb.append("</tr>");
        });
        sb.append("</table>");
        sb.append("<div style='text-align:right;margin-top:20px;'>");
        sb.append("<p><strong>Total: ₹").append(order.getTotalAmount()).append("</strong></p>");
        sb.append("</div>");
        sb.append("<p>Payment Method: <strong>").append(order.getPaymentMethod()).append("</strong></p>");
        sb.append("</div>");
        sb.append("<div style='background:#1a1a2e;padding:15px;text-align:center;color:#aaa;font-size:12px;'>");
        sb.append("<p>StyleVerse - E-Commerce Clothing Platform</p></div></div>");
        return sb.toString();
    }

    private String buildStatusUpdateHtml(Order order, String statusMessage) {
        return "<div style='font-family:Arial,sans-serif;max-width:600px;margin:0 auto;'>" +
               "<div style='background:#1a1a2e;padding:20px;text-align:center;'>" +
               "<h1 style='color:#e94560;'>StyleVerse</h1></div>" +
               "<div style='padding:30px;'>" +
               "<h2>Order Status Update</h2>" +
               "<p>Your order <strong>#" + order.getOrderNumber() + "</strong> has been updated.</p>" +
               "<div style='background:#f0f8ff;border-left:4px solid #e94560;padding:15px;margin:20px 0;'>" +
               "<p style='margin:0;font-size:18px;'>" + statusMessage + "</p></div>" +
               "<p>Current Status: <strong>" + order.getStatus() + "</strong></p>" +
               "</div></div>";
    }

    private String buildDeliveryAssignmentHtml(Order order) {
        Address addr = order.getShippingAddress();
        return "<div style='font-family:Arial,sans-serif;max-width:600px;margin:0 auto;'>" +
               "<div style='background:#1a1a2e;padding:20px;text-align:center;'>" +
               "<h1 style='color:#e94560;'>StyleVerse</h1></div>" +
               "<div style='padding:30px;'>" +
               "<h2>New Delivery Assignment</h2>" +
               "<p>You have been assigned a new delivery.</p>" +
               "<p><strong>Order #:</strong> " + order.getOrderNumber() + "</p>" +
               "<p><strong>Delivery Address:</strong><br/>" +
               addr.getFullName() + "<br/>" + addr.getAddressLine1() + "<br/>" +
               addr.getCity() + ", " + addr.getState() + " - " + addr.getPincode() + "</p>" +
               "<p><strong>Customer Phone:</strong> " + addr.getPhone() + "</p>" +
               "</div></div>";
    }
}
