package com.mustafaberkeeker.sinefil

import com.google.gson.annotations.SerializedName

data class TmdbMovie(

    val id: Int,

    val title: String,

    @SerializedName("original_title")
    val originalTitle: String?,

    val overview: String?,

    @SerializedName("poster_path")
    val posterPath: String?,

    @SerializedName("backdrop_path")
    val backdropPath: String?,

    @SerializedName("vote_average")
    val voteAverage: Double,

    @SerializedName("vote_count")
    val voteCount: Int,

    @SerializedName("release_date")
    val releaseDate: String?,

    @SerializedName("genre_ids")
    val genreIds: List<Int>?

)


