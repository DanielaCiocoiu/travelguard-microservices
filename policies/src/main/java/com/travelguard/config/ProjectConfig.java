package com.travelguard.config;

import org.springframework.context.annotation.*;

@Configuration
@ComponentScan(basePackages = {"com.travelguard", "com.travelguard.aspects"})
@EnableAspectJAutoProxy
public class ProjectConfig {



}
