package nl.rensjaspers.kijkkast.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json

interface PreferenceRules<T> {
    fun createDefault(): T
    fun repair(stored: T): T
    fun merge(local: T, base: T, remote: T): T
}

class PreferenceUpdate<T>(val revision: Int, val local: T, val merged: T, val values: Map<String, String>)

class StoredPreference<T : Any>(private val key: String, private val serializer: KSerializer<T>, private val rules: PreferenceRules<T>) {
    private val json = Json { ignoreUnknownKeys = true }
    private var unreadable: String? = null
    private var savedRevision = 0
    private var base: T? = null
    var revision = 0
        private set
    var value: T? = null
        private set
    val hasUnsavedChanges: Boolean get() = revision != savedRevision

    fun accept(stored: Map<String, String?>, revisionAtRequest: Int) {
        if (!hasUnsavedChanges && revision == revisionAtRequest) {
            value = load(stored[key])
            base = value
        }
    }

    fun change(change: (T) -> T) {
        value = value?.let(change) ?: return
        revision++
    }

    fun prepareUpdate(stored: Map<String, String?>): PreferenceUpdate<T>? {
        val local = value ?: return null
        val remote = stored[key]?.let(::decode)
        val merged = rules.merge(local, base ?: local, remote ?: base ?: local)
        val backup = unreadable?.let { mapOf("$key-unreadable" to it) }.orEmpty()
        return PreferenceUpdate(revision, local, merged, backup + (key to json.encodeToString(serializer, merged)))
    }

    fun confirm(update: PreferenceUpdate<T>) {
        val current = value ?: return
        value = rules.merge(current, update.local, update.merged)
        base = update.merged
        savedRevision = update.revision
        unreadable = null
    }

    fun clear() {
        value = null
        base = null
        unreadable = null
        revision++
        savedRevision = revision
    }

    private fun load(stored: String?): T {
        unreadable = null
        if (stored == null) {
            return rules.createDefault()
        }
        val decoded = decode(stored)
        if (decoded == null || json.decodeFromString(serializer, stored) != decoded) {
            unreadable = stored
        }
        return decoded ?: rules.createDefault()
    }

    private fun decode(stored: String): T? {
        try {
            return rules.repair(json.decodeFromString(serializer, stored))
        } catch (_: IllegalArgumentException) {
            return null
        }
    }
}
