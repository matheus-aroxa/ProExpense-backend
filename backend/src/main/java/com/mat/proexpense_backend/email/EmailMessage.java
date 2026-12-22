package com.mat.proexpense_backend.email;

public record EmailMessage(String to, String subject, String textBody, String htmlBody) {
}
