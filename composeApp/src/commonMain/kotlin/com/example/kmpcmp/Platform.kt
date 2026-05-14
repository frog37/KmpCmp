package com.example.kmpcmp

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform