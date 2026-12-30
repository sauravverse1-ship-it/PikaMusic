package com.music.spine

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

object ModuleIndex {
    private val excludedCategories = setOf("category:artworks", "category:testing")
    private val listSerializer = ListSerializer(SpineModule.serializer())

    /** Parses modules from every category key except artwork and testing lists. */
    fun parseModules(json: Json, body: String): List<SpineModule> {
        val trimmed = body.trim()
        if (!trimmed.startsWith("{")) return emptyList()
        val obj = runCatching { json.decodeFromString(JsonObject.serializer(), trimmed) }
            .getOrNull() ?: return emptyList()
        return obj.entries
            .filter { it.key.startsWith("category:") && it.key !in excludedCategories }
            .flatMap { (_, value) ->
                runCatching { json.decodeFromJsonElement(listSerializer, value) }.getOrElse { emptyList() }
            }
            .filter { it.id.isNotBlank() && it.download.isNotBlank() }
            .map { if (it.name.isBlank()) it.copy(name = it.id) else it }
            .distinctBy { it.id }
    }
}
