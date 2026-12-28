package com.dishly.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "app_users")
public class AppUser {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String username;

	@Column(nullable = false)
	private String email;

	@Column(name = "password_hash", nullable = false)
	private String passwordHash;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private Role role = Role.USER;

	@Column(name = "activated_at")
	private Instant activatedAt;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt = Instant.now();

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "location_id")
	private Location location;

	private String bio;

	/** File name of the uploaded profile picture, relative to the avatar storage directory. */
	@Column(name = "avatar_path")
	private String avatarPath;

	protected AppUser() {
	}

	public AppUser(String username, String email, String passwordHash) {
		this.username = username;
		this.email = email;
		this.passwordHash = passwordHash;
	}

	public boolean isActivated() {
		return activatedAt != null;
	}

	public void activate() {
		if (activatedAt == null) {
			activatedAt = Instant.now();
		}
	}

	public void changePassword(String passwordHash) {
		this.passwordHash = passwordHash;
	}

	public Long getId() {
		return id;
	}

	public String getUsername() {
		return username;
	}

	public String getEmail() {
		return email;
	}

	public String getPasswordHash() {
		return passwordHash;
	}

	public Role getRole() {
		return role;
	}

	public Instant getActivatedAt() {
		return activatedAt;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	/** Changing the location only affects recipes published afterwards. */
	public void updateProfile(String bio, Location location) {
		this.bio = bio;
		this.location = location;
	}

	public void setAvatarPath(String avatarPath) {
		this.avatarPath = avatarPath;
	}

	public Location getLocation() {
		return location;
	}

	public String getBio() {
		return bio;
	}

	public String getAvatarPath() {
		return avatarPath;
	}
}