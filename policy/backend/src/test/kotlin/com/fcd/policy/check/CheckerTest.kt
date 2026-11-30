package com.fcd.policy.check

import com.fcd.policy.Fixtures
import com.fcd.policy.Fixtures.op
import com.fcd.policy.basis.BasisYaml
import com.fcd.policy.basis.Derive
import com.fcd.policy.basis.Kind
import com.fcd.policy.change.ChangeSet
import com.fcd.policy.change.Changes
import com.fcd.policy.change.Op
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CheckerTest {
    private val checker = Fixtures.checker

    private fun change(vararg ops: com.fcd.policy.change.Operation) =
        Derive.apply(Changes.apply(Fixtures.approved(), ChangeSet("", ops.toList())))

    @Test
    fun `the start content is right, no schema, reference or order findings`() {
        val findings = checker.check(Fixtures.start(), rawNodes = false).findings
        val rules = findings.map { it.rule }.toSet()
        assertEquals(setOf(Rules.OPEN, Rules.EXPLANATION, Rules.PERSPECTIVE_UNUSED), rules, findings.toString())
    }

    @Test
    fun `S3a the start content stops on its open points while the explains are not approved`() {
        val result = checker.check(Fixtures.start())
        assertFalse(result.ok)
        assertEquals(9, result.findings.count { it.rule == Rules.OPEN && it.stops })
        assertEquals(9, result.findings.count { it.rule == Rules.EXPLANATION })
    }

    @Test
    fun `S3b with approved explains the check goes on and says which explain`() {
        val result = checker.check(Fixtures.approved(), rawNodes = false)
        assertTrue(result.ok, result.findings.filter { it.stops }.toString())
        val tdd = result.findings.single { it.subject == "Policy/tdd-open" }
        assertEquals("open-tdd", tdd.explainedBy)
    }

    @Test
    fun `an expired explain stops again`() {
        val e = Fixtures.approved().find(Kind.Explanation, "open-tdd")!!
        val s = e.spec.deepCopy().put("until", "2026-11-28")
        val result = checker.check(change(op(Op.UPDATE, Kind.Explanation, "open-tdd", spec = s.toString())), rawNodes = false)
        assertFalse(result.ok)
        assertNotNull(result.findings.firstOrNull { it.rule == Rules.EXPLANATION && it.subject == "Explanation/open-tdd" })
        assertTrue(result.findings.single { it.subject == "Policy/tdd-open" }.stops)
    }

    @Test
    fun `an explain on the wrong policy does not count`() {
        val e = Fixtures.approved().find(Kind.Explanation, "open-tdd")!!
        val s = e.spec.deepCopy().put("policy", "unit-testing")
        val result = checker.check(change(op(Op.UPDATE, Kind.Explanation, "open-tdd", spec = s.toString())), rawNodes = false)
        assertTrue(result.findings.single { it.subject == "Policy/tdd-open" }.stops)
    }

    @Test
    fun `S2 a policy with a principle or perspective that does not exist is not right`() {
        val basis =
            change(
                op(Op.ADD, Kind.Policy, "new-policy", "Nieuw", """{"principles":["nope"],"perspectives":["testing","nope"]}"""),
            )
        val refs = checker.check(basis, rawNodes = false).findings.filter { it.rule == Rules.REFERENCE }
        assertEquals(2, refs.size)
        assertTrue(refs.all { it.stops && it.policy == "new-policy" })
    }

    @Test
    fun `step-gate a step in a gate that does not check its policy`() {
        val s =
            Fixtures
                .approved()
                .find(Kind.Step, "unit-tests")!!
                .spec
                .deepCopy()
                .put("gate", "build")
        val f = checker.check(change(op(Op.UPDATE, Kind.Step, "unit-tests", spec = s.toString())), rawNodes = false).findings
        val finding = f.single { it.rule == Rules.STEP_GATE }
        assertEquals("Step/unit-tests", finding.subject)
        assertEquals("unit-testing", finding.policy)
    }

    @Test
    fun `principle-policy every principle has a policy`() {
        val basis = change(op(Op.ADD, Kind.Principle, "lonely", spec = """{"statement":"Alleen"}"""))
        val f = checker.check(basis, rawNodes = false).findings.single { it.rule == Rules.PRINCIPLE_POLICY }
        assertFalse(f.explainable)
    }

    @Test
    fun `a policy with two principles is right and counts for both principles`() {
        val basis =
            change(
                op(Op.ADD, Kind.Principle, "lonely", spec = """{"statement":"Alleen"}"""),
                op(
                    Op.UPDATE,
                    Kind.Policy,
                    "unit-testing",
                    spec = """{"principles":["automated-testing","lonely"],"perspectives":["testing"]}""",
                ),
            )
        val result = checker.check(basis, rawNodes = false)
        assertTrue(result.ok, result.findings.filter { it.stops }.toString())
        assertTrue(result.findings.none { it.rule == Rules.PRINCIPLE_POLICY })
    }

    @Test
    fun `policy-principle a policy without a principle stops, and goes on with an explain`() {
        val add = op(Op.ADD, Kind.Policy, "no-why", "Zonder waarom", """{"principles":[],"perspectives":["testing"]}""")
        val stops = checker.check(change(add), rawNodes = false).findings.single { it.rule == Rules.POLICY_PRINCIPLE }
        assertTrue(stops.stops && stops.policy == "no-why")
        val explain =
            op(
                Op.ADD,
                Kind.Explanation,
                "no-why-explained",
                spec =
                    """{"policy":"no-why","type":"not-applicable","rule":"policy-principle","reason":"Niet van toepassing",""" +
                        """"approver":"sim007","approved":"2026-11-29","until":"2026-12-31"}""",
            )
        val result = checker.check(change(add, explain), rawNodes = false)
        assertEquals("no-why-explained", result.findings.single { it.rule == Rules.POLICY_PRINCIPLE }.explainedBy)
        assertTrue(result.ok, result.findings.filter { it.stops }.toString())
    }

    @Test
    fun `policy-perspective a policy without a perspective stops`() {
        val add = op(Op.ADD, Kind.Policy, "no-view", "Zonder view", """{"principles":["tdd"],"perspectives":[]}""")
        val f = checker.check(change(add), rawNodes = false).findings.single { it.rule == Rules.POLICY_PERSPECTIVE }
        assertTrue(f.stops && f.explainable)
    }

    @Test
    fun `schema the old field principle is no longer known`() {
        val add = op(Op.ADD, Kind.Policy, "old", "Oud", """{"principle":"tdd","principles":["tdd"],"perspectives":["testing"]}""")
        assertTrue(checker.check(change(add), rawNodes = false).findings.any { it.rule == Rules.SCHEMA && it.subject == "Policy/old" })
    }

    private fun explainOf(
        type: String?,
        policy: String = "tdd-open",
    ) = op(
        Op.ADD,
        Kind.Explanation,
        "extra-$policy",
        spec =
            """{"policy":"$policy",""" + (type?.let { """"type":"$it",""" } ?: "") +
                """"rule":"open","reason":"Test","approver":"sim007","approved":"2026-11-29","until":"2026-12-31"}""",
    )

    @Test
    fun `an explain of each type is right`() {
        listOf("not-applicable", "deviation").forEach { type ->
            val result = checker.check(change(explainOf(type)), rawNodes = false)
            assertTrue(result.ok, "$type: " + result.findings.filter { it.stops })
        }
    }

    @Test
    fun `an explain without a type, or with another type, is a finding`() {
        listOf(null, "maybe").forEach { type ->
            val f = checker.check(change(explainOf(type)), rawNodes = false).findings
            assertTrue(f.any { it.rule == Rules.SCHEMA && it.subject == "Explanation/extra-tdd-open" && it.stops }, "$type: $f")
        }
    }

    @Test
    fun `an explain refers to its policy only, the field subject is no longer known`() {
        val s =
            Fixtures
                .approved()
                .find(Kind.Explanation, "open-tdd")!!
                .spec
                .deepCopy()
                .put("subject", "Policy/tdd-open")
        val f = checker.check(change(op(Op.UPDATE, Kind.Explanation, "open-tdd", spec = s.toString())), rawNodes = false).findings
        assertTrue(f.any { it.rule == Rules.SCHEMA && it.subject == "Explanation/open-tdd" && it.stops })
    }

    @Test
    fun `an explain on a policy also explains the open point of its principle`() {
        val f = checker.check(Fixtures.approved(), rawNodes = false).findings
        assertEquals("open-layered-structure", f.single { it.subject == "Principle/layered-structure" }.explainedBy)
    }

    @Test
    fun `an explain to a policy that does not exist is a finding`() {
        val f = checker.check(change(explainOf("deviation", "ghost")), rawNodes = false).findings
        assertTrue(f.any { it.rule == Rules.REFERENCE && it.subject == "Explanation/extra-ghost" && it.stops })
    }

    @Test
    fun `pipeline-order a step that is not in the pipeline`() {
        val basis = change(op(Op.ADD, Kind.Step, "extra", "Extra", """{"level":"container"}"""))
        assertTrue(checker.check(basis, rawNodes = false).findings.any { it.rule == Rules.PIPELINE_ORDER && it.subject == "Step/extra" })
    }

    @Test
    fun `schema a field that the data model does not know`() {
        val s =
            Fixtures
                .approved()
                .find(Kind.Policy, "unit-testing")!!
                .spec
                .deepCopy()
                .put("colour", "red")
        val f = checker.check(change(op(Op.UPDATE, Kind.Policy, "unit-testing", spec = s.toString())), rawNodes = false).findings
        assertTrue(f.any { it.rule == Rules.SCHEMA && it.subject == "Policy/unit-testing" && it.stops && !it.explainable })
    }

    @Test
    fun `the placeholder perspective is never reported as unused`() {
        val f = checker.check(Fixtures.start(), rawNodes = false).findings.filter { it.rule == Rules.PERSPECTIVE_UNUSED }
        assertEquals(setOf("Perspective/domain", "Perspective/operations", "Perspective/ai"), f.map { it.subject }.toSet())
        assertTrue(f.none { it.stops })
    }

    @Test
    fun `the check reads the file as written`() {
        val parsed = BasisYaml.parse(BasisYaml.write(Fixtures.approved()))
        assertTrue(checker.check(parsed.basis, parsed.unreadable).ok)
    }
}
