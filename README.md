# Ponca Food Absensi - Android Application

**Ponca Food Absensi** is an Android-based employee attendance system built with modern native Android technologies. It provides robust location tracking and face recognition features to ensure reliable and transparent check-in/check-out capabilities for employees, alongside comprehensive administrative management panels.

## ✨ Core Features

- **Employee Attendance Module**: Check-in and check-out tracking integrated with Face Verification and Location constraints (Geofencing).
- **Admin Dashboard**: Comprehensive dashboard for viewing attendance logs, managing employee data, verifying leave requests (Izin), and configuring geofencing rules.
- **Geofencing Configurator**: Interactive maps to set permitted workplace radius and coordinates.
- **Leave Request Management**: Let employees apply for leaves and let administrators approve or reject them.

## 🛠️ Technology Stack

- **Language**: Kotlin 1.9+
- **UI Framework**: Jetpack Compose (Modern Declarative UI)
- **Architecture**: MVVM (Model-View-ViewModel) + Clean Architecture principles
- **Asynchronous & State**: Kotlin Coroutines and StateFlow/SharedFlow
- **Networking**: Retrofit2 & OkHttp (for REST APIs)
- **Location & Maps**: Google Play Services Location & Google Maps Compose
- **Image Loading**: Coil (Compose Image Loading)
- **Dependency Injection**: Koin / Hilt (if applicable)

## 🏗️ Project Structure

- `app/src/main/java/id/amr/poncafood/`
  - `ui/`: Contains all Jetpack Compose screens, ViewModels, and navigation logics.
    - `admin/`: Admin panels (Report, Employee, Izin, Geofencing).
    - `auth/`: Login screens and authentication flows.
    - `status/`: Attendance status tracking.
  - `data/`: Repositories, local storage (DataStore/Room), API Services, Location Tracker.
  - `domain/`: Business logic, use cases, and app models.

## 🚀 Getting Started

### Requirements
- Android Studio Iguana / Jellyfish or newer.
- Minimum SDK: API 24 (Android 7.0)
- Target SDK: API 34

### Running the App
1. Clone the repository and open the project using **Android Studio**.
2. Wait for Gradle sync to complete successfully.
3. Replace/provide your own Google Maps API Key in `local.properties` or `AndroidManifest.xml` if necessary.
4. Set up the local backend API URL in your network configuration (Retrofit setup) if you're running the backend on `localhost`.
5. Run the `app` configuration on an emulator or physical device.

## 🛡️ Best Practices & Quality Control
- **Android Lint** configured for enforcing coding standards and stability.
- **Modern Architecture**: All UI components are state-driven using Compose's state management, allowing for predictable rendering and testable logic.

---
*Built with ❤️ for Ponca Food.*
