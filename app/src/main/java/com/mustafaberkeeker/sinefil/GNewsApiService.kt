package com.mustafaberkeeker.sinefil

import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

interface GNewsApiService {

    @GET("search")
    fun getCinemaNews(
        @Header("X-Api-Key") apiKey: String,
        @Query("q") query: String = "sinema OR film",
        @Query("lang") language: String = "tr",
        @Query("max") max: Int = 10
    ): Call<GNewsResponse>
}
