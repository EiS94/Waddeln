package com.schaubeck.waddeln.server

import com.schaubeck.waddeln.protocol.BotStrength
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.nio.file.Files
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HomeAssistantTest {
    private val zone = ZoneId.of("Europe/Berlin")
    private val live = LiveCounts(connections = 3, players = 2, rooms = 1, activeMatches = 1)

    private fun match(day: Int, minutes: Int, winner: Int?): MatchRecord {
        val end = ZonedDateTime.of(2026, 12, day, 21, 0, 0, 0, zone).toInstant().toEpochMilli()
        return MatchRecord("AB3CD", end - minutes * 60_000L, end, 4, listOf(15, 9), winner, listOf("Eike", null, "Gin", null), BotStrength.HARD)
    }

    private fun state(stats: MatchStats, day: Int) =
        Json.parseToJsonElement(HomeAssistant.state(live, stats, LocalDate.of(2026, 12, day))).jsonObject

    @Test
    fun `totals continue from the file of earlier runs`() {
        val file = Files.createTempFile("matches", ".jsonl")
        Files.writeString(file, match(9, 20, 0).toJson(zone) + "\nbroken\n" + match(10, 5, null).toJson(zone) + "\n")
        val stats = MatchStats(zone).apply { load(file) }
        Files.delete(file)
        stats.record(match(10, 30, 1))

        val state = state(stats, 10)
        fun value(key: String) = state.getValue(key).jsonPrimitive.content
        assertEquals("3", value("matches_total"))
        assertEquals("2", value("matches_finished"))
        assertEquals("2", value("matches_today"))
        assertEquals("55", value("minutes_total"))
        assertEquals("2026-12-10T21:00+01:00", value("last_match"))
        assertEquals("Eike, Gin", value("last_match_players"))
        assertEquals("1", state.getValue("last_match_details").jsonObject.getValue("winner").jsonPrimitive.content)
        assertEquals("0", state(stats, 11).getValue("matches_today").jsonPrimitive.content)
    }

    @Test
    fun `every sensor has its field in the state`() {
        val state = state(MatchStats(zone), 10)
        val sensors = Json.parseToJsonElement(HomeAssistant.discovery()).jsonObject.getValue("cmps").jsonObject
        assertTrue(sensors.isNotEmpty())
        for ((key, sensor) in sensors) {
            assertTrue(key in state, key)
            assertEquals("{{ value_json.$key }}", sensor.jsonObject.getValue("value_template").jsonPrimitive.content)
        }
        assertEquals("null", state.getValue("last_match").toString())
        assertEquals("{}", state.getValue("last_match_details").toString())
    }
}
