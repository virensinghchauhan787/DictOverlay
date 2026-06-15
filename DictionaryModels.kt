package com.dictoverlay.app.api

data class DictionaryEntry(
    val word: String?,
    val meanings: List<Meaning>?
)

data class Meaning(
    val partOfSpeech: String?,
    val definitions: List<Definition>?,
    val synonyms: List<String>?
)

data class Definition(
    val definition: String?,
    val example: String?,
    val synonyms: List<String>?
)
