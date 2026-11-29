package com.fcd.policy.basis

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.node.ObjectNode
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory
import com.fasterxml.jackson.dataformat.yaml.YAMLGenerator
import com.fasterxml.jackson.dataformat.yaml.YAMLMapper

/** A document that cannot be part of the basis: no known kind or no name. The check reports it (rule: yaml). */
data class Unreadable(
    val index: Int,
    val message: String,
)

data class Parsed(
    val basis: Basis,
    val unreadable: List<Unreadable>,
)

class YamlError(
    message: String,
) : Exception(message)

/** Reads and writes the basis: several YAML documents in one file. */
object BasisYaml {
    const val HEADER =
        "# De basis van FCD: perspectieven, principles, policies, quality gates en stappen.\n" +
            "# Geschreven door FCD-policy; wijzig via FCD-policy. Schema: contracts/fcd.schema.json.\n" +
            "# afterSteps bij een quality gate is afgeleid (uit de stappen en hun volgorde).\n"

    private val mapper: YAMLMapper =
        YAMLMapper(
            YAMLFactory
                .builder()
                .enable(YAMLGenerator.Feature.MINIMIZE_QUOTES)
                .enable(YAMLGenerator.Feature.INDENT_ARRAYS_WITH_INDICATOR)
                .disable(YAMLGenerator.Feature.SPLIT_LINES)
                .build(),
        )

    fun parse(text: String): Parsed {
        val nodes =
            try {
                mapper
                    .readerFor(JsonNode::class.java)
                    .readValues<JsonNode>(text)
                    .readAll()
            } catch (e: Exception) {
                throw YamlError("Het bestand is geen geldige YAML: ${e.message?.lineSequence()?.firstOrNull()}")
            }
        val docs = mutableListOf<Doc>()
        val unreadable = mutableListOf<Unreadable>()
        nodes.filterNot { it == null || it.isNull || it.isMissingNode }.forEachIndexed { i, node ->
            val kind = Kind.of(node.path("kind").asText(null))
            val name = node.path("metadata").path("name").asText("")
            when {
                !node.isObject -> {
                    unreadable += Unreadable(i + 1, "document ${i + 1} is geen object")
                }

                kind == null -> {
                    unreadable += Unreadable(i + 1, "document ${i + 1}: onbekend kind '${node.path("kind").asText("")}'")
                }

                name.isBlank() -> {
                    unreadable += Unreadable(i + 1, "document ${i + 1} (${kind.name}): metadata.name ontbreekt")
                }

                else -> {
                    val spec = node.get("spec") as? ObjectNode ?: newSpec()
                    val title = node.path("metadata").get("title")?.asText()
                    docs += Doc(kind, name, title, spec.deepCopy(), node)
                }
            }
        }
        return Parsed(Basis(docs), unreadable)
    }

    fun write(basis: Basis): String {
        val out = StringBuilder(HEADER)
        basis.sorted().docs.forEach { out.append(mapper.writeValueAsString(it.toNode())) }
        return out.toString()
    }

    /** The node of a document as it is written, for the schema check of a preview. */
    fun written(doc: Doc): JsonNode = mapper.readTree(mapper.writeValueAsString(doc.toNode()))
}
