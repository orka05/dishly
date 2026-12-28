package com.dishly.service.impl;

import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.util.HtmlUtils;
import org.springframework.web.util.UriComponentsBuilder;

import com.dishly.config.AppProperties;
import com.dishly.service.AccountMailService;
import com.dishly.service.PasswordResetRequestedEvent;
import com.dishly.service.UserRegisteredEvent;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

@Service
public class AccountMailServiceImpl implements AccountMailService {

	private static final Logger log = LoggerFactory.getLogger(AccountMailService.class);

	private final ObjectProvider<JavaMailSender> mailSender;
	private final AppProperties properties;

	public AccountMailServiceImpl(ObjectProvider<JavaMailSender> mailSender, AppProperties properties) {
		this.mailSender = mailSender;
		this.properties = properties;
	}

	/** Runs only after the user is committed, so no email is sent for a failed registration. */
	@Async
	@TransactionalEventListener
	@Override
	public void onUserRegistered(UserRegisteredEvent event) {
		String link = frontendLink("/activate", event.activationToken());
		String body = """
				<p>Hi %s,</p>
				<p>Thanks for signing up for Dishly! Click the link below to activate your account:</p>
				<p><a href="%s">Activate my account</a></p>
				<p>The link is valid for %s. If you did not create an account, you can ignore this email.</p>
				""".formatted(HtmlUtils.htmlEscape(event.username()), link,
				validity(properties.activationTokenValidity()));
		send(event.email(), "Activate your Dishly account", body, link);
	}

	/** Runs only after the token is committed, so the link in the email always works. */
	@Async
	@TransactionalEventListener
	@Override
	public void onPasswordResetRequested(PasswordResetRequestedEvent event) {
		String link = frontendLink("/reset-password", event.resetToken());
		String body = """
				<p>Hi %s,</p>
				<p>We received a request to reset your Dishly password. Click the link below to choose a new one:</p>
				<p><a href="%s">Reset my password</a></p>
				<p>The link is valid for %s and can be used once. If you did not ask to reset your password, you can
				ignore this email.</p>
				""".formatted(HtmlUtils.htmlEscape(event.username()), link,
				validity(properties.passwordResetTokenValidity()));
		send(event.email(), "Reset your Dishly password", body, link);
	}

	private String frontendLink(String path, String token) {
		return UriComponentsBuilder.fromUriString(properties.frontendUrl())
				.path(path)
				.queryParam("token", token)
				.toUriString();
	}

	private void send(String to, String subject, String htmlBody, String link) {
		JavaMailSender sender = mailSender.getIfAvailable();
		if (sender == null) {
			// spring.mail.host is not configured (local development without SMTP).
			log.warn("Mail is not configured. Link for {} ({}): {}", to, subject, link);
			return;
		}

		try {
			MimeMessage message = sender.createMimeMessage();
			MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
			helper.setFrom(properties.mailFrom());
			helper.setTo(to);
			helper.setSubject(subject);
			helper.setText(htmlBody, true);
			sender.send(message);
			log.info("Email \"{}\" sent to {}", subject, to);
		}
		catch (MessagingException | MailException ex) {
			log.error("Failed to send email \"{}\" to {}", subject, to, ex);
		}
	}

	private static String validity(Duration duration) {
		long hours = duration.toHours();
		if (hours >= 1) {
			return hours == 1 ? "1 hour" : hours + " hours";
		}
		return duration.toMinutes() + " minutes";
	}
}