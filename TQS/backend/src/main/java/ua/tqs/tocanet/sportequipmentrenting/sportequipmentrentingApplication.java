package ua.tqs.tocanet.sportequipmentrenting;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class sportequipmentrentingApplication {

	public static void main(String[] args) {
		SpringApplication.run(sportequipmentrentingApplication.class, args);
	}

}
