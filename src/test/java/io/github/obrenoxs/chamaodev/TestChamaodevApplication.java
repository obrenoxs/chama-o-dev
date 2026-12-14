package io.github.obrenoxs.chamaodev;

import org.springframework.boot.SpringApplication;

public class TestChamaodevApplication {

	public static void main(String[] args) {
		SpringApplication.from(ChamaodevApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
