package nl.rensjaspers.kijkkast.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json

interface PreferenceRules<T> {
    fun createDefault(): T
    fun repair(stored: T): T
    fun merge(local: T, base: T, remote: T): T
}

class PreferenceSnapshot<T>(val revision: Int, val local: T, val base: T)

class PreferenceUpdate<T>(val snapshot: PreferenceSnapshot<T>, val merged: T, val values: Map<String, String>)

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
        val changed = value?.let(change) ?: return
        if (changed !== value) {
            value = changed
            revision++
        }
    }

    fun captureChanges(): PreferenceSnapshot<T>? {
        val local = value?.takeIf { hasUnsavedChanges } ?: return null
        return PreferenceSnapshot(revision, local, base ?: local)
    }

    fun prepareUpdate(snapshot: PreferenceSnapshot<T>, stored: Map<String, String?>): PreferenceUpdate<T> {
        val remote = stored[key]?.let(::decode)?.let(rules::repair)
        val merged = rules.merge(snapshot.local, snapshot.base, remote ?: snapshot.base)
        val backup = unreadable?.let { mapOf("$key-unreadable" to it) }.orEmpty()
        return PreferenceUpdate(snapshot, merged, backup + (key to json.encodeToString(serializer, merged)))
    }

    fun confirm(update: PreferenceUpdate<T>) {
        val current = value ?: return
        value = rules.merge(current, update.snapshot.local, update.merged)
        base = update.merged
        savedRevision = update.snapshot.revision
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
        val repaired = decoded?.let(rules::repair)
        if (decoded == null || repaired != decoded) {
            unreadable = stored
        }
        return repaired ?: rules.createDefault()
    }

    private fun decode(stored: String): T? {
        try {
            return json.decodeFromString(serializer, stored)
        } catch (_: IllegalArgumentException) {
            return null
        }
    }
}
