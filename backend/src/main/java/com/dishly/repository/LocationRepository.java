package com.dishly.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.dishly.model.Location;

public interface LocationRepository extends JpaRepository<Location, Long> {

	/** Only places with known coordinates can be used as a profile region. */
	List<Location> findByLatitudeIsNotNull();
}
