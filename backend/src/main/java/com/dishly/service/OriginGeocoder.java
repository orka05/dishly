package com.dishly.service;

import java.time.Duration;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@Service
public class OriginGeocoder {

	private static final Pattern PLACE = Pattern.compile("(?=.*\\p{L})[\\p{L}\\p{M}\\p{N}\\p{Zs}\\p{Pd}.,'’()&]+");

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record Point(Double lat, Double lon) {}

	private final RestClient client;
	private long nextRequest = System.nanoTime();

	public OriginGeocoder(@Value("${app.geocoding-url:https://nominatim.openstreetmap.org/search}") String url) {
		var factory = new SimpleClientHttpRequestFactory();
		factory.setConnectTimeout(Duration.ofSeconds(2));
		factory.setReadTimeout(Duration.ofSeconds(4));
		client = RestClient.builder().baseUrl(url).requestFactory(factory)
				.defaultHeader(HttpHeaders.USER_AGENT, "Dishly-RecipeMap/1.0").build();
	}

	/** Send only the geographic fields of a recipe, never user or profile data. */
	public Point locate(String country, String region, String city) {
		if (Stream.of(country, region, city).anyMatch(value -> value != null && !PLACE.matcher(value).matches())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter place names only for the recipe origin.");
		}
		reserveRequest();
		Point[] results;
		try {
			results = client.get().uri(builder -> builder
					.queryParam("format", "jsonv2").queryParam("limit", 1)
					.queryParamIfPresent("country", Optional.ofNullable(country))
					.queryParamIfPresent("state", Optional.ofNullable(region))
					.queryParamIfPresent("city", Optional.ofNullable(city))
					.build()).retrieve().body(Point[].class);
		} catch (RestClientException ex) {
			throw unavailable();
		}
		if (results == null) {
			throw unavailable();
		}
		if (results.length == 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Recipe origin not found. Check the country, region or city, or leave the origin blank.");
		}
		Point point = results[0];
		if (point == null || point.lat() == null || point.lon() == null
				|| !Double.isFinite(point.lat()) || !Double.isFinite(point.lon())
				|| Math.abs(point.lat()) > 90 || Math.abs(point.lon()) > 180) {
			throw unavailable();
		}
		return point;
	}

	// Public Nominatim allows one request per second. Avoid queuing transactions behind network calls.
	private synchronized void reserveRequest() {
		long now = System.nanoTime();
		if (now - nextRequest < 0) {
			throw unavailable();
		}
		nextRequest = now + Duration.ofSeconds(1).toNanos();
	}

	private ResponseStatusException unavailable() {
		return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
				"Could not verify the recipe origin. Try again shortly or leave the origin blank.");
	}
}
