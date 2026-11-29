package com.fcd.policy.basis

import com.fasterxml.jackson.databind.node.ArrayNode
import com.fasterxml.jackson.databind.node.JsonNodeFactory

/**
 * Derived fields, computed by FCD-policy and never edited:
 * QualityGate.afterSteps = the steps with this gate, in the order of the Pipeline, without backlog
 * and without the steps the gate comes before (a gate of a human, beforeSteps).
 * FCD-pipeline and FCD-dashboard read afterSteps as they do now.
 */
object Derive {
    fun apply(basis: Basis): Basis {
        val order = basis.pipeline?.list("steps").orEmpty()
        val steps = basis.of(Kind.Step).associateBy { it.name }
        val docs =
            basis.docs.map { doc ->
                if (doc.kind != Kind.QualityGate) return@map doc
                val before = doc.list("beforeSteps").toSet()
                val after =
                    order.filter { s ->
                        val step = steps[s]
                        step != null && step.text("gate") == doc.name && step.text("status") != "backlog" && s !in before
                    }
                val spec = doc.spec.deepCopy()
                spec.remove("afterSteps")
                if (after.isNotEmpty()) {
                    val list: ArrayNode = JsonNodeFactory.instance.arrayNode()
                    after.forEach { list.add(it) }
                    spec.set<ArrayNode>("afterSteps", list)
                }
                doc.copyWith(spec = spec)
            }
        return Basis(docs)
    }
}
