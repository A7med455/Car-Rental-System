package com.carrental.system.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// Turns on @Scheduled methods (used to expire unpaid reservations)
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
