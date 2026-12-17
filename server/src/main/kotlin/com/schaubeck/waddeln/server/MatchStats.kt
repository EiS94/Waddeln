package com.schaubeck.waddeln.server

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.slf4j.LoggerFactory
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId

/** Totals over all matches ever played: the lines of the [MatchFile] plus those recorded since. */
class MatchStats(private val zone: ZoneId = ZoneId.systemDefault()) : MatchLog {
    private val endDays = mutableListOf<LocalDate>()
    var finished = 0
        private set
    var minutes = 0
        private set

    /** The latest match as in the file, and when it ended. */
    var last: JsonObject? = null
        private set
    var lastEnd: OffsetDateTime? = null
        private set

    /** The humans of the latest match in seat order, without bots. */
    val lastPlayers: List<String>?
        get() = last?.getValue("seats")?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull }

    val total: Int get() = endDays.size

    fun endedOn(day: LocalDate): Int = endDays.count { it == day }

    override fun record(match: MatchRecord) = add(match.toJson(zone))

    /** Reads the matches played before this start; unreadable lines are skipped. */
    fun load(file: Path) {
        if (!Files.exists(file)) return
        Files.readAllLines(file).filter { it.isNotBlank() }.forEach { line ->
            runCatching { add(line) }.onFailure { log.warn("Skipping unreadable match '{}': {}", line, it.toString()) }
        }
    }

    private fun add(line: String) {
        val match = Json.parseToJsonElement(line).jsonObject
        val end = LocalDateTime.parse(match.getValue("end").jsonPrimitive.content, MatchRecord.TIME)
        val played = match.getValue("minutes").jsonPrimitive.int
        val complete = match.getValue("finished").jsonPrimitive.boolean
        endDays += end.toLocalDate()
        minutes += played
        if (complete) finished++
        last = match
        lastEnd = end.atZone(zone).toOffsetDateTime()
    }

    private companion object {
        val log = LoggerFactory.getLogger(MatchStats::class.java)
    }
}
