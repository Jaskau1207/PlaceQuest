# PlaceQuest

An Android app (Kotlin + Jetpack Compose) for campus placement preparation. It covers the five subjects
interviewers ask about most: **DSA, Computer Networks, OOPs, Operating Systems and DBMS**.
Every topic has a short introduction, key points, a quick-facts table, a code or query example,
a quiz and flashcards. Everything works offline and progress is saved on the device.

## Features
- 27 topics and 135 questions across 5 subjects (subject filter chips on Home and Cheat sheet)
- Topic intro before every quiz: overview, key points, quick facts, example
- Quiz: shuffled questions and options, instant feedback with explanations, mistakes review, confetti on a pass
- **Mock interview:** 15 questions, 3 from each subject, 45 s per question, with a per-subject score breakdown
- **Daily challenge:** 5 questions, 20 s each, picked from the questions you get wrong most often
- 50/50 lifeline, haptic feedback, XP, levels and ranks, study streak and 10 achievements
- Cheat sheet: searchable quick facts for every subject and a Big-O growth chart
- Profile: level, per-subject progress and accuracy, topics to revise next, daily reminder, reset

## Stack
Compose + Material 3, Navigation Compose, ViewModel + StateFlow, Room (KSP), WorkManager. No third-party UI libraries.

## Run it
1. Open the folder in Android Studio (Ladybug or newer) with JDK 17.
2. Let Gradle sync, then run on a device or emulator (Android 8.0 / API 26+).

## Add content
Edit `app/src/main/assets/topics.json`. Each topic has a `subject` (`DSA`, `CN`, `OOP`, `OS` or `DBMS`).
Content is re-imported on every launch and progress is kept. Question IDs are `<topicId>_<index>`, so
append new questions at the end of a topic rather than reordering. To add a subject, add an entry to
`Subjects` in `ui/Components.kt`.

The database is at version 3 with destructive migration, so updating from an older build resets saved progress.

## Structure
```
data/   Room entities, DAO, repository, JSON seeding, streak, XP and badge logic, reminders
ui/     Screens (Home, Intro, Quiz, Flashcards, Cheat sheet, Profile), ViewModels, navigation, components
```
