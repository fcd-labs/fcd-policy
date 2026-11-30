package com.fcd.policy.check

import com.fasterxml.jackson.databind.JsonNode
import com.fcd.policy.basis.Basis
import com.fcd.policy.basis.BasisYaml
import com.fcd.policy.basis.Doc
import com.fcd.policy.basis.Kind
import com.fcd.policy.basis.Unreadable
import com.networknt.schema.Schema
import com.networknt.schema.SchemaRegistry
import com.networknt.schema.SpecificationVersion
import java.time.Clock
import java.time.LocalDate

enum class Severity(
    val wire: String,
) {
    ERROR("error"),
    WARNING("warning"),
}

/**
 * One finding of the check. [policies]: the policies an explain may name to let the check go on
 * (empty: no explain possible). An explain is only on a policy (FCD model).
 */
data class Finding(
    val rule: String,
    val subject: String,
    val message: String,
    val severity: Severity = Severity.ERROR,
    val policies: List<String> = emptyList(),
    val explainedBy: String? = null,
) {
    val explainable: Boolean get() = policies.isNotEmpty()
    val policy: String? get() = policies.firstOrNull()
    val stops: Boolean get() = severity == Severity.ERROR && explainedBy == null
}

data class CheckResult(
    val findings: List<Finding>,
) {
    /** True when nothing stops: every error is explained. */
    val ok: Boolean get() = findings.none { it.stops }
}

/** Rule names; an explain names one in `rule`. */
object Rules {
    const val YAML = "yaml"
    const val SCHEMA = "schema"
    const val UNIQUE_NAME = "unique-name"
    const val REFERENCE = "reference"
    const val STEP_GATE = "step-gate"
    const val PIPELINE_ORDER = "pipeline-order"
    const val EXPLANATION = "explanation"
    const val PRINCIPLE_POLICY = "principle-policy"
    const val POLICY_PRINCIPLE = "policy-principle"
    const val POLICY_PERSPECTIVE = "policy-perspective"
    const val OPEN = "open"
    const val GATE_POLICY = "gate-policy"
    const val PERSPECTIVE_UNUSED = "perspective-unused"
}

/** Is the basis right (juist) and complete (volledig)? Without an explain it stops; with an explain it goes on (S3). */
class Checker(
    private val clock: Clock = Clock.systemDefaultZone(),
) {
    private val schema: Schema =
        SchemaRegistry
            .withDefaultDialect(SpecificationVersion.DRAFT_2020_12)
            .getSchema(Checker::class.java.getResourceAsStream("/fcd.schema.json") ?: error("fcd.schema.json ontbreekt"))

    fun check(
        basis: Basis,
        unreadable: List<Unreadable> = emptyList(),
        rawNodes: Boolean = true,
    ): CheckResult {
        val f = mutableListOf<Finding>()
        unreadable.forEach { f += Finding(Rules.YAML, "document/${it.index}", it.message) }
        basis.docs.forEach { doc ->
            val node: JsonNode = (if (rawNodes) doc.raw else null) ?: BasisYaml.written(doc)
            schema.validate(node).forEach { e ->
                f += Finding(Rules.SCHEMA, doc.key, "${e.instanceLocation}: ${e.message}")
            }
        }
        unique(basis, f)
        references(basis, f)
        stepGate(basis, f)
        pipelineOrder(basis, f)
        complete(basis, f)
        val explained = explain(basis, f).toMutableList()
        explanations(basis, explained)
        return CheckResult(explained)
    }

    private fun unique(
        basis: Basis,
        f: MutableList<Finding>,
    ) {
        basis.docs.groupBy { it.key }.filter { it.value.size > 1 }.forEach { (key, docs) ->
            f += Finding(Rules.UNIQUE_NAME, key, "$key staat ${docs.size} keer in de basis")
        }
    }

    private fun references(
        basis: Basis,
        f: MutableList<Finding>,
    ) {
        val principles = basis.names(Kind.Principle)
        val perspectives = basis.names(Kind.Perspective)
        val policies = basis.names(Kind.Policy)
        val gates = basis.names(Kind.QualityGate)
        val steps = basis.names(Kind.Step)

        fun missing(
            doc: Doc,
            field: String,
            target: Kind,
            value: String,
            explainVia: List<String> = emptyList(),
        ) {
            f += Finding(Rules.REFERENCE, doc.key, "$field: ${target.name} '$value' bestaat niet", policies = explainVia)
        }
        basis.of(Kind.Policy).forEach { p ->
            p.list("principles").filterNot { it in principles }.forEach { missing(p, "principles", Kind.Principle, it, listOf(p.name)) }
            p
                .list(
                    "perspectives",
                ).filterNot { it in perspectives }
                .forEach { missing(p, "perspectives", Kind.Perspective, it, listOf(p.name)) }
        }
        basis.of(Kind.Principle).forEach { pr ->
            pr.list("partOf").filterNot { it in principles }.forEach { missing(pr, "partOf", Kind.Principle, it) }
        }
        partOfCycles(basis, f)
        basis.of(Kind.QualityGate).forEach { g ->
            g.list("policies").filterNot { it in policies }.forEach { missing(g, "policies", Kind.Policy, it) }
            g.list("beforeSteps").filterNot { it in steps }.forEach { missing(g, "beforeSteps", Kind.Step, it) }
        }
        basis.of(Kind.Step).forEach { s ->
            val via = listOfNotNull(s.text("policy")?.takeIf { it in policies })
            s.text("policy")?.let { if (it !in policies) missing(s, "policy", Kind.Policy, it) }
            s.text("gate")?.let { if (it !in gates) missing(s, "gate", Kind.QualityGate, it, via) }
            s.text("after")?.let { if (it !in steps) missing(s, "after", Kind.Step, it, via) }
        }
        basis.of(Kind.Pipeline).forEach { p ->
            (p.list("steps") + p.list("backlog")).filterNot { it in steps }.forEach { missing(p, "steps", Kind.Step, it) }
        }
        basis.of(Kind.Explanation).forEach { e ->
            e.text("policy")?.let { if (it !in policies) missing(e, "policy", Kind.Policy, it) }
        }
    }

    private fun partOfCycles(
        basis: Basis,
        f: MutableList<Finding>,
    ) {
        val parents = basis.of(Kind.Principle).associate { it.name to it.list("partOf") }
        parents.keys.forEach { start ->
            val seen = mutableSetOf<String>()
            var frontier = parents[start].orEmpty()
            while (frontier.isNotEmpty()) {
                if (start in frontier) {
                    f += Finding(Rules.REFERENCE, "Principle/$start", "partOf: principle '$start' is (via andere) onderdeel van zichzelf")
                    return@forEach
                }
                frontier = frontier.filter { seen.add(it) }.flatMap { parents[it].orEmpty() }
            }
        }
    }

    private fun stepGate(
        basis: Basis,
        f: MutableList<Finding>,
    ) {
        basis.of(Kind.Step).forEach { s ->
            val policy = s.text("policy") ?: return@forEach
            val gate = basis.find(Kind.QualityGate, s.text("gate")) ?: return@forEach
            if (basis.find(Kind.Policy, policy) == null) return@forEach
            if (policy !in gate.list("policies")) {
                f +=
                    Finding(
                        Rules.STEP_GATE,
                        s.key,
                        "stap '${s.name}' toetst policy '$policy', maar gate '${gate.name}' toetst die policy niet",
                        policies = listOf(policy),
                    )
            }
        }
    }

    private fun pipelineOrder(
        basis: Basis,
        f: MutableList<Finding>,
    ) {
        val pipelines = basis.of(Kind.Pipeline)
        if (pipelines.size != 1) {
            f += Finding(Rules.PIPELINE_ORDER, "Pipeline", "de basis heeft precies één Pipeline nodig (nu ${pipelines.size})")
            return
        }
        val p = pipelines.single()
        val steps = p.list("steps")
        val backlog = p.list("backlog")
        (steps + backlog).groupingBy { it }.eachCount().filter { it.value > 1 }.keys.forEach {
            f += Finding(Rules.PIPELINE_ORDER, "Step/$it", "stap '$it' staat meer dan één keer in de Pipeline")
        }
        basis.of(Kind.Step).forEach { s ->
            val isBacklog = s.text("status") == "backlog"
            when {
                s.name !in steps && s.name !in backlog -> {
                    f += Finding(Rules.PIPELINE_ORDER, s.key, "stap '${s.name}' staat niet in de Pipeline (steps of backlog)")
                }

                isBacklog && s.name in steps -> {
                    f += Finding(Rules.PIPELINE_ORDER, s.key, "stap '${s.name}' is backlog, maar staat in steps")
                }

                !isBacklog && s.name in backlog -> {
                    f += Finding(Rules.PIPELINE_ORDER, s.key, "stap '${s.name}' staat in backlog, maar heeft geen status backlog")
                }
            }
        }
    }

    private fun complete(
        basis: Basis,
        f: MutableList<Finding>,
    ) {
        val policies = basis.of(Kind.Policy)
        basis.of(Kind.Principle).forEach { pr ->
            val own = policies.filter { pr.name in it.list("principles") }.map { it.name }
            if (own.isEmpty()) {
                f +=
                    Finding(
                        Rules.PRINCIPLE_POLICY,
                        pr.key,
                        "principle '${pr.name}' heeft geen policy (volg je hem niet: een policy met een explain)",
                    )
            }
            pr.text("open")?.let { f += Finding(Rules.OPEN, pr.key, "open punt: $it", policies = own) }
        }
        policies.forEach { p ->
            if (p.list("principles").isEmpty()) {
                f +=
                    Finding(
                        Rules.POLICY_PRINCIPLE,
                        p.key,
                        "policy '${p.name}' hoort bij geen principle (het waarom)",
                        policies = listOf(p.name),
                    )
            }
            if (p.list("perspectives").isEmpty()) {
                f +=
                    Finding(
                        Rules.POLICY_PERSPECTIVE,
                        p.key,
                        "policy '${p.name}' hoort bij geen perspectief (de view)",
                        policies = listOf(p.name),
                    )
            }
            p.text("open")?.let { f += Finding(Rules.OPEN, p.key, "open punt: $it", policies = listOf(p.name)) }
        }
        basis.of(Kind.QualityGate).forEach { g ->
            if (g.list("policies").isEmpty()) f += Finding(Rules.GATE_POLICY, g.key, "gate '${g.name}' toetst geen policy")
            if (g.list("afterSteps").isEmpty() && g.list("beforeSteps").isEmpty()) {
                f += Finding(Rules.GATE_POLICY, g.key, "gate '${g.name}' heeft geen stappen en staat vóór geen stap")
            }
        }
        val used = policies.flatMap { it.list("perspectives") }.toSet()
        basis.of(Kind.Perspective).filterNot { it.bool("placeholder") || it.name in used }.forEach {
            f += Finding(Rules.PERSPECTIVE_UNUSED, it.key, "perspectief '${it.title ?: it.name}' heeft nog geen policy", Severity.WARNING)
        }
    }

    private fun valid(e: Doc): Boolean {
        val until = e.text("until")?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        return !e.text("approver").isNullOrBlank() && !e.text("approved").isNullOrBlank() && until != null &&
            !until.isBefore(LocalDate.now(clock))
    }

    /** An approved, not expired explain lets a finding go on when policy and rule match (and the subject, if given). */
    private fun explain(
        basis: Basis,
        f: List<Finding>,
    ): List<Finding> {
        val explains = basis.of(Kind.Explanation).filter { valid(it) }
        return f.map { finding ->
            if (finding.severity != Severity.ERROR || !finding.explainable) return@map finding
            val match =
                explains.firstOrNull { e ->
                    e.text("policy") in finding.policies && e.text("rule") == finding.rule &&
                        (e.text("subject") == null || e.text("subject") == finding.subject)
                }
            if (match != null) finding.copy(explainedBy = match.name) else finding
        }
    }

    private fun explanations(
        basis: Basis,
        f: MutableList<Finding>,
    ) {
        val today = LocalDate.now(clock)
        basis.of(Kind.Explanation).forEach { e ->
            val missing = listOf("approver", "approved", "until").filter { e.text(it).isNullOrBlank() }
            val until = e.text("until")?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            when {
                missing.isNotEmpty() -> {
                    f += Finding(Rules.EXPLANATION, e.key, "explain '${e.name}' is niet goedgekeurd (ontbreekt: ${missing.joinToString()})")
                }

                until == null -> {
                    f += Finding(Rules.EXPLANATION, e.key, "explain '${e.name}': einddatum is geen datum")
                }

                until.isBefore(today) -> {
                    f += Finding(Rules.EXPLANATION, e.key, "explain '${e.name}' is verlopen op $until")
                }
            }
        }
    }
}

/** For a JSON body: the explain that lets a finding go on. */
fun Finding.view(): Map<String, Any?> =
    linkedMapOf(
        "rule" to rule,
        "subject" to subject,
        "policy" to policy,
        "severity" to severity.wire,
        "message" to message,
        "explainable" to explainable,
        "explainedBy" to explainedBy,
    ).filterValues { it != null }

fun CheckResult.view(): Map<String, Any> = mapOf("ok" to ok, "findings" to findings.map { it.view() })
