# AI-Powered Fitness Tracker: Full-Stack Microservices

An advanced, full-stack fitness application built with a **Microservices Architecture**. This project leverages **Spring Boot**, **React**, and **Generative AI** to provide users with personalized, data-driven fitness insights and workout recommendations.

## 🚀 Key Features

* **AI Fitness Analysis**: Integrates a Generative AI model to analyze user activity data (duration, calories, activity type) and generate tailored health insights.
* **Asynchronous Processing**: Uses **Apache Kafka** to handle event-driven communication between the Activity Service and the AI Service for high-performance analysis.
* **Secure Authentication**: Implements **Keycloak** with **OAuth2** and **OpenID Connect (OIDC)** for robust identity management and secure API access.
* **Scalable Architecture**: Built using **Spring Cloud** components including **Eureka Server** for service discovery and **Spring Cloud Gateway** for centralized request routing.
* **Real-time Dashboard**: A modern, responsive frontend built with **React** and **Vite**, featuring state management via **Redux**.

## 🛠️ Tech Stack

### Backend (Java/Spring Boot)
* **Microservices**: Spring Boot 3.x
* **Service Discovery**: Netflix Eureka
* **API Gateway**: Spring Cloud Gateway
* **Messaging**: Apache Kafka (Asynchronous communication)
* **Security**: Keycloak, OAuth2, JWT
* **AI Integration**: Gemini AI (via Google Generative AI API)
* **Databases**: MongoDB (Activity/AI logs) & MySQL (User data)

### Frontend (React)
* **Framework**: React.js (Vite)
* **State Management**: Redux Toolkit
* **Styling**: Tailwind CSS

---

## 🏗️ Architecture Overview

The system follows a distributed architecture to ensure scalability and fault tolerance:
1.  **Gateway Service**: The entry point for all client requests.
2.  **User Service**: Manages user profiles and authentication status.
3.  **Activity Service**: Records physical activities and publishes events to Kafka.
4.  **AI Service**: Consumes Kafka events, calls the Gemini AI API, and stores fitness recommendations in MongoDB.
5.  **Config Server**: Centralized configuration management for all services.

---

## 🤖 AI Analysis Features

The core "AI Service" transforms raw data into actionable advice. When an activity is logged, the AI generates:
* **Pace Analysis**: Evaluates if your speed is optimal for your fitness goals.
* **Caloric Insights**: Breaks down the efficiency of the energy burned.
* **Workout Suggestions**: Recommends "next steps," such as progressive endurance jogs or interval training.
* **Safety Guidelines**: Provides dynamic safety tips based on the intensity of the workout.

---

## 🚦 Getting Started

### Prerequisites
* Java 21+
* Node.js & npm
* Docker (for Kafka & Keycloak)
* Gemini AI API Key

### Installation & Run Order
To ensure the microservices communicate correctly, start them in this order:

1.  **Infrastructure**: Start MongoDB, MySQL, Kafka, and Keycloak.
2.  **Eureka Server**: Start the discovery service (Port 8761).
3.  **Config Server**: Ensure all configurations are loaded.
4.  **Microservices**: Start `user-service`, `activity-service`, and `ai-service`.
5.  **Gateway**: Start the `gateway-service` (Port 8080/8222).
6.  **Frontend**: 
    ```bash
    cd frontend
    npm install
    npm run dev
    ```

---
