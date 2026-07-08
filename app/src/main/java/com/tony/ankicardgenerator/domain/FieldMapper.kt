package com.tony.ankicardgenerator.domain

import com.tony.ankicardgenerator.data.local.CardField
import com.tony.ankicardgenerator.data.remote.CardContent

/**
 * Builds the value array for AddContentApi.addNote following the note type's
 * actual field order. Fields not covered by the mapping are left empty.
 */
fun buildFieldValues(
    fieldNames: List<String>,
    mapping: Map<CardField, String>,
    card: CardContent
): Array<String> {
    val valueByFieldName = mapping.entries.associate { (role, fieldName) ->
        fieldName to card.valueFor(role)
    }
    return fieldNames.map { valueByFieldName[it] ?: "" }.toTypedArray()
}

fun cardFromFieldValues(
    fieldNames: List<String>,
    values: List<String>,
    mapping: Map<CardField, String>
): CardContent {
    val valueByFieldName = fieldNames.zip(values).toMap()
    fun value(role: CardField) = mapping[role]?.let { valueByFieldName[it] } ?: ""
    return CardContent(
        word = value(CardField.WORD),
        translation = value(CardField.TRANSLATION),
        definition = value(CardField.DEFINITION),
        examples = value(CardField.EXAMPLES),
        notes = value(CardField.NOTES),
        etymology = value(CardField.ETYMOLOGY),
        idioms = value(CardField.IDIOMS),
        image = value(CardField.IMAGE),
        sound = value(CardField.SOUND)
    )
}

private fun CardContent.valueFor(role: CardField): String = when (role) {
    CardField.WORD -> word
    CardField.TRANSLATION -> translation
    CardField.IMAGE -> image
    CardField.DEFINITION -> definition
    CardField.EXAMPLES -> examples
    CardField.NOTES -> notes
    CardField.ETYMOLOGY -> etymology
    CardField.SOUND -> sound
    CardField.IDIOMS -> idioms
}
