package com.example;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * BeApplication - Main Application Entry Point
 * 
 * AURUM Backend - Production-Grade Portfolio Manager API
 * 
 * Features:
 * - Clean Layered Architecture: Controller → Service → Domain → Repository
 * - SOLID Principles: Single Responsibility, Open/Closed, Liskov, Interface Segregation, Dependency Inversion
 * - Design Patterns: Repository, Service Facade, DTO, Entity, Transaction Script
 * - Production Ready: Exception Handling, Logging, OpenAPI/Swagger, Validation
 * - Data Integrity: ACID Transactions, Foreign Keys, Constraints
 * - Performance: Indexed queries, Lazy Loading, Composite Indexes
 * 
 * API Base URL: http://localhost:8080/api/v1
 * Swagger UI: http://localhost:8080/swagger-ui.html
 * OpenAPI Spec: http://localhost:8080/v3/api-docs
 * 
 * Default Database: MySQL on localhost:3306
 * Database Name: aurum_db
 * Default Credentials: root/password
 */
@SpringBootApplication
@EnableScheduling
@Slf4j
public class BeApplication {

	public static void main(String[] args) {
		SpringApplication.run(BeApplication.class, args);

	}

}
