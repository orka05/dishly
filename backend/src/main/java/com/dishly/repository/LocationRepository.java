package com.dishly.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.dishly.model.Location;

public interface LocationRepository extends JpaRepository<Location, Long> {

	/** Returns the prepared locations; places typed in as a recipe origin have no coordinates. */
	List<Location> findByLatitudeIsNotNull();
}