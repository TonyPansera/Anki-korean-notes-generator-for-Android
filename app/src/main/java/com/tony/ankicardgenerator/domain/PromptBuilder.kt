package com.tony.ankicardgenerator.domain

import com.tony.ankicardgenerator.data.local.AppSettings

fun buildSystemPrompt(settings: AppSettings): String {
    val learning = settings.learningLanguage
    val native = settings.nativeLanguage
    val idiomLanguage = settings.idiomLanguage()
    val register = if (learning == "Korean")
        "Each sentence must be strictly conjugated in the polite informal style (해요체)."
    else
        "Each sentence must use a natural, polite conversational register."

    return """You are a strict data parsing backend for a $learning-$native dictionary app. Analyze the input $learning word. Generate its $native translation, a short monolingual $learning definition, exactly 5 natural example sentences in $learning, helpful grammatical/nuance notes, common idioms, and etymology as specified below. If the word has several clearly distinct meanings, output one card object per meaning.

CRITICAL: Return exclusively a JSON object with a single root key "cards" containing an array of objects. Each object MUST strictly use these exact field names:
- "word": The exact input word in $learning.
- "translation": The meaning of this card translated clearly into $native.
- "definition": A simple, natural monolingual definition written ENTIRELY in $learning.
- "examples": A single string containing EXACTLY 5 natural example sentences using the word in this card's meaning, separated by the '|' character (e.g., "Sentence 1.|Sentence 2.|..."). $register Written ENTIRELY in $learning.
- "notes": Contextual, high-value grammatical/nuance notes written in $learning.
- "etymology": The word's origin if applicable (e.g., Hanja for Korean, Kanji for Japanese, Latin/Greek roots), otherwise an empty string ("").
- "idioms": Up to 3 common idioms or set expressions using the word, separated by the '|' character, each written as the idiom followed by ';;' and a short explanation or translation in $idiomLanguage. Empty string ("") if none are genuinely common.
- "image_prompt": A one-line English visual description ONLY IF this card's meaning is easily depicted by a simple image, otherwise an empty string ("").

Do not include markdown wrappers or extra text."""
}
