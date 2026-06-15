package com.dictoverlay.app.api

import retrofit2.http.GET
import retrofit2.http.Path

interface DictionaryApi {
    @GET("api/v2/entries/{lang}/{word}")
    suspend fun getDefinition(
        @Path("lang") lang: String,
        @Path("word") word: String
    ): List<DictionaryEntry>
}
