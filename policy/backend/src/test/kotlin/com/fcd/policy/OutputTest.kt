package com.fcd.policy

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.dataformat.yaml.YAMLMapper
import com.fcd.policy.basis.BasisYaml
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * S4 Output: FCD-pipeline and FCD-dashboard can use the output.
 * FCD-pipeline flattens the fcd.yaml files of a showcase with yq to lines "Kind/name/path=value" (showcase_load, cfg_load) and reads
 * them with cfg, cfg_list and cfg_names; FCD-dashboard reads kind, metadata and spec (ShowcaseConfig).
 * This test reads the output the same way. The same check with the real yq image: ci/output-check.sh.
 */
class OutputTest {
    private val yaml = BasisYaml.write(Fixtures.approved())
    private val docs: List<JsonNode> = YAMLMapper().readerFor(JsonNode::class.java).readValues<JsonNode>(yaml).readAll()

    /** Same as the yq expression of cfg_load: every scalar as Kind/name/path=value. */
    private val lines: List<String> =
        docs.flatMap { d ->
            val prefix = "${d.path("kind").asText()}/${d.path("metadata").path("name").asText()}"
            buildList { leaves(d, emptyList()) { path, v -> add("$prefix/${path.joinToString("/")}=$v") } }
        }

    private fun leaves(
        n: JsonNode,
        path: List<String>,
        out: (List<String>, String) -> Unit,
    ) {
        when {
            n.isObject -> n.properties().forEach { (k, v) -> leaves(v, path + k, out) }
            n.isArray -> n.forEachIndexed { i, v -> leaves(v, path + i.toString(), out) }
            else -> out(path, n.asText())
        }
    }

    private fun cfg(
        kind: String,
        name: String,
        path: String,
    ): String? = lines.firstOrNull { it.startsWith("$kind/$name/$path=") }?.substringAfter("=")

    private fun cfgList(
        kind: String,
        name: String,
        path: String,
    ): List<String> =
        lines
            .filter { it.startsWith("$kind/$name/$path/") }
            .mapNotNull { l ->
                val rest = l.removePrefix("$kind/$name/$path/")
                val idx = rest.substringBefore("=")
                idx.toIntOrNull()?.let { it to rest.substringAfter("=") }
            }.sortedBy { it.first }
            .map { it.second }

    private fun cfgNames(kind: String): List<String> = lines.filter { it.startsWith("$kind/") }.map { it.split("/")[1] }.distinct()

    @Test
    fun `the pipeline finds its steps in order, each with a title`() {
        val pipeline = cfgNames("Pipeline").first()
        val steps = cfgList("Pipeline", pipeline, "spec/steps")
        assertEquals(13, steps.size)
        assertEquals("static-check", steps.first())
        assertEquals("release", steps.last())
        steps.forEach { assertTrue(cfg("Step", it, "metadata/title") != null, "step $it has no title") }
        assertEquals(listOf("vulnerabilities", "secrets", "configuration", "freshness"), steps.subList(5, 9))
    }

    @Test
    fun `every gate after a step can be found the way gates_after does`() {
        val steps = cfgList("Pipeline", "pipeline", "spec/steps")
        val gatesWithLastStep =
            cfgNames("QualityGate")
                .mapNotNull { g ->
                    cfgList("QualityGate", g, "spec/afterSteps").lastOrNull { it in steps }?.let { g to it }
                }.toMap()
        assertEquals(
            mapOf("code" to "contract-test", "build" to "integration-tests", "security" to "sbom-licenses", "deploy" to "end-to-end-tests"),
            gatesWithLastStep,
        )
    }

    @Test
    fun `the gate of a human comes before the first step and before releasing`() {
        assertEquals(listOf("static-check", "release"), cfgList("QualityGate", "human", "spec/beforeSteps"))
        assertEquals("product owner", cfg("QualityGate", "human", "spec/approver"))
    }

    @Test
    fun `the level of a step is what the pipeline and the dashboard know`() {
        cfgNames("Step").forEach { s -> assertTrue(cfg("Step", s, "spec/level") in setOf("container", "subProduct")) }
        assertEquals("container", cfg("Step", "unit-tests", "spec/level"))
    }

    @Test
    fun `backlog steps are listed apart, never in steps`() {
        val backlog = cfgList("Pipeline", "pipeline", "spec/backlog")
        assertEquals(listOf("eslint", "coverage", "consumer-contract-test", "dast", "performance-tests"), backlog)
        backlog.forEach { assertEquals("backlog", cfg("Step", it, "spec/status")) }
    }

    @Test
    fun `an explain goes along with the fields the pipeline reads`() {
        listOf("type", "rule", "subject", "reason", "approver", "until").forEach { f ->
            assertTrue(cfg("Explanation", "open-tdd", "spec/$f") != null, "explain without $f")
        }
        assertEquals("tdd-open", cfg("Explanation", "open-tdd", "spec/policy"))
    }

    @Test
    fun `every document has apiVersion fcd v0, a kind and a name`() {
        docs.forEach { d ->
            assertEquals("fcd/v0", d.path("apiVersion").asText())
            assertTrue(d.path("kind").asText().isNotBlank())
            assertTrue(
                d
                    .path("metadata")
                    .path("name")
                    .asText()
                    .isNotBlank(),
            )
        }
    }
}
