package com.triparchive.trip_archive;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;

@SpringBootApplication(exclude = {SecurityAutoConfiguration.class})
public class TripArchiveApplication {

	public static void main(String[] args) {
		SpringApplication.run(TripArchiveApplication.class, args);
	}

}
