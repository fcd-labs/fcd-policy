package com.fcd.policy

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ArrayNode
import com.fasterxml.jackson.databind.node.ObjectNode
import com.fcd.policy.basis.BasisYaml
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ApplicationTest {
    private val json = ObjectMapper()

    private fun withBasis(
        text: String?,
        block: suspend ApplicationTestBuilder.(Path) -> Unit,
    ) {
        val dir = Files.createTempDirectory("fcd-policy-test")
        val file = dir.resolve("fcd.fcd.yaml")
        if (text != null) Files.writeString(file, text)
        testApplication {
            application { module(PolicyService(file, Fixtures.checker)) }
            block(file)
        }
    }

    private val approvedText = BasisYaml.write(Fixtures.approved())

    private suspend fun ApplicationTestBuilder.basis(): JsonNode = json.readTree(client.get("/v1/basis").bodyAsText())

    private suspend fun ApplicationTestBuilder.send(
        path: String,
        body: Any,
    ) = client.post(path) {
        contentType(ContentType.Application.Json)
        setBody(if (body is String) body else json.writeValueAsString(body))
    }

    private fun changeSet(
        version: String,
        vararg ops: Map<String, Any?>,
    ) = mapOf("baseVersion" to version, "operations" to ops.toList())

    private fun specOf(
        basis: JsonNode,
        kind: String,
        name: String,
    ): ObjectNode =
        (basis.path("docs") as ArrayNode)
            .first {
                it.path("kind").asText() == kind && it.path("name").asText() == name
            }.path("spec")
            .deepCopy()

    @Test
    fun `health`() =
        withBasis(null) {
            assertEquals(HttpStatusCode.OK, client.get("/health").status)
        }

    @Test
    fun `the basis with version and check`() =
        withBasis(Fixtures.startText) {
            val b = basis()
            assertEquals(64, b.path("version").asText().length)
            assertEquals(110, b.path("docs").size())
            assertFalse(b.path("check").path("ok").asBoolean())
        }

    @Test
    fun `S6 a preview shows the diff and changes nothing on disk`() =
        withBasis(approvedText) { file ->
            val version = basis().path("version").asText()
            val res =
                send(
                    "/v1/preview",
                    changeSet(version, mapOf("op" to "update", "kind" to "Perspective", "name" to "testing", "title" to "Testen en meten")),
                )
            assertEquals(HttpStatusCode.OK, res.status)
            val p = json.readTree(res.bodyAsText())
            val diff = p.path("diff").asText()
            assertTrue(diff.lines().any { it == "-  title: Testen" }, diff)
            assertTrue(diff.lines().any { it == "+  title: Testen en meten" }, diff)
            assertTrue(p.path("canSave").asBoolean())
            assertEquals(approvedText, Files.readString(file))
        }

    @Test
    fun `S1 a save writes the file and gives the new version`() =
        withBasis(approvedText) { file ->
            val version = basis().path("version").asText()
            val res =
                send(
                    "/v1/changes",
                    changeSet(
                        version,
                        mapOf("op" to "add", "kind" to "Perspective", "name" to "finance", "title" to "Financiën"),
                    ),
                )
            assertEquals(HttpStatusCode.OK, res.status, res.bodyAsText())
            assertTrue(Files.readString(file).contains("name: finance"))
            assertEquals(PolicyService.sha256(Files.readAllBytes(file)), json.readTree(res.bodyAsText()).path("version").asText())
        }

    @Test
    fun `S6 a save after the file changed on disk is refused`() =
        withBasis(approvedText) { file ->
            val version = basis().path("version").asText()
            Files.writeString(file, approvedText + "# met de hand\n")
            val res = send("/v1/changes", changeSet(version, mapOf("op" to "delete", "kind" to "Perspective", "name" to "ai")))
            assertEquals(HttpStatusCode.Conflict, res.status)
        }

    @Test
    fun `S3a a save that the check stops is refused, with the findings`() =
        withBasis(approvedText) { file ->
            val version = basis().path("version").asText()
            val res =
                send(
                    "/v1/changes",
                    changeSet(
                        version,
                        mapOf(
                            "op" to "add",
                            "kind" to "Policy",
                            "name" to "half",
                            "title" to "?",
                            "spec" to
                                mapOf("principles" to listOf("tdd"), "perspectives" to listOf("testing"), "open" to "nog niet ingevuld"),
                        ),
                    ),
                )
            assertEquals(HttpStatusCode.UnprocessableEntity, res.status)
            val findings = json.readTree(res.bodyAsText()).path("findings")
            assertTrue(findings.any { it.path("rule").asText() == "open" && it.path("subject").asText() == "Policy/half" })
            assertEquals(approvedText, Files.readString(file))
        }

    @Test
    fun `S3b with an approved explain the save goes on and the explain is in the file`() =
        withBasis(approvedText) { file ->
            val version = basis().path("version").asText()
            val res =
                send(
                    "/v1/changes",
                    changeSet(
                        version,
                        mapOf(
                            "op" to "add",
                            "kind" to "Policy",
                            "name" to "half",
                            "title" to "?",
                            "spec" to
                                mapOf("principles" to listOf("tdd"), "perspectives" to listOf("testing"), "open" to "nog niet ingevuld"),
                        ),
                        mapOf(
                            "op" to "add",
                            "kind" to "Explanation",
                            "name" to "open-half",
                            "spec" to
                                mapOf(
                                    "policy" to "half",
                                    "type" to "deviation",
                                    "rule" to "open",
                                    "reason" to "Volgende week",
                                    "approver" to "sim007",
                                    "approved" to "2026-11-29",
                                    "until" to "2026-12-31",
                                ),
                        ),
                    ),
                )
            assertEquals(HttpStatusCode.OK, res.status, res.bodyAsText())
            val check = json.readTree(res.bodyAsText()).path("check")
            assertTrue(
                check.path("findings").any {
                    it.path("subject").asText() == "Policy/half" &&
                        it.path("explainedBy").asText() == "open-half"
                },
            )
            assertTrue(Files.readString(file).contains("name: open-half"))
        }

    @Test
    fun `S2 a delete of something still referred to is a 422`() =
        withBasis(approvedText) {
            val version = basis().path("version").asText()
            val res = send("/v1/preview", changeSet(version, mapOf("op" to "delete", "kind" to "Perspective", "name" to "testing")))
            assertEquals(HttpStatusCode.UnprocessableEntity, res.status)
            assertTrue(res.bodyAsText().contains("Policy/unit-testing"))
        }

    @Test
    fun `S5 a fault seen later is fixed in FCD-policy and the check is green again`() {
        // The fault: step Unittests in the Bouwgate (as the pipeline would show it), written by hand in the file.
        val faulty =
            approvedText.replace(
                Regex("(name: unit-tests\\n  title: Unittests\\nspec:\\n  level: container\\n  policy: unit-testing\\n  gate: )code"),
                "$1build",
            )
        assertTrue(faulty != approvedText, "the fault was not made")
        withBasis(faulty) { file ->
            val b = basis()
            assertTrue(b.path("check").path("findings").any { it.path("rule").asText() == "step-gate" })
            val spec = specOf(b, "Step", "unit-tests").put("gate", "code")
            val res =
                send(
                    "/v1/changes",
                    changeSet(
                        b.path("version").asText(),
                        mapOf("op" to "update", "kind" to "Step", "name" to "unit-tests", "spec" to spec),
                    ),
                )
            assertEquals(HttpStatusCode.OK, res.status, res.bodyAsText())
            assertTrue(
                json
                    .readTree(res.bodyAsText())
                    .path("check")
                    .path("ok")
                    .asBoolean(),
            )
            assertEquals(approvedText, Files.readString(file))
        }
    }

    @Test
    fun `a body that is not a ChangeSet is a 400`() =
        withBasis(approvedText) {
            assertEquals(HttpStatusCode.BadRequest, send("/v1/preview", "nonsense").status)
            assertEquals(HttpStatusCode.BadRequest, send("/v1/preview", mapOf("baseVersion" to "x")).status)
            assertEquals(
                HttpStatusCode.BadRequest,
                send("/v1/preview", changeSet("x", mapOf("op" to "explode", "kind" to "Policy", "name" to "a"))).status,
            )
            assertEquals(
                HttpStatusCode.BadRequest,
                send("/v1/preview", changeSet("x", mapOf("op" to "add", "kind" to "Policy", "name" to "Not Kebab"))).status,
            )
        }

    @Test
    fun `without a file the basis is empty and a save creates it`() =
        withBasis(null) { file ->
            assertEquals(HttpStatusCode.NotFound, client.get("/v1/basis/yaml").status)
            assertEquals("", basis().path("version").asText())
            val res = send("/v1/preview", changeSet("", mapOf("op" to "add", "kind" to "Perspective", "name" to "team", "title" to "Team")))
            assertEquals(HttpStatusCode.OK, res.status)
            assertFalse(Files.exists(file))
        }
}
