package com.schaubeck.waddeln.server

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import org.eclipse.paho.client.mqttv3.MqttClient
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.MqttException
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import org.slf4j.LoggerFactory
import java.time.LocalDate
import kotlin.time.Duration.Companion.seconds

/** What is going on right now; [activeMatches] are those with at least one human connected. */
data class LiveCounts(val connections: Int, val players: Int, val rooms: Int, val activeMatches: Int)

/** The MQTT messages from which Home Assistant creates the device "Waddeln-Server" and its sensors by itself. */
object HomeAssistant {
    const val DISCOVERY_TOPIC = "homeassistant/device/waddeln_server/config"
    const val STATE_TOPIC = "waddeln-server/state"
    const val AVAILABILITY_TOPIC = "waddeln-server/availability"

    fun discovery(): String = buildJsonObject {
        putJsonObject("dev") {
            putJsonArray("ids") { add("waddeln_server") }
            put("name", "Waddeln-Server")
            put("mf", "Eigenbau")
            put("mdl", "Spieleserver")
        }
        putJsonObject("o") { put("name", "waddeln-server") }
        putJsonObject("cmps") {
            sensor("players", "Spieler online", "mdi:account-group", "Spieler", "measurement")
            sensor("active_matches", "Laufende Partien", "mdi:cards-playing", "Partien", "measurement")
            sensor("rooms", "Offene Räume", "mdi:door-open", "Räume", "measurement")
            sensor("connections", "Verbindungen", "mdi:lan-connect", "Verbindungen", "measurement") {
                put("entity_category", "diagnostic")
            }
            sensor("matches_today", "Partien heute", "mdi:calendar-today", "Partien", "total_increasing")
            sensor("matches_total", "Partien gesamt", "mdi:counter", "Partien", "total_increasing")
            sensor("matches_finished", "Fertig gespielte Partien", "mdi:trophy", "Partien", "total_increasing")
            sensor("minutes_total", "Spielzeit gesamt", "mdi:timer-outline", "min", "total_increasing") {
                put("device_class", "duration")
            }
            sensor("last_match", "Letzte Partie", "mdi:history") {
                put("device_class", "timestamp")
                put("json_attributes_topic", STATE_TOPIC)
                put("json_attributes_template", "{{ value_json.last_match_details | tojson }}")
            }
            sensor("last_match_players", "Spieler der letzten Partie", "mdi:account-multiple")
        }
        put("state_topic", STATE_TOPIC)
        put("availability_topic", AVAILABILITY_TOPIC)
        put("qos", 1)
    }.toString()

    fun state(live: LiveCounts, matches: MatchStats, today: LocalDate): String = buildJsonObject {
        put("players", live.players)
        put("active_matches", live.activeMatches)
        put("rooms", live.rooms)
        put("connections", live.connections)
        put("matches_today", matches.endedOn(today))
        put("matches_total", matches.total)
        put("matches_finished", matches.finished)
        put("minutes_total", matches.minutes)
        put("last_match", matches.lastEnd?.toString())
        put("last_match_players", matches.lastPlayers?.joinToString())
        put("last_match_details", matches.last ?: JsonObject(emptyMap()))
    }.toString()

    /** [key] is the field of the state message and part of the entity id. */
    private fun JsonObjectBuilder.sensor(
        key: String,
        name: String,
        icon: String,
        unit: String? = null,
        stateClass: String? = null,
        more: JsonObjectBuilder.() -> Unit = {},
    ) = putJsonObject(key) {
        put("p", "sensor")
        put("name", name)
        put("unique_id", "waddeln_server_$key")
        put("default_entity_id", "sensor.waddeln_server_$key")
        put("value_template", "{{ value_json.$key }}")
        put("icon", icon)
        if (unit != null) put("unit_of_measurement", unit)
        if (stateClass != null) put("state_class", stateClass)
        more()
    }
}

/**
 * Keeps the statistics on the MQTT broker at [url] up to date. The game never depends on it: without a
 * broker the server runs on and tries again. If the server dies, the broker marks it as offline.
 */
class MqttStats(private val url: String, private val state: suspend () -> String) {
    private val client = MqttClient(url, "waddeln-server", MemoryPersistence()).apply { timeToWait = 10_000 }
    private val options = MqttConnectOptions().apply {
        connectionTimeout = 10
        setWill(HomeAssistant.AVAILABILITY_TOPIC, "offline".toByteArray(), 1, true)
    }

    fun start(scope: CoroutineScope): Job = scope.launch(Dispatchers.IO) {
        var published: String? = null
        var failing = false
        while (true) {
            try {
                if (!client.isConnected) {
                    published = null
                    client.connect(options)
                    publish(HomeAssistant.DISCOVERY_TOPIC, HomeAssistant.discovery())
                    publish(HomeAssistant.AVAILABILITY_TOPIC, "online")
                    log.info("Statistics are sent to {}", url)
                    failing = false
                }
                val current = state()
                if (current != published) {
                    publish(HomeAssistant.STATE_TOPIC, current)
                    published = current
                }
            } catch (e: MqttException) {
                if (!failing) log.warn("No statistics to {}, trying again: {}", url, e.toString())
                failing = true
            }
            delay(if (failing) RETRY else INTERVAL)
        }
    }

    /** Retained, so Home Assistant knows everything again after its own restart. */
    private fun publish(topic: String, payload: String) = client.publish(topic, payload.toByteArray(), 1, true)

    private companion object {
        val log = LoggerFactory.getLogger(MqttStats::class.java)
        val INTERVAL = 5.seconds
        val RETRY = 30.seconds
    }
}
