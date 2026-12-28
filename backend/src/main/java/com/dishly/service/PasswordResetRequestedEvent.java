package com.dishly.service;

public record PasswordResetRequestedEvent(String username, String email, String resetToken) {
}
