package com.boardverse.app.utils

import com.boardverse.app.domain.model.LudoGameState
import com.boardverse.app.domain.model.PlayerStanding
import com.boardverse.app.domain.model.SnakesGameState
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object StateSerializer {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val ludoAdapter = moshi.adapter(LudoGameState::class.java)
    private val snakesAdapter = moshi.adapter(SnakesGameState::class.java)
    private val standingsType = Types.newParameterizedType(List::class.java, PlayerStanding::class.java)
    private val standingsAdapter = moshi.adapter<List<PlayerStanding>>(standingsType)

    fun encodeLudo(state: LudoGameState): String = ludoAdapter.toJson(state)
    fun decodeLudo(json: String): LudoGameState? = runCatching { ludoAdapter.fromJson(json) }.getOrNull()

    fun encodeSnakes(state: SnakesGameState): String = snakesAdapter.toJson(state)
    fun decodeSnakes(json: String): SnakesGameState? = runCatching { snakesAdapter.fromJson(json) }.getOrNull()

    fun encodeStandings(standings: List<PlayerStanding>): String = standingsAdapter.toJson(standings)
    fun decodeStandings(json: String): List<PlayerStanding> =
        runCatching { standingsAdapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())
}

fun formatDuration(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    val mins = safe / 60
    val secs = safe % 60
    return "%02d:%02d".format(mins, secs)
}
