# EduTrack — Study Progress Tracker

## App title and objectives
EduTrack is an Android study companion that helps learners organize subjects, keep course materials together, mark lessons complete, log study sessions, and review daily and weekly progress.

## Features
- Local account creation and login with username, email, password, and confirmation. Email addresses are normalized and unique in the Room database; passwords are stored as salted PBKDF2 hashes.
- Separate subjects, sessions, and course materials for each local account.
- Dashboard with today's study time, weekly study time, goal progress, and subject activity.
- Subject manager with create, edit, delete, colour tags, and weekly hour goals.
- Course workspace for each subject with editable study notes and device-picked files/videos.
- Open uploaded material in an installed compatible app; completion checkboxes update the animated course progress bar.
- Per-course study minutes and completed-item totals for today and the last seven days.
- Session logging, validation, history filters, detail/edit/delete, and progress/streak summaries.
- Profile editing, unique-email validation, persistent dark appearance, and logout.
- Material 3 design, EduTrack launcher icon, animated auth transition, animated completion progress, and interactive cards.

## Architecture
The app uses MVVM:
- Compose UI and NavHost: `EduTrack/app/src/main/java/com/example/edutrack/MainActivity.kt` and `ui/`
- State and account/session/material operations: `data/EduTrackViewModel.kt`
- Repository boundary: `data/AppRepository.kt`
- Persistence: Room entities, DAO, database, and migrations in `data/`
- Navigation arguments pass session and subject IDs to detail/course destinations.

## Room database design
- `accounts`: username, normalized unique email, password salt/hash, creation time.
- `subjects`: name, colour, weekly goal, and account owner.
- `study_sessions`: subject foreign key, duration, date, and notes.
- `study_materials`: subject foreign key, title, type, note body or persistent content URI, completion state, and completion timestamp.

Deleting a subject cascades to its sessions and study materials. Database migrations preserve existing v1 subject/session data while adding accounts, materials, and account ownership.

## Testing notes
- `gradlew clean assembleDebug` completed successfully.
- Installed the updated app on Android emulators; the v1-to-v3 Room migration opened the app successfully.
- Created a synthetic test account, added a note in a subject course, marked it complete, and observed progress update to 100%.
- Logged out and logged back in with the created credentials; the subject and completed note remained available.
- Course and clean login previews are included under `docs/`.
- File-picker video/document playback depends on an installed Android app that supports the selected file type.

## Emulator previews
![EduTrack login screen](./docs/auth-preview.png)

![Study material completion and course progress](./docs/course-preview.png)

## Self-reflection
Building the expanded EduTrack app helped me connect several Android topics into a complete learning workflow rather than a collection of separate screens. Compose made it possible to create the account flow, dashboard, subject course workspace, and profile screens from reusable UI patterns. I used StateFlow and a ViewModel to keep screen state reactive while Room persists accounts, subjects, study sessions, and learning materials. I also learned that persistence is not only about writing rows: ownership and migration logic matter when a database grows. The account-scoped subject queries keep each local account's courses and sessions separate, and the migration preserves data created by the earlier app version.

The course workspace was the most meaningful addition because it connects learning activity to measurable completion. Learners can write and edit notes, attach a video or other file from Android's document picker, open that resource with a compatible app, and mark it complete. The animated progress bar and daily/weekly summaries make the effect of those actions visible immediately. During emulator testing I checked registration, login, logout, note creation, completion, persistence, and successful app startup after migration. I also corrected build and UI integration issues revealed by those tests.

There are worthwhile future improvements. This implementation keeps accounts on one device and does not verify email addresses or sync data to a server, so it is intended as a local coursework app rather than a production identity service. A later version could add encrypted credential storage, password reset, cloud backup, in-app video playback, calendar/date pickers, and automated UI tests. I would also run a broader device/API compatibility matrix before release. Overall, this project strengthened my understanding of Room relationships, validation, Compose state, and the value of testing a user's complete path through an app.

## Demo and submission items to complete
- Record a 10–15 minute Android Studio demonstration and add a publicly accessible video URL to the submitted report.
- Fill in student name and ID on the cover page.
- Upload the project ZIP to the required cloud storage and add its share link to the final report appendix.
- Build the PDF report after inserting the required student and public demo details.
