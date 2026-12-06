package com.mustafaberkeeker.sinefil

data class CartItem(
    val movieId: String,
    val title: String,
    val posterUrl: String,
    val price: Double,
    val stock: Int,
    val quantity: Int
)
