# EduTrack architecture and flows

This guide describes the app as implemented in the repository. The system is a single-process Android application with local persistence; it does not depend on a web API or remote database.

## Architecture at a glance

```mermaid
flowchart TD
    User[Student]
    UI[Compose screens and Navigation Compose]
    VM[EduTrackViewModel]
    Repo[AppRepository]
    DAO[AppDao]
    DB[(Room database: edutrack.db)]
    Prefs[(SharedPreferences)]
    Picker[Android document picker]
    Viewer[Compatible external viewer or player]

    User --> UI
    UI --> VM
    VM --> Repo
    Repo --> DAO
    DAO --> DB
    VM --> Prefs
    UI --> Picker
    Picker --> UI
    UI --> Viewer
```

### Responsibilities

| Layer | Responsibility | Main files |
| --- | --- | --- |
| Presentation | Compose UI, validation feedback, state collection, and navigation | `MainActivity.kt`, `ui/AuthScreen.kt`, `ui/AccountScreen.kt`, `ui/CourseScreen.kt` |
| ViewModel | Authentication state, account-scoped `StateFlow`s, and user actions | `data/EduTrackViewModel.kt` |
| Repository | Small boundary around DAO operations | `data/AppRepository.kt` |
| Persistence | Entities, queries, foreign keys, and schema upgrades | `data/Account.kt`, `data/Subject.kt`, `data/StudySession.kt`, `data/StudyMaterial.kt`, `data/AppDao.kt`, `data/AppDatabase.kt` |
| Platform integration | Saved appearance/login identifiers, Android document selection, and external file opening | `MainActivity.kt`, `data/EduTrackViewModel.kt`, `ui/CourseScreen.kt` |

The UI observes `StateFlow` values from the ViewModel and collects Room `Flow`s. Mutations are launched in coroutines; account initialization and credential verification use the IO dispatcher.

## Application and navigation flow

`MainActivity` reads the saved appearance preference and installs the Compose theme. `EduTrackApp` waits for the ViewModel's persisted account lookup to finish before displaying either the authentication UI or the authenticated navigation graph.

```mermaid
flowchart TD
    Start[Launch MainActivity] --> Restore[Read saved account ID]
    Restore --> Exists{Saved account is valid?}
    Exists -- No --> Auth[Login or create account]
    Exists -- Yes --> Home[Authenticated navigation]
    Auth --> Register[Validate and create local account]
    Auth --> Login[Verify email and password]
    Register --> Home
    Login --> Home
    Home --> Dashboard[Home dashboard]
    Home --> Subjects[Subjects]
    Home --> History[Session history and detail]
    Home --> Progress[Progress summary]
    Home --> Profile[Profile and appearance]
    Dashboard --> Course[Subject course workspace]
    Subjects --> Course
    Profile --> Logout[Clear saved account ID]
    Logout --> Auth
```

Authenticated destinations are declared in `MainActivity.kt`:

| Route | Screen and purpose |
| --- | --- |
| `home` | Today's and weekly study totals, goal progress, and subject cards |
| `history` | Study-session history |
| `subjects` | Create, edit, and delete subjects; open a course |
| `stats` | Overall and subject progress |
| `profile` | Account profile, light/dark appearance, and logout |
| `course/{id}` | A subject's notes, files, completion, and study-time summaries |
| `session/{id}` | Create or edit a study session (`0` creates a new session) |
| `detail/{id}` | Session details and edit/delete actions |

## Data model and ownership

```mermaid
erDiagram
    ACCOUNT {
        long id PK
        string username
        string email UK
        bytes passwordSalt
        bytes passwordHash
        long createdAt
    }
    SUBJECT {
        long id PK
        string name
        string colorHex
        double weeklyGoalHours
        long ownerAccountId
    }
    STUDY_SESSION {
        long id PK
        long subjectId FK
        int durationMinutes
        long dateMillis
        string notes
    }
    STUDY_MATERIAL {
        long id PK
        long subjectId FK
        string title
        string type
        string content
        string uri
        boolean completed
        long completedAtMillis
        long createdAtMillis
    }
    ACCOUNT ||--o{ SUBJECT : "owns logically"
    SUBJECT ||--o{ STUDY_SESSION : contains
    SUBJECT ||--o{ STUDY_MATERIAL : contains
```

- `accounts.email` has a unique Room index. Registration trims and lowercases email before insertion.
- `subjects.ownerAccountId` scopes subject and session queries to the signed-in local account. Legacy subjects with owner ID `0` may be claimed when an account has no subjects.
- `study_sessions.subjectId` and `study_materials.subjectId` reference subjects and cascade on subject deletion.
- Subject ownership is enforced by application queries; `ownerAccountId` is not a foreign-key relationship to `accounts`.
- Room database version 3 has explicit migrations: v1 → v2 adds accounts and study materials; v2 → v3 adds subject ownership.

## Important end-to-end flows

### Registration and login

1. The authentication screen checks username length, email shape, minimum password length, and password confirmation for account creation.
2. Registration normalizes the email, generates a random 16-byte salt, and derives a 256-bit PBKDF2-HMAC-SHA256 hash (120,000 iterations).
3. Room's unique email index rejects duplicates. On success, the account ID is persisted in app `SharedPreferences`, and the account becomes the active ViewModel state.
4. Login retrieves the matching normalized email and compares the derived password hash in constant time.
5. Logout removes the saved account ID and clears the active account state.

Credentials and data are device-local. The database is not encrypted, and the app has no email verification or remote identity provider.

### Subject, session, and progress

Subject and session queries are driven by the current account's ID. Session creation/editing writes through the ViewModel and repository to Room; the observed flows update dashboard, history, and progress screens. The dashboard compares the last seven days of session minutes with the sum of subject weekly goals.

### Course materials

- Notes are stored in the `study_materials.content` column and can be created, read, edited, completed, or removed.
- Files and videos are selected with Android's `OpenDocument` contract. EduTrack stores the content URI and requests persistable read permission so the selected resource can be reopened later.
- Opening an attachment sends an `ACTION_VIEW` intent with the appropriate read grant. A compatible external app is required; EduTrack does not decode or play the media itself.
- Course completion is the number of completed materials divided by the total material count. Completion timestamps drive the course's today/weekly completed-item counts.
- Course study-time totals come from the subject's study sessions; material completion and time spent are separate measures.

## Build and verification

Build from the repository root with JDK 17 and Android SDK Platform 35:

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat test
```

The app's minimum supported Android version is API 26. The debug APK is emitted under `app/build/outputs/apk/debug/`. Emulator validation should cover registration, duplicate-email handling, login/logout, subject CRUD, note/file workflows, completion, session CRUD, and upgrade from the earlier Room schema.

## Design boundaries and future work

The architecture is deliberately local-first and keeps the UI independent from Room by routing operations through a ViewModel and repository. For a production release, consider authenticated cloud sync, stronger protection for local database data, password reset and email verification, automated UI/database migration tests, and an in-app media experience. These are not part of the current implementation.
