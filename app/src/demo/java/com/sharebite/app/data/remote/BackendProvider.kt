package com.sharebite.app.data.remote

import android.content.Context
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.logging.LogLevel
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.*
import io.ktor.http.content.OutgoingContent
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.*
import java.io.File
import android.util.AtomicFile
import java.time.LocalDate
import java.time.Instant
import java.util.UUID
import com.sharebite.app.util.PasswordUtils

/** Demo-only transport. It never opens a socket or contacts Supabase. */
object BackendProvider {
    const val url = "http://offline.sharebite.invalid"
    const val publishableKey = "offline-demo-not-a-real-key"
    lateinit var store: OfflineStore
        private set
    private val mutex = Mutex()

    fun initialize(context: Context) {
        if (!::store.isInitialized) store = OfflineStore(File(context.filesDir, "offline-demo.json"))
    }

    suspend fun resetDemoData() = mutex.withLock { store.reset() }
    suspend fun reloadDemoData() = mutex.withLock { store.reload() }

    fun createClient() = createSupabaseClient(url, publishableKey) {
        useHTTPS = false
        defaultLogLevel = LogLevel.NONE
        httpEngine = MockEngine { request ->
            mutex.withLock {
                try {
                    val table = request.url.encodedPath.substringAfter("/rest/v1/", "")
                    require(table.isNotBlank() && !table.contains('/')) { "Unsupported offline operation" }
                    val body = (request.body as? OutgoingContent.ByteArrayContent)?.bytes()?.decodeToString().orEmpty()
                    val result = store.request(table, request.method.value, request.url.parameters, body)
                    val accept = request.headers[HttpHeaders.Accept].orEmpty()
                    val content = if (accept.contains("vnd.pgrst.object")) result.firstOrNull() ?: JsonNull else result
                    respond(content.toString(), HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
                } catch (error: Exception) {
                    respond(buildJsonObject {
                        put("code", "DEMO_VALIDATION")
                        put("message", error.message ?: "Offline operation failed")
                        put("details", JsonNull)
                        put("hint", JsonNull)
                    }.toString(), HttpStatusCode.BadRequest, headersOf(HttpHeaders.ContentType, "application/json"))
                }
            }
        }
        install(Postgrest)
        install(Storage)
    }
}

class OfflineStore(private val file: File) {
    private val tables = linkedMapOf<String, MutableList<JsonObject>>()
    private val allowed = setOf("users", "food_listings", "reservations", "charity_requests", "user_addresses", "dismissed_notifications")
    init { if (file.exists()) reload() else reset() }

    fun reload() {
        val root = Json.parseToJsonElement(AtomicFile(file).openRead().use { it.readBytes().decodeToString() }).jsonObject
        require(root["version"]?.jsonPrimitive?.int == 1) { "Unsupported demo data version" }
        val saved = root.getValue("tables").jsonObject
        tables.clear()
        allowed.forEach { name -> tables[name] = saved.getValue(name).jsonArray.map { it.jsonObject }.toMutableList() }
    }

    fun reset() {
        tables.clear()
        allowed.forEach { tables[it] = mutableListOf() }
        // Precomputed hash of the public sample password DemoPass123!, avoiding startup work.
        val hash = "\$2a\$12\$QWGxrojfupFEsM4DWt25c.i989V7bcUma.OzcjqJXD6Gd0kj3fL4O"
        for (role in listOf("merchant", "user", "charity")) {
            tables.getValue("users").add(buildJsonObject {
                put("id", "$role-demo")
                put("name", "Demo ${role.replaceFirstChar { it.uppercase() }}")
                put("email", "$role@sharebite.demo")
                put("password_hash", hash)
                put("role", role)
                put("phone", "0123456789")
                put("address", "Demo Pickup Point, Kuala Lumpur")
                put("created_at", Instant.now().toString())
            })
        }
        listOf("Demo Bread", "Demo Rice Meals", "Demo Fruit Box").forEachIndexed { index, name ->
            tables.getValue("food_listings").add(buildJsonObject {
                put("id", index + 1)
                put("merchant_id", "merchant-demo")
                put("merchant_name", "Demo Merchant")
                put("food_name", name)
                put("category", listOf("Bakery", "Prepared Meals", "Fruits")[index])
                put("description", "Sample food for the offline demonstration. No real donation is made.")
                put("total_quantity", 20)
                put("remaining_quantity", 20)
                put("unit", "portions")
                put("pickup_date", LocalDate.now().plusDays(1).toString())
                put("pickup_time", "18:00:00")
                put("deadline", LocalDate.now().plusDays(1).toString() + " 20:00:00")
                put("address", "Demo Pickup Point, Kuala Lumpur")
                put("latitude", 3.139)
                put("longitude", 101.6869)
                put("dietary_type", "Regular")
                put("status", "available")
                put("created_at", Instant.now().toString())
            })
        }
        save()
    }

    private fun save() {
        val root = buildJsonObject {
            put("version", 1)
            put("tables", JsonObject(tables.mapValues { JsonArray(it.value.toList()) }))
        }
        val atomic = AtomicFile(file)
        val stream = atomic.startWrite()
        try { stream.write(root.toString().encodeToByteArray()); atomic.finishWrite(stream) }
        catch (error: Exception) { atomic.failWrite(stream); throw error }
    }

    fun request(table: String, method: String, parameters: Parameters, body: String): JsonArray {
        require(table in allowed) { "Unknown demo table: $table" }
        val rows = tables.getValue(table)
        fun matches(row: JsonObject): Boolean = parameters.entries().all { (key, values) ->
            if (key in setOf("select", "columns", "order", "limit", "offset", "on_conflict")) true
            else values.all { condition ->
                val value = condition.substringAfter('.')
                val actual = row[key]?.takeUnless { it is JsonNull }?.jsonPrimitive?.content
                when (condition.substringBefore('.')) {
                    "eq" -> actual == value
                    "neq" -> actual != value
                    "is" -> if (value == "null") actual == null else actual == value
                    else -> error("Unsupported demo filter")
                }
            }
        }
        val selected = rows.filter(::matches)
        val result: List<JsonObject> = when (method) {
            "GET" -> {
                val order = parameters["order"].orEmpty().split('.')
                var result = if (order.first().isNotBlank()) selected.sortedBy { it[order.first()]?.jsonPrimitive?.content.orEmpty() } else selected
                if (order.getOrNull(1) == "desc") result = result.reversed()
                result.drop(parameters["offset"]?.toIntOrNull() ?: 0).take(parameters["limit"]?.toIntOrNull() ?: Int.MAX_VALUE)
            }
            "POST" -> {
                val parsed = Json.parseToJsonElement(body)
                val input = if (parsed is JsonArray) parsed.map { it.jsonObject } else listOf(parsed.jsonObject)
                val newRows = input.map { value ->
                    val map = value.toMutableMap()
                    if (table == "users") {
                        val email = map["email"]?.jsonPrimitive?.content.orEmpty()
                        require(rows.none { it["email"]?.jsonPrimitive?.content.equals(email, ignoreCase = true) }) { "This email is already registered" }
                        map["id"] = JsonPrimitive(UUID.randomUUID().toString())
                    } else {
                        map["id"] = JsonPrimitive((rows.maxOfOrNull { it["id"]?.jsonPrimitive?.longOrNull ?: 0 } ?: 0) + 1)
                    }
                    map.putIfAbsent("created_at", JsonPrimitive(Instant.now().toString()))
                    if (table == "users") {
                        map.putIfAbsent("phone", JsonPrimitive("")); map.putIfAbsent("address", JsonPrimitive(""))
                    }
                    if (table == "food_listings") {
                        map.putIfAbsent("total_quantity", JsonPrimitive(10))
                        map.putIfAbsent("remaining_quantity", map.getValue("total_quantity"))
                        map.putIfAbsent("status", JsonPrimitive("available"))
                        map.putIfAbsent("merchant_name", JsonPrimitive("Demo Merchant"))
                    }
                    if (table == "reservations" || table == "charity_requests") {
                        map.putIfAbsent("status", JsonPrimitive("Pending"))
                    }
                    JsonObject(map)
                }
                rows.addAll(newRows)
                save()
                newRows
            }
            "PATCH" -> {
                val changes = Json.parseToJsonElement(body).jsonObject
                val changed = selected.map { JsonObject(it.toMutableMap().apply { putAll(changes) }) }
                selected.zip(changed).forEach { (old, new) -> rows[rows.indexOf(old)] = new }
                save()
                changed
            }
            "DELETE" -> {
                if (table == "food_listings") {
                    require(selected.none { listing ->
                        listOf("reservations", "charity_requests").any { name -> tables.getValue(name).any { it["listing_id"]?.jsonPrimitive?.content == listing["id"]?.jsonPrimitive?.content } }
                    }) { "Keep donation listings that have reservation or request history" }
                }
                rows.removeAll(selected.toSet()); save(); selected
            }
            else -> error("Unsupported offline method: $method")
        }
        return JsonArray(result)
    }
}
