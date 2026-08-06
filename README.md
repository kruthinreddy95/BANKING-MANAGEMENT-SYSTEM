# Banking Application

A Java Spring Boot application for banking account opening with Aadhaar integration.

## Features

- Upload Aadhaar document
- Fetch user details from Aadhaar
- Save Aadhaar file and details to database
- REST API for account creation

## Prerequisites

- JDK 17
- Maven 3.9.9
- MySQL (or H2 for testing)

## Setup

1. Clone the repository
2. Configure database in `src/main/resources/application.properties`
3. Run `mvn clean install`
4. Run `mvn spring-boot:run`

## API

### Create Account

POST /api/accounts/create

Parameters:
- name: String
- aadhaarNumber: String
- aadhaarFile: MultipartFile

## Database

Uses H2 in-memory database for development.

To use MySQL, update `application.properties` and add MySQL dependency.