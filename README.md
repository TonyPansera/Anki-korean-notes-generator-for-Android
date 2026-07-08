# Anki AI Flashcard Generator 📇🤖

An intelligent Android application for language learners. Enter a word in the language you're studying and the app builds a complete, high-quality Anki note — translation, definition, example sentences with audio, idioms, and even an illustration — by combining OpenAI's GPT models with the AnkiDroid API.

Originally built for Korean 🇰🇷, now fully configurable for any language pair.

## ✨ Features

- **Smart Search**: The app first checks whether a card for the word already exists in your AnkiDroid database before spending API credits.
- **AI Generation**: If the card is missing, the AI generates a complete study payload:
    - Translation into your native language
    - Monolingual definition in the learned language
    - 5 natural example sentences (polite informal 해요체 when learning Korean), separated by `|`
    - Grammatical & nuance notes
    - Common idioms/expressions using the word, each with an explanation (language configurable)
    - Etymology (Hanja, Kanji, roots…) if applicable
- **Multiple Meanings**: If a word has several clearly distinct meanings (e.g., 배 = pear/boat/stomach), one card is created per meaning — all added automatically.
- **Audio in the Background**: Text-to-speech audio for every example sentence is generated after the card is delivered, so the UI stays fast. The work survives app kills and connection loss (WorkManager with network constraint + exponential backoff) and fills in whatever is missing when connectivity returns.
- **AI Illustrations**: When a meaning is easily picturable, the AI generates a minimalist SVG illustration in the background and stores it inline in the card's Image field.
- **Crash Recovery**: Words that never finished (crash, lost connection) are remembered; a banner on launch offers to retry or dismiss them.
- **Fully Configurable** (⚙ settings screen):
    - Learning language and native language
    - Idiom-explanation language (learned vs. native)
    - Target deck and note type — picked from live AnkiDroid lists
    - Field mapping: each card element (word, translation, image, …) maps to a field of *your* note type, with warnings for missing fields
    - OpenAI chat model: presets (`gpt-5.5`, `gpt-5.4`, `gpt-5.4-mini`) or any custom model name
- **Secure**: Your OpenAI API key is stored with Android's `EncryptedSharedPreferences` and is never placed in WorkManager's database.
- **Responsive UI**: Optimized for split-screen/multi-window mode, perfect for studying while using other apps.

## 🚀 Installation Guide

### What you need

1. **An Android phone** running Android 8.0 (Oreo) or newer.
2. **[AnkiDroid](https://play.google.com/store/apps/details?id=com.ichi2.anki)** installed on that phone (free).
3. **An OpenAI API key** with billing enabled — create one at [platform.openai.com/api-keys](https://platform.openai.com/api-keys). Generation costs a fraction of a cent per card with the default model.
4. **[Android Studio](https://developer.android.com/studio)** on your computer to build the app (it is not on the Play Store).

### Step 1 — Build and install the app

1. Clone this repository:
   ```
   git clone https://github.com/TonyPansera/Ankicardgenerator.git
   ```
2. Open the folder in Android Studio and let the Gradle sync finish (first sync downloads dependencies and can take a few minutes).
3. Enable **USB debugging** on your phone (Settings → About phone → tap "Build number" 7 times, then Settings → Developer options → USB debugging) and plug it into your computer.
4. Select your phone in Android Studio's device dropdown and press **Run ▶**. The app installs and launches.

### Step 2 — Prepare AnkiDroid

1. Open AnkiDroid at least once so its database exists.
2. Enable the API: `AnkiDroid → Settings → Advanced → Enable third-party API access` (on some versions: Settings → Advanced → API).
3. Create a **deck** for your vocabulary (or reuse one). The default the app looks for is `korean_vocab`.
4. Create a **note type** with the fields you want filled (Manage note types → Add). The default the app looks for is `Vocab_new_cards` with these fields, in this order:

   | # | Field | Filled with |
   |---|---|---|
   | 1 | `Hangeul` | the word — **must be the first field** (duplicate detection uses it) |
   | 2 | `Traduction` | translation into your language |
   | 3 | `Image` | inline SVG illustration (background) |
   | 4 | `Definition_kr` | monolingual definition |
   | 5 | `example_korean` | 5 example sentences |
   | 6 | `notes` | grammar/nuance notes |
   | 7 | `Hanja` | etymology |
   | 8 | `sound` | `[sound:...]` tags (background) |
   | 9 | `idioms` | idioms with explanations |

   You do **not** have to use these names or this exact set — any note type works. Just open the app's ⚙ settings afterwards and map each card element to your own field names. Elements you leave unmapped are skipped.
5. Design your card templates however you like. Two formatting details to know:
   - After audio generation, the examples field contains `sentence;;audiofile.mp3` pairs separated by `|`, and the sound field contains matching `[sound:...]` tags.
   - The idioms field contains `idiom;;explanation` pairs separated by `|`.

### Step 3 — First launch

1. Open the app and **grant the AnkiDroid database permission** when prompted.
2. Enter your **OpenAI API key** in the dialog.
3. Tap the **⚙ gear** and check the settings: languages, deck, note type, field mapping (any red warning means a name doesn't match your AnkiDroid setup), and the model.
4. Type a word and press **Generate**. The translation appears in seconds; audio and image arrive in the background shortly after — check the card in AnkiDroid.

### Troubleshooting

| Symptom | Fix |
|---|---|
| Deck/note-type dropdowns say "Nothing found" | AnkiDroid isn't installed, its third-party API isn't enabled, or the permission wasn't granted. Fix in AnkiDroid settings, then reopen the app. |
| "AnkiDroid rejected the new card(s)" | The deck or note type in ⚙ settings doesn't exist in AnkiDroid, or the field mapping points at fields your note type doesn't have. |
| Error mentioning the model name | The model doesn't exist on your API plan — pick a preset in ⚙ settings. |
| HTTP 401 error | Wrong or expired API key. Re-enter it (it's asked again if you clear the app's data). |
| Cards arrive without audio | Normal for a few seconds. If it persists, check your connection — generation resumes automatically when the network returns, even after closing the app. |

## 📂 Configuration

Defaults (all changeable in settings):

| Setting | Default |
|---|---|
| Learning language | Korean |
| Native language | English |
| Deck | `korean_vocab` |
| Note type | `Vocab_new_cards` |
| Chat model | `gpt-5.5` |

## 🛠 Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose (Material 3)
- **Architecture**: MVVM (Clean Architecture)
- **Background Work**: WorkManager (`CoroutineWorker`, network-constrained, exponential backoff)
- **Networking**: Retrofit 2 & OkHttp
- **Security**: Android Security Crypto library (`EncryptedSharedPreferences`)
- **External APIs**: AnkiDroid AddContentApi, OpenAI Chat Completions & Text-to-Speech

## 🧪 Tests

Pure-JVM unit tests cover the prompt builder, the AI payload parsing, and the field mapping:

```
./gradlew testDebugUnitTest
```

## 📝 License
This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.
