package com.jesstoselli.ohuhuconverter

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform