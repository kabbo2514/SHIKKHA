# Shikkha (শিক্ষা)

**Shikkha** is an Android educational application designed for NCTB students in Bangladesh. It provides a complete learning experience with curriculum browsing, MCQ practice, timed examinations, creative questions, social features, and an integrated admin panel.

Built with Kotlin, Jetpack Compose (Material 3), MVVM, Hilt, and Supabase.

---

## 📱 Project Information

| Detail | Information |
|---|---|
| App Name | Shikkha (শিক্ষা) |
| Package Name | `com.nctb.learn` |
| Platform | Android |
| Language | Kotlin |
| UI Framework | Jetpack Compose |
| Backend | Supabase |
| Architecture | MVVM |
| Supported Languages | English & Bangla |

## ✨ Features

### 📚 Learning System
- Curriculum browsing
- Subject and chapter navigation
- MCQ practice
- Instant practice results
- Mistake review system
- Timed examinations
- Creative Questions (CQ)
- Server-side exam scoring
- XP and leaderboard system

### 👤 Account System
- User registration and login
- Admin-based account approval
- User roles and permissions
- Profile management
- Account settings

### 🛡️ Admin Panel
- Dashboard and statistics
- Approve and reject accounts
- Suspend users
- Manage user roles
- Search students
- Add, edit, and delete MCQ questions
- Add, edit, and delete Creative Questions

### 🌐 Social Features
- Student search
- Friend requests
- Accept and decline requests
- Unfriend users
- Block and unblock users
- User reporting
- Leaderboard

### 🔔 Notification System
- In-app notification inbox
- Unread notification tracking
- Notification preferences
- Device token management

### 🎨 User Interface
- Modern Material 3 design
- Dark and light themes
- English and Bangla localization
- Bangla numerical support
- Modern navigation system
- Responsive layouts

---

## 🚀 Upcoming Features

The following features are planned for future releases and are not yet available in the current version.

| Feature | Description | Status |
|---|---|---|
| Push Notifications | Firebase Cloud Messaging (FCM) integration | 🔜 Upcoming |
| Battle System | Live 1v1 educational battles | 🔜 Upcoming |
| Video Lessons | Online video lessons and offline downloads | 🔜 Upcoming |
| Premium | Premium membership and exclusive features | 🔜 Upcoming |

These features will be introduced in upcoming releases.

---

## 🛠️ Tech Stack

- **Kotlin** — Primary programming language
- **Jetpack Compose** — Modern Android UI
- **Material 3** — Design system
- **MVVM** — Application architecture
- **Hilt** — Dependency injection
- **Supabase** — Backend infrastructure
- **PostgreSQL** — Database
- **Supabase Auth** — Authentication
- **Row Level Security (RLS)** — Database security
- **Gradle** — Build system

---

## 🏗️ Project Structure

```text
app/src/main/java/com/nctb/learn/
│
├── MainActivity.kt
├── ShikkhaApp.kt
│
├── core/
│   ├── di/
│   ├── network/
│   ├── data/
│   └── i18n/
│
├── feature/
│   ├── session/
│   ├── auth/
│   ├── home/
│   ├── curriculum/
│   ├── mcq/
│   ├── exam/
│   ├── mistakes/
│   ├── cq/
│   ├── profile/
│   ├── social/
│   ├── battle/
│   ├── notifications/
│   ├── settings/
│   └── admin/
│
└── ui/
    ├── theme/
    └── components/
```

### Supabase Structure

```text
supabase/
├── schema.sql
├── admin.sql
├── stats.sql
├── leaderboard.sql
├── foundation.sql
├── friends.sql
└── chat.sql
```

---

## 🔐 Security

Security is handled primarily through Supabase and PostgreSQL.

- Server-side permission verification
- Admin role verification
- Row Level Security (RLS)
- Server-side exam scoring
- Server-side practice answer verification
- Server-side XP management
- Protected user account status
- Controlled administrative operations

The Android application uses a Supabase publishable key. Never include a Supabase `service_role` key in the Android application or public repository.

---

## ⚙️ Configuration

Create a `local.properties` file in the root directory.

```properties
SUPABASE_URL=https://your-project.supabase.co
SUPABASE_KEY=your_supabase_publishable_key
```

Replace the example values with your own Supabase project credentials.

**Important:** Never commit private credentials, personal access tokens, or service-role keys to GitHub.

---

## 💻 Build Instructions

### Requirements

- Android Studio
- Android SDK
- JDK 21
- Gradle

### Build Debug APK

Run the following command from the project directory:

**Windows:**
```bash
gradlew.bat :app:assembleDebug
```

**Linux / macOS:**
```bash
./gradlew :app:assembleDebug
```

### APK Location

After a successful build:

```text
app/build/outputs/apk/debug/app-debug.apk
```

### Install Using ADB

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## 🗄️ Database

Shikkha uses Supabase PostgreSQL as its backend.

The database includes:

- User profiles and roles
- Account approval system
- Curriculum and question management
- Examination records
- XP ledger
- Leaderboard
- Notifications
- Friendships and blocking
- Chat infrastructure
- Administrative audit logs

Database setup scripts are available inside the `supabase/` directory.

---

## 📋 Development Roadmap

| Release | Planned Features |
|---|---|
| Current Release | Core learning, authentication, admin panel, social features |
| Next Release | Push notifications |
| Future Release | Live 1v1 Battle System |
| Future Release | Video Lessons |
| Future Release | Premium Membership |

---

## ⚠️ Known Issues

- Some inner screens still use inline English strings.
- Visual testing of the redesigned interface and Bangla text wrapping is still required.
- Practice question retrieval needs a security improvement to ensure correct answers are never exposed before submission.

---

## 🤝 Development

Contributions and improvements are welcome.

When modifying the project:

1. Follow the existing MVVM architecture.
2. Maintain server-side security.
3. Never expose private backend credentials.
4. Test changes before releasing.
5. Keep project documentation updated.

---

## 📖 About

**Shikkha (শিক্ষা)** is built to make learning more interactive, accessible, and engaging for NCTB students in Bangladesh.

**Learn. Practice. Improve. Succeed.**
