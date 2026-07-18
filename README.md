# Academic Task Manager

<!-- PROJECT BANNER PLACEHOLDER -->
<!-- Recommended size: 1280x400px. You can host your banner inside your repository (e.g., assets/banner.png) or use an external image hosting service. -->
![Academic Task Manager Banner](https://via.placeholder.com/1280x400?text=Academic+Task+Manager+Banner+Placeholder)

<p align="center">
  <img src="https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android" />
  <img src="https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Java-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java" />
  <img src="https://img.shields.io/badge/PHP-777BB4?style=for-the-badge&logo=php&logoColor=white" alt="PHP" />
  <img src="https://img.shields.io/badge/PostgreSQL-4169E1?style=for-the-badge&logo=postgresql&logoColor=white" alt="PostgreSQL" />
</p>

---

## 📌 Project Genesis & Vision

This project originated as a cornerstone assignment for an **Introductory Course in Mobile Application Development**. The baseline objective was to create a functional task manager for Android. However, from its inception, the vision for this application was far more ambitious than a standard, static single-user checklist. 

The core goal was to build a highly **interactive, networked environment** capable of bridging the gap between local installations and online academic architectures. The long-term architectural inspiration was to dynamically integrate this platform with professional learning management frameworks like **CANVAS**. 

To drive user engagement and collaborative workflows, the scope was expanded to include features typically found in production-grade software: collaborative group spaces, dynamic profile configurations, and robust section-based administration. The system establishes two clear operational workflows:
*   **Administrators / Instructors**: Retain structural control over sections and courses, programmatically provisioning student profiles and populating distinct classroom rosters.
*   **Students**: Interact seamlessly within their designated academic sections, self-managing their workload while collaborating on shared group assignments and receiving customized system reminders.

---

## 🛠️ Tech Stack & Tools

The platform leverages a classic, multi-tier software architecture designed to separate client interactions, API business logic, and relational data persistence.

*   **Frontend (Android Client)**: Built natively inside **Android Studio** utilizing a hybrid **Kotlin + Java** codebase. This ensures reliable view lifecycles, structured object-oriented models, and seamless UI thread handling.
*   **Backend API Gateway**: Developed using **PHP** to process HTTP REST requests, route database transactional logic, and serve clean JSON payloads to the mobile application.
*   **Database Management System (DBMS)**: Powered by **PostgreSQL** to handle strict relational integrity, asset scaling, and complex sub-queries.
*   **Local Infrastructure & Administration**: Orchestrated via **XAMPP** to host the local web server environment and PHP runtimes, alongside **DBeaver Universal Database Tool** to model, write, and audit the relational schemas.

---

## 🚀 Key Features

*   **Multi-Role Educational Workflow**: Specialized portals for instructors to structure classes and assign tasks, alongside clean dashboards for student performance.
*   **Interactive Group Task Allocation**: Students enrolled within identical academic boundaries can coordinate schedules, delegate tasks, and update progress cooperatively.
*   **Dynamic Customization**: Includes persistent profile picture management to identify active classroom peers.
*   **Advanced Reminders System**: Configured with modular alerting algorithms to parse due dates and dispatch multi-tiered system notifications to prevent missed academic deadlines.

---

## 📋 Prerequisites & Local Deployment Guide

If you wish to deploy, run, and modify this project locally on your machine, follow these step-by-step setup requirements.

### 1. Hardware & Local Server Environment
*   **IDE**: Android Studio (Jellyfish or newer recommended).
*   **Local Server Wrapper**: XAMPP installed on your desktop.
*   **PostgreSQL Support**: Ensure your XAMPP installation includes the `php_pdo_pgsql` and `php_pgsql` extensions enabled within your active `php.ini` file.
*   **Database Client**: DBeaver or pgAdmin to interface with the local database instance.

### 2. Database Initialization
1. Start your local PostgreSQL server via your OS services or XAMPP Control Panel.
2. Open **DBeaver**, create a new database instance named `academic_task_manager`.
3. Open a SQL Editor tab, copy the contents of `/database/schema.sql`, and execute the entire script to generate tables, constraints, and relational indexes.

### 3. Backend API Deployment
1. Move the complete `/api_rest_2/` directory into your XAMPP local server root directory (typically `C:\xampp\htdocs\` on Windows or `/Applications/XAMPP/htdocs/` on macOS).
2. Inside your `htdocs/api_rest_2/config/` folder, replicate your database connection string template into a fully populated configuration file (e.g., `config.php`). Ensure your local PostgreSQL port, default username, and password fields match your server credentials.
3. Start the Apache web module in XAMPP and verify the API endpoint is responding by visiting `http://localhost/api_rest_2/` in your browser.

### 4. Mobile App Configuration
1. Import the `/app` folder into **Android Studio**.
2. Locate the network configurations class or constants file inside your package architecture (e.g., `network/NetworkClient.kt`).
3. Replace the active base URL domain pointing to `localhost` with your machine’s actual local network IP address (e.g., `http://192.168.X.X/api_rest_2/`). *Note: Android emulators treat `localhost` as their own internal loopback interface, meaning you must specify your machine's local IPv4 network address.*
4. Sync your Gradle scripts (`build.gradle.kts`) and execute the application target using a connected physical device or an Android Virtual Device (AVD).

---

## 📈 Future Scope & Extensions
*   Finalizing full-duplex socket layers to deploy real-time internal classroom text messaging.
*   Consuming active CANVAS open APIs to synchronize real-time homework schedules automatically without requiring manual instructor administration.
