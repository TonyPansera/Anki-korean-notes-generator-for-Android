# CLAUDE.md

Android app (Kotlin, Jetpack Compose, MVVM) that generates Anki notes for vocabulary words via the OpenAI API and pushes them to AnkiDroid through its AddContentApi.

## Commands

```
./gradlew assembleDebug        # build APK
./gradlew testDebugUnitTest    # pure-JVM unit tests (prompt builder, payload parsing, field mapping)
```

There is no DI framework: `MainActivity` wires everything manually, and `MediaGenerationWorker` re-constructs its dependencies from `applicationContext`.

## Architecture and data flow

```
MainScreen / SettingsScreen (Compose)
  → MainViewModel / SettingsViewModel
    → FlashcardGenerator (domain)         one chat call → CardPayload → one addNote per meaning
        → OpenAIService (Retrofit)        chat completions + TTS; created via OpenAI.createService()
        → AnkiRepository                  AddContentApi + content-provider queries to AnkiDroid
    → MediaGenerationWorker (WorkManager) fills audio + SVG image in the background, per note
```

## Key invariants

- **Canonical keys vs. field mapping.** The AI always returns the canonical JSON keys of `CardContent` (`word`, `translation`, `definition`, `examples`, `notes`, `etymology`, `idioms`, `image_prompt`). User-facing Anki field names are applied only at the Anki read/write boundary via `FieldMapper` (`buildFieldValues` / `cardFromFieldValues`) using `AppSettings.fieldMapping`. Never put Anki field names in prompts or payload classes.
- **`CardContent` must keep all-default constructor parameters** — Gson only preserves the `""` defaults for missing JSON keys when a no-arg constructor exists.
- **Duplicate detection is first-field-based.** `AnkiRepository.findNoteByWord` uses AnkiDroid's first-field checksum, so the WORD role must map to the note type's first field (the settings UI warns about this).
- **`MediaGenerationWorker` is idempotent.** It re-reads the note and only generates what is missing (empty sound field → TTS all example sentences all-or-nothing; empty image field + non-empty imagePrompt → inline SVG). It is enqueued as unique work `media_<noteId>` with a network constraint; retry/backoff handles connection loss, capped at 5 attempts. It is enqueued even for already-existing notes to repair media lost to crashes.
- **API key** lives only in `SecurityManager` (EncryptedSharedPreferences). Never place it in WorkManager input data (persisted unencrypted).
- **`WordTracker`** appends the word before generation and removes it after at least one note was created; leftovers surface as the retry banner on launch.
- **Examples/audio format**: examples are `|`-separated; after audio generation the field is rewritten to `sentence;;audiofile` pairs and the sound field gets matching `[sound:...]` tags. Idioms are `idiom;;explanation` pairs, `|`-separated. The card templates in Anki rely on these separators.

## Testing approach

Pure logic (prompt building, JSON parsing, field mapping) lives in Android-free files (`domain/PromptBuilder.kt`, `domain/FieldMapper.kt`, `data/remote/CardContent.kt`) and is unit-tested on the JVM under `app/src/test/`. Anki/OpenAI/WorkManager glue is verified on-device: generate a multi-meaning word (배), check field remapping in settings, and do the airplane-mode drill (card appears without audio, audio arrives when network returns).
