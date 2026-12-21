package vn.rikkeijb.renti.house_service;

import org.springframework.boot.SpringApplication;

public class TestHouseServiceApplication {

	public static void main(String[] args) {
		SpringApplication.from(HouseServiceApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
