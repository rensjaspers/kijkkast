package nl.rensjaspers.kijkkast.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json

class StoredPreference<T : Any>(
    private val key: String,
    private val serializer: KSerializer<T>,
    private val createDefault: () -> T,
    private val repair: (T) -> T,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private var unreadable: String? = null
    private var savedRevision = 0
    var revision = 0
        private set
    var value: T? = null
        private set
    val hasUnsavedChanges: Boolean get() = revision != savedRevision

    fun accept(stored: Map<String, String?>, revisionAtRequest: Int) {
        if (!hasUnsavedChanges && revision == revisionAtRequest) {
            value = decode(stored[key])
        }
    }

    fun change(change: (T) -> T) {
        value = value?.let(change) ?: return
        revision++
    }

    fun encode(): Map<String, String> {
        val current = value ?: return emptyMap()
        val backup = unreadable?.let { mapOf("$key-unreadable" to it) }.orEmpty()
        return backup + (key to json.encodeToString(serializer, current))
    }

    fun confirmSaved(revisionAtRequest: Int) {
        savedRevision = revisionAtRequest
        unreadable = null
    }

    fun clear() {
        value = null
        unreadable = null
        revision++
        savedRevision = revision
    }

    private fun decode(stored: String?): T {
        unreadable = null
        if (stored == null) {
            return createDefault()
        }
        try {
            return repairStored(json.decodeFromString(serializer, stored), stored)
        } catch (_: IllegalArgumentException) {
            unreadable = stored
            return createDefault()
        }
    }

    private fun repairStored(decoded: T, stored: String): T {
        val repaired = repair(decoded)
        if (repaired != decoded) {
            unreadable = stored
        }
        return repaired
    }
}
