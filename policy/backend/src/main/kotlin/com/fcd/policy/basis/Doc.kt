package com.fcd.policy.basis

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.node.JsonNodeFactory
import com.fasterxml.jackson.databind.node.ObjectNode

/** The kinds of the basis, in the order they are written (ERD "Policies, principles en perspectieven"). */
enum class Kind {
    Perspective,
    Principle,
    Policy,
    QualityGate,
    Pipeline,
    Step,
    Explanation,
    ;

    companion object {
        fun of(text: String?): Kind? = entries.firstOrNull { it.name == text }
    }
}

/** The fields of each kind in the order they are written, so a diff stays small. Unknown fields go last. */
val FIELD_ORDER: Map<Kind, List<String>> =
    mapOf(
        Kind.Perspective to listOf("description", "placeholder"),
        Kind.Principle to listOf("statement", "partOf", "open"),
        Kind.Policy to
            listOf("principles", "perspectives", "decisions", "environment", "subProduct", "wayOfWorking", "thresholds", "open"),
        Kind.QualityGate to listOf("policies", "beforeSteps", "approver", "afterSteps"),
        Kind.Pipeline to listOf("steps", "backlog"),
        Kind.Step to listOf("level", "policy", "gate", "status", "after"),
        Kind.Explanation to listOf("policy", "type", "rule", "subject", "reason", "approver", "approved", "until"),
    )

/** Fields that stay in the file even when empty (required by the schema; the check reports them). */
val REQUIRED_LISTS: Map<Kind, Set<String>> =
    mapOf(Kind.QualityGate to setOf("policies"), Kind.Pipeline to setOf("steps"), Kind.Policy to setOf("principles", "perspectives"))

const val API_VERSION = "fcd/v0"

/** One YAML document of the basis. [raw] is the document as read, for the schema check. */
data class Doc(
    val kind: Kind,
    val name: String,
    val title: String?,
    val spec: ObjectNode,
    val raw: JsonNode? = null,
) {
    val key: String get() = "${kind.name}/$name"

    fun text(field: String): String? =
        spec
            .get(field)
            ?.takeIf { it.isValueNode && !it.isNull }
            ?.asText()
            ?.takeIf { it.isNotEmpty() }

    fun list(field: String): List<String> =
        spec.get(field)?.takeIf { it.isArray }?.mapNotNull { n -> n.takeIf { it.isValueNode }?.asText() } ?: emptyList()

    fun bool(field: String): Boolean = spec.get(field)?.asBoolean(false) ?: false

    fun copyWith(
        title: String? = this.title,
        spec: ObjectNode = this.spec.deepCopy(),
        name: String = this.name,
    ): Doc = Doc(kind, name, title, spec, null)

    /** The document as it is written: apiVersion, kind, metadata, spec, in a fixed order. */
    fun toNode(): ObjectNode {
        val f = JsonNodeFactory.instance
        val node = f.objectNode()
        node.put("apiVersion", API_VERSION)
        node.put("kind", kind.name)
        val metadata = node.putObject("metadata")
        metadata.put("name", name)
        if (!title.isNullOrBlank()) metadata.put("title", title)
        val ordered = f.objectNode()
        val order = FIELD_ORDER.getValue(kind)
        val keep = REQUIRED_LISTS[kind].orEmpty()
        (order + spec.fieldNames().asSequence().filterNot { it in order }).forEach { field ->
            val value = spec.get(field) ?: return@forEach
            if (isEmpty(value) && field !in keep) return@forEach
            ordered.set<JsonNode>(field, value)
        }
        if (!ordered.isEmpty) node.set<JsonNode>("spec", ordered)
        return node
    }

    private fun isEmpty(value: JsonNode): Boolean =
        value.isNull || (value.isTextual && value.asText().isEmpty()) || (value.isContainerNode && value.isEmpty)
}

fun newSpec(): ObjectNode = JsonNodeFactory.instance.objectNode()

/** The whole basis: all documents, in the order they are written. */
data class Basis(
    val docs: List<Doc>,
) {
    fun of(kind: Kind): List<Doc> = docs.filter { it.kind == kind }

    fun find(
        kind: Kind,
        name: String?,
    ): Doc? = docs.firstOrNull { it.kind == kind && it.name == name }

    fun names(kind: Kind): Set<String> = of(kind).map { it.name }.toSet()

    val pipeline: Doc? get() = of(Kind.Pipeline).firstOrNull()

    /** Sorted by kind (the fixed order); within a kind the order stays as it is. */
    fun sorted(): Basis = Basis(docs.sortedBy { it.kind.ordinal })
}
