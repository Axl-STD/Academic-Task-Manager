<div align="center">

<img src="docs/icon.png" alt="Academic Task Manager icon" width="96">

# Academic Task Manager

**An Android app for managing individual and group coursework, with student, teacher and admin roles**

![Android](https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![PHP](https://img.shields.io/badge/PHP-777BB4?style=for-the-badge&logo=php&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)

</div>

## About

Built for an introductory mobile development course. It goes beyond a single-user checklist: teachers organize students into sections, and classmates can share group tasks and track who has finished their part. The app UI is in Spanish.

## Screenshots

<table>
  <tr>
    <td><img src="docs/login.png" alt="Login screen" width="200"></td>
    <td><img src="docs/tasks.png" alt="Student task list" width="200"></td>
    <td><img src="docs/task-detail.png" alt="Group task detail" width="200"></td>
    <td><img src="docs/teacher.png" alt="Teacher sections view" width="200"></td>
  </tr>
  <tr>
    <td align="center">Login</td>
    <td align="center">My tasks</td>
    <td align="center">Group task</td>
    <td align="center">Teacher view</td>
  </tr>
</table>

## Features

- 👥 **Three roles:** students manage their tasks, teachers create sections and enroll students, admins manage users.
- 🤝 **Group tasks:** assign classmates and see who has completed their part.
- 🔔 **Reminders:** personal reminders with date, time and frequency, scheduled with WorkManager.
- 🖼️ **Profiles** with editable info and profile photo.

## Tech stack

| Layer | Tools |
|---|---|
| Android app | Kotlin, Retrofit + Moshi, Room, WorkManager, Material Components |
| REST API | PHP (PDO) returning JSON |
| Database | PostgreSQL |

## Run locally

1. Create a PostgreSQL database and import `database/schema.sql`.
2. Set your database credentials in `api_rest_2/db.php`.
3. Serve the `api_rest_2/` folder with PHP (with the `pdo_pgsql` extension), for example through XAMPP.
4. In `RetrofitClient.kt`, set `SERVER_IP` to your server address, and add that IP to `res/xml/network_security_config.xml`.
5. Open the project in Android Studio and run it on a device or emulator.

## Author

[Axl](https://github.com/Axl-STD)
