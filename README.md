# Anki Korean Flashcard Generator 🇰🇷📇

An intelligent Android application designed for Korean language learners. This app automates the creation of high-quality Anki flashcards by combining the power of OpenAI's GPT models with the AnkiDroid API.

## ✨ Features

- **Smart Search**: Enter a Korean word (Hangeul), and the app first checks if a card already exists in your AnkiDroid database.
- **AI Generation**: If the card is missing, OpenAI generates a complete study payload including:
    - French Translation (Traduction)
    - Korean Definition (Definition_kr)
    - 5 Polite Informal Example Sentences (Separated by `|`)
    - Grammatical & Nuance Notes
    - Hanja (if applicable)
- **Direct Anki Sync**: Automatically pushes new cards to AnkiDroid into the `korean_vocab` deck using the `Vocab_new_cards` note type.
- **Secure**: Your OpenAI API Key is stored using Android's `EncryptedSharedPreferences`.
- **Responsive UI**: Optimized for split-screen/multi-window mode, perfect for studying while using other apps.

## 🚀 Getting Started

### Prerequisites
1.  **AnkiDroid**: You must have [AnkiDroid](https://play.google.com/store/apps/details?id=com.ichi2.anki) installed on your device.
2.  **API Key**: An active OpenAI API Key.

### Installation
1.  Clone this repository.
2.  Open the project in Android Studio.
3.  Build and install the APK on your device.

### Setup
1.  **AnkiDroid Settings**: Go to `AnkiDroid > Settings > Advanced > Third-party API` and ensure it is enabled.
2.  **Permissions**: Grant the app permission to read/write to the AnkiDroid database when prompted.
3.  **API Key**: Enter your OpenAI API Key in the onboarding dialog when you first launch the app.

## 🛠 Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose
- **Architecture**: MVVM (Clean Architecture)
- **Networking**: Retrofit 2 & OkHttp
- **Security**: Android Security Crypto library (`EncryptedSharedPreferences`)
- **External API**: AnkiDroid AddContentApi

## 📂 Configuration
The app expects the following structure in AnkiDroid:
- **Deck Name**: `korean_vocab`
- **Note Type**: `Vocab_new_cards`
- **Fields**: `Hangeul`, `Traduction`, `Image`, `Definition_kr`, `example_korean`, `notes`, `Hanja`, `sound`.

## 📝 License
This project is licensed under the MIT License - see the LICENSE file for details.
