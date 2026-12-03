package com.travelguard;

import org.springframework.boot.Banner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class RestTemplateApplication {

	public static void main(String[] args) {
		SpringApplication application = new SpringApplication(RestTemplateApplication.class);
		application.setBannerMode(Banner.Mode.OFF);
		application.run(args);
	}

}
