package com.fcd.policy.basis

import com.fcd.policy.Fixtures
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DeriveTest {
    @Test
    fun `afterSteps are the steps of the gate in pipeline order, without backlog`() {
        val basis = Fixtures.start()
        assertEquals(listOf("static-check", "unit-tests", "contract-test"), basis.find(Kind.QualityGate, "code")!!.list("afterSteps"))
        assertEquals(
            listOf("vulnerabilities", "secrets", "configuration", "freshness", "sbom-licenses"),
            basis.find(Kind.QualityGate, "security")!!.list("afterSteps"),
        )
    }

    @Test
    fun `a gate of a human has no afterSteps for the step it comes before`() {
        val human = Fixtures.start().find(Kind.QualityGate, "human")!!
        assertTrue(human.list("afterSteps").isEmpty())
        assertEquals(listOf("static-check", "release"), human.list("beforeSteps"))
    }

    @Test
    fun `afterSteps given by hand are replaced`() {
        val basis = Fixtures.start()
        val gate = basis.find(Kind.QualityGate, "build")!!
        val spec = gate.spec.deepCopy().also { it.putArray("afterSteps").add("release") }
        val wrong = Basis(basis.docs.map { if (it === gate) gate.copyWith(spec = spec) else it })
        assertEquals(listOf("build", "integration-tests"), Derive.apply(wrong).find(Kind.QualityGate, "build")!!.list("afterSteps"))
    }
}
