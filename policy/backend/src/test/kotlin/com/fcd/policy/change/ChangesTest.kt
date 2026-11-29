package com.fcd.policy.change

import com.fcd.policy.Fixtures
import com.fcd.policy.Fixtures.op
import com.fcd.policy.basis.Basis
import com.fcd.policy.basis.Kind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChangesTest {
    private fun apply(vararg ops: Operation): Basis = Changes.apply(Fixtures.start(), ChangeSet("", ops.toList()))

    @Test
    fun `S1 add, update and delete a perspective`() {
        var b = apply(op(Op.add, Kind.Perspective, "finance", "Financiën", """{"description":"Geld"}"""))
        assertEquals("Financiën", b.find(Kind.Perspective, "finance")!!.title)
        b = Changes.apply(b, ChangeSet("", listOf(op(Op.update, Kind.Perspective, "finance", "Geld"))))
        assertEquals("Geld", b.find(Kind.Perspective, "finance")!!.title)
        assertEquals("Geld", b.find(Kind.Perspective, "finance")!!.text("description"))
        b = Changes.apply(b, ChangeSet("", listOf(op(Op.delete, Kind.Perspective, "finance"))))
        assertNull(b.find(Kind.Perspective, "finance"))
    }

    @Test
    fun `S1 add a principle, policy, gate and step`() {
        val b =
            apply(
                op(Op.add, Kind.Principle, "observability", spec = """{"statement":"Observability"}"""),
                op(Op.add, Kind.Policy, "logs-central", "Logs centraal", """{"principle":"observability","perspectives":["operations"]}"""),
                op(Op.add, Kind.QualityGate, "ops", "Opsgate", """{"policies":["logs-central"]}"""),
                op(Op.add, Kind.Step, "log-check", "Logcontrole", """{"level":"subProduct","policy":"logs-central","gate":"ops"}"""),
            )
        assertNotNull(b.find(Kind.Step, "log-check"))
        assertEquals("observability", b.find(Kind.Policy, "logs-central")!!.text("principle"))
    }

    @Test
    fun `an object that exists cannot be added twice`() {
        assertFailsWith<ChangeError> { apply(op(Op.add, Kind.Perspective, "testing", "Testen")) }
    }

    @Test
    fun `a delete of something still referred to is refused and says who refers`() {
        val e = assertFailsWith<ChangeError> { apply(op(Op.delete, Kind.Principle, "contract-first")) }
        assertTrue(e.message!!.contains("Policy/contract-openapi"), e.message)
    }

    @Test
    fun `a rename changes every reference`() {
        val b = apply(op(Op.rename, Kind.Policy, "unit-testing", newName = "unit-tests-policy"))
        assertNull(b.find(Kind.Policy, "unit-testing"))
        assertTrue("unit-tests-policy" in b.find(Kind.QualityGate, "code")!!.list("policies"))
        assertEquals("unit-tests-policy", b.find(Kind.Step, "unit-tests")!!.text("policy"))
    }

    @Test
    fun `a rename of a principle changes the subject of an explain`() {
        val b = apply(op(Op.rename, Kind.Principle, "layered-structure", newName = "layers-principle"))
        assertEquals("Principle/layers-principle", b.find(Kind.Explanation, "open-layered-structure")!!.text("subject"))
        assertEquals("layers-principle", b.find(Kind.Policy, "layers")!!.text("principle"))
    }

    @Test
    fun `a rename of a step changes the pipeline and the gate before it`() {
        val b = apply(op(Op.rename, Kind.Step, "release", newName = "publish"))
        assertTrue("publish" in b.pipeline!!.list("steps"))
        assertTrue("publish" in b.find(Kind.QualityGate, "human")!!.list("beforeSteps"))
    }

    @Test
    fun `derived afterSteps in a request are ignored`() {
        val b = apply(op(Op.update, Kind.QualityGate, "build", spec = """{"policies":["container-images"],"afterSteps":["release"]}"""))
        assertTrue(b.find(Kind.QualityGate, "build")!!.list("afterSteps").isEmpty())
    }
}
