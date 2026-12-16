package io.github.roggzuay.ondalune.data.look

import io.github.roggzuay.ondalune.data.model.Choice
import org.json.JSONArray
import org.json.JSONObject

/** How a value is checked, written to JSON, and described in the theme schema. */
interface OptionType<T : Any> {
    /** Null when [value] isn't allowed, with the reason at its path in [errors]. */
    fun read(value: Any?, path: String, errors: MutableList<LookError>): T?
    fun write(value: T): Any
    fun schema(): JSONObject
}

object FlagType : OptionType<Boolean> {
    override fun read(value: Any?, path: String, errors: MutableList<LookError>) =
        value as? Boolean ?: errors.refuse(path, "Expected true or false")
    override fun write(value: Boolean): Any = value
    override fun schema() = JSONObject().put("type", "boolean")
}

class WholeType(private val range: IntRange) : OptionType<Int> {
    override fun read(value: Any?, path: String, errors: MutableList<LookError>): Int? {
        val number = (value as? Number)?.toDouble()
        return number?.takeIf { it.isFinite() && it == kotlin.math.floor(it) && it >= range.first && it <= range.last }?.toInt()
            ?: errors.refuse(path, "Expected a whole number from ${range.first} to ${range.last}")
    }
    override fun write(value: Int): Any = value
    override fun schema() = JSONObject().put("type", "integer").put("minimum", range.first).put("maximum", range.last)
}

class ChoiceType<E : Choice>(val entries: List<E>) : OptionType<E> {
    override fun read(value: Any?, path: String, errors: MutableList<LookError>): E? =
        entries.firstOrNull { it.key == value } ?: errors.refuse(path, "Unknown option")
    override fun write(value: E): Any = value.key
    override fun schema() = JSONObject().put("enum", JSONArray(entries.map { it.key }))
}

/** An ordered pick from [entries], each at most once, with at least one of [needs] when that isn't empty. */
class OrderType<E : Choice>(val entries: List<E>, val count: IntRange, val needs: List<E> = emptyList()) : OptionType<List<E>> {
    override fun read(value: Any?, path: String, errors: MutableList<LookError>): List<E>? {
        if (value !is JSONArray || value.length() !in count) return errors.refuse(path, "Choose ${count.first}–${count.last}")
        val picked = (0 until value.length()).mapNotNull { i ->
            entries.firstOrNull { it.key == value.opt(i) } ?: errors.refuse("$path[$i]", "Unknown option")
        }
        return when {
            picked.size != value.length() -> null
            picked.distinct().size != picked.size -> errors.refuse(path, "Each can be used once")
            needs.isNotEmpty() && picked.none { it in needs } -> errors.refuse(path, "Needs ${needs.joinToString(", ", limit = 4) { it.label }}")
            else -> picked
        }
    }
    override fun write(value: List<E>): Any = JSONArray(value.map { it.key })
    override fun schema(): JSONObject = JSONObject().put("type", "array").put("minItems", count.first).put("maxItems", count.last)
        .put("uniqueItems", true).put("items", JSONObject().put("enum", JSONArray(entries.map { it.key })))
        .apply { if (needs.isNotEmpty()) put("contains", JSONObject().put("enum", JSONArray(needs.map { it.key }))) }
}

/** An object per key of [names], each with the fields of [group]. */
class MapType<K : Any, G : Any>(private val names: Map<K, String>, private val group: OptionGroup<G>, private val default: (K) -> G) : OptionType<Map<K, G>> {
    override fun read(value: Any?, path: String, errors: MutableList<LookError>): Map<K, G>? {
        if (value !is JSONObject) return errors.refuse(path, "Expected an object")
        val before = errors.size
        val read = value.keys().asSequence().toList().mapNotNull { name ->
            val key = names.entries.firstOrNull { it.value == name }?.key ?: return@mapNotNull errors.refuse("$path.$name", "Unknown field")
            val child = value.opt(name) as? JSONObject ?: return@mapNotNull errors.refuse("$path.$name", "Expected an object")
            key to group.patch(child, "$path.$name", errors).applyTo(group, default(key))
        }.toMap()
        return read.takeIf { errors.size == before }
    }
    override fun write(value: Map<K, G>): Any = JSONObject().apply {
        value.forEach { (key, child) -> put(names.getValue(key), group.capture(child).toJson(group)) }
    }
    override fun schema() = JSONObject().put("type", "object").put("additionalProperties", false)
        .put("properties", JSONObject().apply { names.values.forEach { put(it, group.schema()) } })
}

private fun <T> MutableList<LookError>.refuse(path: String, message: String): T? { add(LookError(path, message)); return null }

class OptionField<G : Any, T : Any>(val name: String, val type: OptionType<T>, val get: (G) -> T, val set: (G, T) -> G) {
    internal fun readInto(json: JSONObject, path: String, errors: MutableList<LookError>): Any? = type.read(json.opt(name), path, errors)
    internal fun jsonIn(group: G): Any = type.write(get(group))
    @Suppress("UNCHECKED_CAST") internal fun put(group: G, value: Any): G = set(group, value as T)
    @Suppress("UNCHECKED_CAST") internal fun json(value: Any): Any = type.write(value as T)
}

/** Some of a group's options. What is absent stays as the person had it. */
data class OptionPatch(val values: Map<String, Any> = emptyMap()) {
    val isEmpty get() = values.isEmpty()

    fun <G : Any> applyTo(group: OptionGroup<G>, current: G): G =
        group.fields.fold(current) { next, field -> values[field.name]?.let { field.put(next, it) } ?: next }

    fun <G : Any> toJson(group: OptionGroup<G>): JSONObject = JSONObject().also { json ->
        group.fields.forEach { field -> values[field.name]?.let { json.put(field.name, field.json(it)) } }
    }
}

/** One page's options in one table: saving, theme files and the schema all read it. */
class OptionGroup<G : Any>(val key: String, val default: G, val fields: List<OptionField<G, *>>) {
    /** For our own saved settings: a value that can't be read leaves that one option at its default. */
    fun read(json: JSONObject?): G {
        if (json == null) return default
        return fields.fold(default) { next, field ->
            if (!json.has(field.name)) next
            else runCatching { field.readInto(json, field.name, mutableListOf())?.let { field.put(next, it) } }.getOrNull() ?: next
        }
    }

    /** For files from elsewhere: every problem is reported at its path. */
    fun patch(json: JSONObject, path: String, errors: MutableList<LookError>): OptionPatch {
        val values = linkedMapOf<String, Any>()
        for (name in json.keys()) {
            val field = fields.firstOrNull { it.name == name }
            if (field == null) errors += LookError("$path.$name", "Unknown field")
            else field.readInto(json, "$path.$name", errors)?.let { values[name] = it }
        }
        return OptionPatch(values)
    }

    fun capture(value: G): OptionPatch = OptionPatch(fields.associate { it.name to (it.get(value) as Any) })

    /** Only what differs from the default, so a later change to a default reaches people who never touched it. */
    fun changes(value: G): JSONObject = JSONObject().also { json ->
        fields.forEach { field -> if (field.get(value) != field.get(default)) json.put(field.name, field.jsonIn(value)) }
    }

    fun schemaFields(): Map<String, JSONObject> = fields.associate { it.name to it.type.schema() }

    fun schema(): JSONObject = JSONObject().put("type", "object").put("additionalProperties", false)
        .put("properties", JSONObject().apply { schemaFields().forEach { (name, schema) -> put(name, schema) } })
}
