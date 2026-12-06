package com.mustafaberkeeker.sinefil

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object GNewsClient {
    private const val BASE_URL =
        "https://gnews.io/api/v4/"

    val api: GNewsApiService by lazy {

        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(
                GsonConverterFactory.create()
            )
            .build()
            .create(GNewsApiService::class.java)
    }
}
