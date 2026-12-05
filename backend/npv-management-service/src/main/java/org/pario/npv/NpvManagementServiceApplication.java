package org.pario.npv;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class NpvManagementServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(NpvManagementServiceApplication.class, args);
	}

}
