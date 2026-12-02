package com.dishly.model;

import java.math.BigDecimal;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "locations")
public class Location {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String country;

	private String region;

	private String city;

	private BigDecimal latitude;

	private BigDecimal longitude;

	protected Location() {
	}

	public Long getId() {
		return id;
	}

	/** Human-readable name, e.g. "Novi Sad, Serbia". */
	public String getLabel() {
		String place = city != null ? city : region;
		if (place == null) {
			return country;
		}
		return country == null ? place : place + ", " + country;
	}
}