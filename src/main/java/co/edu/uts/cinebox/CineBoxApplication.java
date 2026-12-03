package co.edu.uts.cinebox;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@org.springframework.scheduling.annotation.EnableScheduling
public class CineBoxApplication {

	public static void main(String[] args) {
		SpringApplication.run(CineBoxApplication.class, args);
	}

}
