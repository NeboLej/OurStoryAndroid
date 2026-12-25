package com.nebo.ourstory.Models

import java.time.Instant
import java.util.UUID

data class User(
    val id: UUID = UUID.randomUUID(),
    val name: String,
    val color: String
)

data class Friend(
    val id: UUID = UUID.randomUUID(),
    val name: String,
    val color: String,
    val user: User? = null,
    val lastSyncDate: Instant? = null,
    val isHidden: Boolean = false
) {
    companion object {
        val ourStory = Friend(
            id = UUID.fromString("00000000-0000-0000-0000-4F5552535459"),
            name = "Our Story 🦖",
            color = "B6D6BF",
            isHidden = true
        )
    }
}
