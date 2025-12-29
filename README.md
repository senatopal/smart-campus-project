# SHSNA

SHSNA is an Android application designed for campus safety and incident reporting for our Mobile Programming Term Project. It allows users to submit reports with location data, view reports on a map, receive notifications, and manage user accounts. The app includes features for both regular users and administrators.

## Features

- **User Authentication**: Register, login, and manage user profiles
- **Report Submission**: Create incident reports with location data
- **Map Integration**: View reports on an interactive map using OpenStreetMap
- **Notifications**: Receive push notifications for updates and emergencies
- **Admin Panel**: Administrative tools for managing users and reports
- **Location Services**: GPS-based location tracking for accurate reporting
- **Offline Support**: Local database storage using Room

## Technologies Used

- **Language**: Kotlin
- **UI Framework**: Jetpack Compose
- **Architecture**: MVVM
- **Database**: Room
- **Maps**: OSMDroid
- **Location**: Google Play Services Location
- **Navigation**: Jetpack Navigation Compose
- **Build Tool**: Gradle with Kotlin DSL

## Requirements

- Android Studio Arctic Fox or later
- Minimum SDK: API 24 (Android 7.0)
- Target SDK: API 36 (Android 16)
- Java 11

## Installation

1. Clone the repository:
   ```bash
   git clone https://github.com/your-username/shsna.git
   cd shsna
   ```

2. Open the project in Android Studio.

3. Sync the project with Gradle files.

4. Build and run the app on an emulator or physical device.

## Permissions

The app requires the following permissions:
- Internet access
- Location access (fine and coarse)
- Network state access
- Post notifications (Android 13+)
- Camera access

