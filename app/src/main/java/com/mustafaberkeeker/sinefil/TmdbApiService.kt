package com.mustafaberkeeker.sinefil

import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

interface TmdbApiService {

    // Popüler filmler
    @GET("movie/popular")
    fun getPopularMovies(
        @Header("Authorization") authorization: String,
        @Query("language") language: String = "tr-TR",
        @Query("page") page: Int = 1
    ): Call<TmdbMovieResponse>


    // Vizyondaki filmler
    @GET("movie/now_playing")
    fun getNowPlayingMovies(
        @Header("Authorization") authorization: String,
        @Query("language") language: String = "tr-TR",
        @Query("page") page: Int = 1,
        @Query("region") region: String = "TR"
    ): Call<TmdbMovieResponse>


    // En yüksek puanlı filmler
    @GET("movie/top_rated")
    fun getTopRatedMovies(
        @Header("Authorization") authorization: String,
        @Query("language") language: String = "tr-TR",
        @Query("page") page: Int = 1
    ): Call<TmdbMovieResponse>


    // Film arama
    @GET("search/movie")
    fun searchMovies(
        @Header("Authorization") authorization: String,
        @Query("query") query: String,
        @Query("language") language: String = "tr-TR",
        @Query("page") page: Int = 1,
        @Query("include_adult") includeAdult: Boolean = false
    ): Call<TmdbMovieResponse>
}
