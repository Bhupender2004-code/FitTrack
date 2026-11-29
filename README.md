# FitTrack

> **Move mindfully, track every stride.**  
> A modern, privacy-first, offline-ready Android fitness tracking application built with **Kotlin**, **Jetpack Compose**, and **Material Design 3**.

---

## Overview

**FitTrack** helps users monitor daily physical movement, log workouts, estimate calorie expenditure, customize personal fitness goals, and inspect daily, weekly, and monthly trends—without requiring cloud accounts, login walls, or internet connectivity. All records remain safely stored on-device using **Room (SQLite)** and **Preferences DataStore**.

---

## Screenshots

| Home Dashboard | Workouts History | Progress Analytics |
| :---: | :---: | :---: |
| <img src="screenshot/home_dashboard.jpeg" alt="FitTrack Home Dashboard" width="240" /> | <img src="screenshot/workouts_history.jpeg" alt="FitTrack Workouts History" width="240" /> | <img src="screenshot/progress_analytics.jpeg" alt="FitTrack Progress Analytics" width="240" /> |

---

## Key Features

- **Home Dashboard**
  - Animated daily activity goal ring and 2×2 metric cards for **Steps**, **Calories Burned**, **Workout Duration**, and **Distance Covered**.
  - 7-day weekly activity summary strip with streak tracking.
  - Quick manual step logging (`+500`, `+1000`, `+2500`, or custom steps) and optional live hardware step-sensor tracking (`Sensor.TYPE_STEP_COUNTER`).

- **Activity & Workout Logging**
  - Full **Add / Edit / Delete** support across exercise categories: *Running, Walking, Cycling, Gym, Yoga, Swimming,* and *HIIT*.
  - Automatic **MET-based calorie estimation** tailored to activity type, duration, and user body weight—with manual override support.
  - Built-in Material 3 Date & Time pickers and optional distance and step fields.

- **Workout History**
  - Chronological list of completed workouts with weekly total workout duration summary and horizontal exercise-type filter chips.

- **Interactive Progress Analytics**
  - Segmented **Daily**, **Weekly**, and **Monthly** views.
  - Custom Jetpack Compose **Canvas charts** for Step-Count Progress (bar chart), Calories Burned (area-line graph), and Workout Duration (bar chart) with touch-to-inspect tooltips.

- **Goals & Achievement Badges**
  - Customizable daily targets for **Steps**, **Calories**, and **Workout Minutes** with live progress bars.
  - Dynamic achievement badge system (*First Stride, 5K Mover, 10K Explorer, Calorie Crusher, Workout Warrior, Daily Trifecta, Endurance Club, Consistency Spark*).

- **Profile, Settings & Dev Tools**
  - Editable local user profile (name, email, and body weight) and distance unit preference (`km` / `mi`).
  - **Material You Dynamic Color** support on Android 12+ alongside a curated default palette (`#071B2B`, `#167D8D`, `#B9E4E8`, `#EEEEEE`) and System / Light / Dark appearance modes.
  - Integrated **Dev** section displaying build diagnostics, SQLite database metrics, sensor status, demo week seeder, and log management tools.

---

## Tech Stack & Architecture

| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin |
| **UI Framework** | Jetpack Compose + Material Design 3 |
| **Architecture** | MVVM (`ViewModel` + `StateFlow` + Repository Pattern) |
| **Navigation** | Jetpack Navigation Compose (Adaptive `NavigationBar` / `NavigationRail`) |
| **Local Database** | Room SQLite (`users`, `activities`, `workouts`, `fitness_goals`, `progress_records`) |
| **Preferences** | Jetpack Preferences DataStore |
| **Sensors** | Android `SensorManager` (`TYPE_STEP_COUNTER` with `ACTIVITY_RECOGNITION`) |
| **Typography** | Bundled *Plus Jakarta Sans* & *Inter* |

---

## Color Palette (Default Fallback Theme)

| Role | Hex |
| :--- | :--- |
| Deep Navy | `#071B2B` |
| Ocean Teal | `#167D8D` |
| Soft Ice Aqua | `#B9E4E8` |
| Crisp Off-White | `#EEEEEE` |

*(Supports Android 12+ Material You Dynamic Wallpaper Colors via Settings.)*

---

## Getting Started

1. Clone the repository:
   ```bash
   git clone https://github.com/Bhupender2004-code/FitTrack.git
   ```
2. Open the project in **Android Studio** (or build via Gradle CLI).
3. Build and run unit tests:
   ```bash
   gradle :app:assembleDebug
   gradle :app:testDebugUnitTest
   ```

---

## App Info & Developer

- **Application ID:** `com.bhupendra.Fittrack`
- **Version:** `1.0.0`
- **Minimum SDK:** Android 7.0 (API 24) • **Target SDK:** API 36
- **Developer:** **Bhupender Singh**
- **GitHub Profile:** [https://github.com/Bhupender2004-code](https://github.com/Bhupender2004-code)
- **Source & New Releases:** [https://github.com/Bhupender2004-code/FitTrack](https://github.com/Bhupender2004-code/FitTrack)
