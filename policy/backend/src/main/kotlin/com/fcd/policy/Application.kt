package com.fcd.policy

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ObjectNode
import com.fcd.policy.basis.Kind
import com.fcd.policy.basis.YamlError
import com.fcd.policy.change.ChangeError
import com.fcd.policy.change.ChangeSet
import com.fcd.policy.change.Op
import com.fcd.policy.change.Operation
import com.fcd.policy.check.view
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.jackson.jackson
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.receiveText
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import org.slf4j.LoggerFactory
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardCopyOption

private val log = LoggerFactory.getLogger("com.fcd.policy")
private val json = ObjectMapper()

fun main(args: Array<String>) {
    // `normalize <file>`: print the basis in the form FCD-policy writes it (fixed order, derived fields).
    if (args.size == 2 && args[0] == "normalize") {
        print(PolicyService.normalize(Files.readString(Paths.get(args[1]))))
        return
    }
    val file = Paths.get(System.getenv("BASIS_PATH") ?: "/data/basis/fcd.fcd.yaml")
    seed(file, System.getenv("SEED_FROM"))
    val port = System.getenv("PORT")?.toIntOrNull() ?: 8080
    log.info("FCD-policy: basis {} (port {})", file, port)
    embeddedServer(Netty, port = port) { module(PolicyService(file)) }.start(wait = true)
}

/** Only for a test environment: a basis to start from when there is none yet (never overwrites). */
fun seed(
    file: Path,
    from: String?,
) {
    if (from.isNullOrBlank() || Files.exists(file)) return
    val source = Paths.get(from)
    if (!Files.exists(source)) return
    Files.createDirectories(file.toAbsolutePath().parent)
    Files.copy(source, file, StandardCopyOption.COPY_ATTRIBUTES)
    log.info("basis {} gevuld uit {}", file, source)
}

fun Application.module(service: PolicyService) {
    install(ContentNegotiation) { jackson() }
    install(StatusPages) {
        exception<StaleError> { call, e -> call.respond(HttpStatusCode.Conflict, problem(e.message)) }
        exception<ChangeError> { call, e -> call.respond(HttpStatusCode.UnprocessableEntity, problem(e.message)) }
        exception<CheckStops> { call, e ->
            call.respond(HttpStatusCode.UnprocessableEntity, problem(e.message) + ("findings" to e.result.view()["findings"]))
        }
        exception<YamlError> { call, e -> call.respond(HttpStatusCode.UnprocessableEntity, problem(e.message)) }
        exception<BadRequestException> { call, e -> call.respond(HttpStatusCode.BadRequest, problem(e.message)) }
        exception<Throwable> { call, e ->
            log.error("unexpected error", e)
            call.respond(HttpStatusCode.InternalServerError, problem("interne fout"))
        }
    }
    routing {
        get("/health") { call.respond(mapOf("status" to "ok")) }
        get("/v1/basis") {
            val current = service.current()
            val check = service.check(current)
            call.respond(
                mapOf(
                    "version" to current.version,
                    "docs" to
                        current.parsed.basis.docs
                            .map { docView(it.kind, it.name, it.title, it.spec) },
                    "check" to check.view(),
                ),
            )
        }
        get("/v1/basis/yaml") {
            val current = service.current()
            if (current.text == null) {
                call.respond(HttpStatusCode.NotFound, problem("er is nog geen basis"))
            } else {
                call.respondText(current.text, ContentType.parse("application/yaml"))
            }
        }
        get("/v1/check") { call.respond(service.check().view()) }
        post("/v1/preview") {
            val preview = service.preview(changeSet(call.receiveText()))
            call.respond(
                mapOf(
                    "docs" to preview.basis.docs.map { docView(it.kind, it.name, it.title, it.spec) },
                    "yaml" to preview.yaml,
                    "diff" to preview.diff,
                    "check" to preview.check.view(),
                    "canSave" to preview.canSave,
                ),
            )
        }
        post("/v1/changes") {
            val (version, check) = service.save(changeSet(call.receiveText()))
            call.respond(mapOf("version" to version, "check" to check.view()))
        }
    }
}

private fun problem(message: String?): Map<String, Any?> = mapOf("message" to (message ?: "fout"))

private fun docView(
    kind: Kind,
    name: String,
    title: String?,
    spec: ObjectNode,
): Map<String, Any?> = linkedMapOf("kind" to kind.name, "name" to name, "title" to title, "spec" to spec).filterValues { it != null }

private const val MAX_OPERATIONS = 200

/** Reads a ChangeSet strictly: anything that does not match the contract is a 400. */
fun changeSet(body: String): ChangeSet {
    val node: JsonNode =
        try {
            json.readTree(body) ?: throw BadRequestException("lege body")
        } catch (e: BadRequestException) {
            throw e
        } catch (e: Exception) {
            throw BadRequestException("body is geen JSON")
        }
    if (!node.isObject) throw BadRequestException("body is geen object")
    val base = node.get("baseVersion")
    if (base == null || !base.isTextual || base.asText().length > 64) throw BadRequestException("baseVersion ontbreekt of is geen tekst")
    val ops = node.get("operations")
    if (ops == null || !ops.isArray) throw BadRequestException("operations ontbreekt of is geen lijst")
    if (ops.size() > MAX_OPERATIONS) throw BadRequestException("te veel operations (hoogstens $MAX_OPERATIONS)")
    return ChangeSet(base.asText(), ops.map { operation(it) })
}

private val NAME = Regex("^[a-z0-9]+(-[a-z0-9]+)*$")

private fun operation(n: JsonNode): Operation {
    if (!n.isObject) throw BadRequestException("operation is geen object")

    fun text(
        field: String,
        required: Boolean,
        max: Int = 500,
    ): String? {
        val v = n.get(field)
        if (v == null || v.isNull) {
            if (required) throw BadRequestException("$field ontbreekt")
            return null
        }
        if (!v.isTextual || v.asText().length > max) throw BadRequestException("$field is geen tekst (hoogstens $max tekens)")
        return v.asText()
    }
    val op = Op.entries.firstOrNull { it.wire == text("op", true) } ?: throw BadRequestException("op is onbekend")
    val kind = Kind.of(text("kind", true)) ?: throw BadRequestException("kind is onbekend")
    val name = text("name", true, 80)!!
    if (!NAME.matches(name)) throw BadRequestException("name is geen kebab-case")
    val newName = text("newName", false, 80)
    if (newName != null && !NAME.matches(newName)) throw BadRequestException("newName is geen kebab-case")
    val spec = n.get("spec")?.takeUnless { it.isNull }
    if (spec != null && !spec.isObject) throw BadRequestException("spec is geen object")
    return Operation(op, kind, name, newName, text("title", false), spec as ObjectNode?)
}
