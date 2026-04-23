# Employee Performance Tracker (EPT)
### Production-grade Android app · Kotlin · Jetpack Compose · Firebase

---

## Architecture Overview

```
app/
├── di/                          ← Hilt modules (Firebase, Repositories)
├── domain/
│   ├── model/                   ← Entities (Employee, Task, PerformanceEvaluation…)
│   ├── repository/              ← Repository interfaces + Resource<T> wrapper
│   ├── usecase/                 ← All business use cases (AddEmployee, LoginUseCase…)
│   └── validator/               ← Input validation logic (AuthValidator, EmployeeValidator…)
├── data/
│   ├── datasource/              ← Firebase data sources (Firestore, Auth, Storage)
│   ├── model/                   ← Firestore DTOs + Timestamp↔kotlinx-datetime mappers
│   └── repository/              ← Repository implementations
└── presentation/
    ├── navigation/              ← AppNavigation, Screen sealed class
    ├── screen/                  ← All Compose screens
    ├── state/                   ← UiState sealed classes per screen
    ├── viewmodel/               ← All ViewModels (StateFlow-based)
    └── ui/
        ├── components/          ← Reusable Compose components
        └── theme/               ← Material 3 colors, typography, EptTheme
```

---

## Firebase Setup (Step-by-Step)

### 1. Create Firebase Project
1. Go to [https://console.firebase.google.com](https://console.firebase.google.com)
2. Click **Add Project** → name it `ept-tracker-prod`
3. Enable Google Analytics (optional)

### 2. Register Android App
1. In Project Overview click **+ Add app** → Android
2. Package name: `com.ept.tracker`
3. Download `google-services.json`
4. Place the file at: `app/google-services.json`

### 3. Enable Firebase Authentication
1. Firebase Console → **Authentication** → **Get Started**
2. **Sign-in method** → Enable **Email/Password**
3. Create admin user:
   - Authentication → Users → **Add User**
   - Email: `mvvikas159@gmail.com` / Password: your Firebase Auth password

### 4. Set Up Firestore
1. Firestore Database → **Create Database**
2. Choose **Production mode** (rules will be applied separately)
3. Select a region close to your users (e.g. `asia-south1` for India)

### 5. Enable Firebase Storage
1. Storage → **Get Started**
2. Accept default rules (will be replaced)

### 6. Deploy Security Rules
```bash
# Install Firebase CLI
npm install -g firebase-tools

# Login
firebase login

# Initialize (select Firestore + Storage, existing project)
firebase init

# Deploy rules and indexes
firebase deploy --only firestore:rules,firestore:indexes,storage
```

### 7. Firestore Composite Indexes
The `firestore.indexes.json` file contains all required composite indexes.
Deploy them with: `firebase deploy --only firestore:indexes`

Manual indexes to create if needed:
| Collection | Fields | Order |
|---|---|---|
| employees | isActive ASC, name ASC | — |
| employees | isActive ASC, department ASC, name ASC | — |
| tasks | assignedTo ASC, deadline ASC | — |
| performance | employeeId ASC, evaluatedAt DESC | — |

---

## Firestore Schema

### `employees/{employeeId}`
```json
{
  "employeeId": "EMP001",          // Business-level unique ID (immutable)
  "name": "Alice Johnson",
  "department": "ENGINEERING",     // Enum name string
  "role": "Senior Developer",
  "joiningDate": <Timestamp>,
  "email": "alice@company.com",
  "contact": "9876543210",
  "profileImageUrl": null,         // Firebase Storage URL or null
  "isActive": true,                // Soft delete flag
  "createdAt": <Timestamp>,
  "updatedAt": <Timestamp>
}
```

### `tasks/{taskId}`
```json
{
  "taskId": "TASK-001",
  "title": "Implement login screen",
  "description": "Build login with Firebase Auth...",
  "assignedTo": "<employee_doc_id>",
  "assignedToName": "Alice Johnson",
  "assignedBy": "<auth_uid>",
  "deadline": <Timestamp>,
  "assignedDate": <Timestamp>,
  "priority": "HIGH",              // LOW | MEDIUM | HIGH
  "status": "IN_PROGRESS",         // PENDING | IN_PROGRESS | COMPLETED | REVIEWED
  "updatedAt": <Timestamp>
}
```

### `performance/{perfId}`
```json
{
  "employeeId": "<employee_doc_id>",
  "employeeName": "Alice Johnson",
  "department": "ENGINEERING",
  "qualityOfWork": 4,              // 1–5
  "timeliness": 5,
  "attendance": 5,
  "communication": 4,
  "innovation": 3,
  "overallRating": 4.2,            // Computed average
  "remarks": "Excellent quarter.",
  "evaluatedBy": "<auth_uid>",
  "evaluatedAt": <Timestamp>,
  "period": "2024-Q4"              // Used for monthly trend grouping
}
```

---

## Running the Project

### Prerequisites
- Android Studio Hedgehog (2023.1.1) or newer
- JDK 17
- Android SDK 34
- A Firebase project with `google-services.json` placed in `app/`

### Steps
```bash
# 1. Clone the repo
git clone https://github.com/your-org/ept-android.git
cd ept-android

# 2. Place google-services.json
cp /path/to/google-services.json app/

# 3. Open in Android Studio
# File → Open → select the project root

# 4. Sync Gradle
# Android Studio will auto-sync; or: ./gradlew --refresh-dependencies

# 5. Run on device/emulator
./gradlew installDebug
# or press the Run button in Android Studio
```

### Seeding Sample Data (debug only)
In your debug Activity or a test, call:
```kotlin
lifecycleScope.launch {
    SeedData.seed(Firebase.firestore)
}
```

---

## Key Design Decisions

| Decision | Choice | Reason |
|---|---|---|
| Soft delete for employees | `isActive = false` | Preserves historical task/performance data |
| Firestore offline persistence | Enabled (unlimited cache) | Works offline, syncs on reconnect |
| Debounce on search | 300ms StateFlow debounce | Avoids excessive Firestore reads |
| Optimistic UI | Real-time listeners via `callbackFlow` | UI reflects DB changes instantly |
| Status transition rule | Reviewed only after Completed | Enforced in TaskValidator + Firestore rules |
| Timestamps | `kotlinx-datetime` + Firestore Timestamp | Type-safe cross-platform dates |
| Analytics aggregation | Client-side groupBy on single scan | Avoids N+1 Firestore reads |
| Report export | `FileProvider` + `Intent.ACTION_SEND` | Scoped storage compatible (API 29+) |

---

## Dependencies Summary

```
Firebase BOM 32.7.4
  firebase-auth-ktx
  firebase-firestore-ktx (offline persistence enabled)
  firebase-storage-ktx

Compose BOM 2024.02.01
  material3
  navigation-compose

Hilt 2.50
  hilt-android + hilt-navigation-compose

kotlinx-coroutines-android 1.7.3
kotlinx-datetime 0.5.0
coil-compose 2.6.0  (profile images)
MPAndroidChart v3.1.0  (bar/pie/line charts)
androidx-paging 3.2.1  (large list pagination)
core-splashscreen 1.0.1
```

---

## Security Checklist
- [x] All Firestore reads/writes require Firebase Auth
- [x] Employee hard-deletes blocked at rules level
- [x] Performance scores validated server-side (1–5 range)
- [x] Task description min-length enforced server-side
- [x] Profile images: max 5MB, images only, authenticated upload
- [x] Analytics cache is read-only for clients
- [x] `google-services.json` excluded from version control (add to `.gitignore`)
- [x] No API keys hardcoded in source code

---

## ProGuard (Release Build)
The release build enables minification and resource shrinking.  
Add to `proguard-rules.pro`:
```proguard
# Firebase
-keepattributes Signature
-keepattributes *Annotation*
-keepnames class com.google.firebase.**
# Firestore POJO classes
-keep class com.ept.tracker.data.model.** { *; }
# MPAndroidChart
-keep class com.github.mikephil.charting.** { *; }
```
