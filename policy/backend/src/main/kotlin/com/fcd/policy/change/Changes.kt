package com.fcd.policy.change

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.node.ArrayNode
import com.fasterxml.jackson.databind.node.JsonNodeFactory
import com.fasterxml.jackson.databind.node.ObjectNode
import com.fasterxml.jackson.databind.node.TextNode
import com.fcd.policy.basis.Basis
import com.fcd.policy.basis.Doc
import com.fcd.policy.basis.Kind
import com.fcd.policy.basis.newSpec

enum class Op(
    val wire: String,
) {
    ADD("add"),
    UPDATE("update"),
    DELETE("delete"),
    RENAME("rename"),
}

data class Operation(
    val op: Op,
    val kind: Kind,
    val name: String,
    val newName: String? = null,
    val title: String? = null,
    val spec: ObjectNode? = null,
)

data class ChangeSet(
    val baseVersion: String,
    val operations: List<Operation>,
)

/** A change that cannot be applied (422): unknown object, name taken, or still referred to. */
class ChangeError(
    message: String,
) : Exception(message)

private val NAME = Regex("^[a-z0-9]+(-[a-z0-9]+)*$")

/** Where a kind is referred to: kind of the referring document and its field (a name or a list of names). */
private val REFERENCES: Map<Kind, List<Pair<Kind, String>>> =
    mapOf(
        Kind.Perspective to listOf(Kind.Policy to "perspectives"),
        Kind.Principle to listOf(Kind.Policy to "principles", Kind.Principle to "partOf"),
        Kind.Policy to listOf(Kind.QualityGate to "policies", Kind.Step to "policy", Kind.Explanation to "policy"),
        Kind.QualityGate to listOf(Kind.Step to "gate"),
        Kind.Step to
            listOf(Kind.Pipeline to "steps", Kind.Pipeline to "backlog", Kind.QualityGate to "beforeSteps", Kind.Step to "after"),
    )

/** Applies a ChangeSet in memory (S1). The check decides afterwards whether it may be saved (S3). */
object Changes {
    fun apply(
        basis: Basis,
        changes: ChangeSet,
    ): Basis = changes.operations.fold(basis) { b, op -> apply(b, op) }

    private fun apply(
        basis: Basis,
        op: Operation,
    ): Basis {
        if (!NAME.matches(op.name)) throw ChangeError("naam '${op.name}' is geen kebab-case")
        val existing = basis.find(op.kind, op.name)
        return when (op.op) {
            Op.ADD -> {
                if (existing != null) throw ChangeError("${op.kind.name} '${op.name}' bestaat al")
                val spec = clean(op.spec ?: newSpec())
                Basis(basis.docs + Doc(op.kind, op.name, op.title?.ifBlank { null }, spec))
            }

            Op.UPDATE -> {
                existing ?: throw ChangeError("${op.kind.name} '${op.name}' bestaat niet")
                val updated =
                    existing.copyWith(
                        title = if (op.title != null) op.title.ifBlank { null } else existing.title,
                        spec = op.spec?.let { clean(it) } ?: existing.spec.deepCopy(),
                    )
                Basis(basis.docs.map { if (it === existing) updated else it })
            }

            Op.DELETE -> {
                existing ?: throw ChangeError("${op.kind.name} '${op.name}' bestaat niet")
                val users = referrers(basis, op.kind, op.name)
                if (users.isNotEmpty()) {
                    throw ChangeError("${op.kind.name} '${op.name}' wordt nog gebruikt door ${users.joinToString()}")
                }
                Basis(basis.docs.filterNot { it === existing })
            }

            Op.RENAME -> {
                existing ?: throw ChangeError("${op.kind.name} '${op.name}' bestaat niet")
                val newName = op.newName ?: throw ChangeError("rename zonder newName")
                if (!NAME.matches(newName)) throw ChangeError("naam '$newName' is geen kebab-case")
                if (basis.find(op.kind, newName) != null) throw ChangeError("${op.kind.name} '$newName' bestaat al")
                rename(basis, existing, newName)
            }
        }
    }

    /** Derived fields are never taken from a request (they are computed). */
    private fun clean(spec: ObjectNode): ObjectNode = spec.deepCopy().also { it.remove("afterSteps") }

    fun referrers(
        basis: Basis,
        kind: Kind,
        name: String,
    ): List<String> {
        val subject = "${kind.name}/$name"
        val byField =
            REFERENCES[kind].orEmpty().flatMap { (k, field) ->
                basis.of(k).filter { refers(it.spec.get(field), name) }.map { it.key }
            }
        val bySubject = basis.of(Kind.Explanation).filter { it.text("subject") == subject }.map { it.key }
        return (byField + bySubject).distinct()
    }

    private fun refers(
        node: JsonNode?,
        name: String,
    ): Boolean =
        when {
            node == null -> false
            node.isArray -> node.any { it.asText() == name }
            else -> node.asText() == name
        }

    private fun rename(
        basis: Basis,
        target: Doc,
        newName: String,
    ): Basis {
        val fields = REFERENCES[target.kind].orEmpty()
        val oldSubject = "${target.kind.name}/${target.name}"
        val newSubject = "${target.kind.name}/$newName"
        val docs =
            basis.docs.map { doc ->
                var d = if (doc === target) doc.copyWith(name = newName) else doc
                fields.filter { it.first == d.kind }.forEach { (_, field) ->
                    val value = d.spec.get(field) ?: return@forEach
                    val spec = d.spec.deepCopy()
                    spec.set<JsonNode>(field, replace(value, target.name, newName))
                    d = d.copyWith(spec = spec)
                }
                if (d.kind == Kind.Explanation && d.text("subject") == oldSubject) {
                    val spec = d.spec.deepCopy()
                    spec.put("subject", newSubject)
                    d = d.copyWith(spec = spec)
                }
                d
            }
        return Basis(docs)
    }

    private fun replace(
        node: JsonNode,
        old: String,
        new: String,
    ): JsonNode =
        if (node.isArray) {
            val out: ArrayNode = JsonNodeFactory.instance.arrayNode()
            node.forEach { out.add(if (it.asText() == old) new else it.asText()) }
            out
        } else if (node.asText() == old) {
            TextNode(new)
        } else {
            node
        }
}
