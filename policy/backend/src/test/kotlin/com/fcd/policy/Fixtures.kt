package com.fcd.policy

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ObjectNode
import com.fcd.policy.basis.Basis
import com.fcd.policy.basis.BasisYaml
import com.fcd.policy.basis.Derive
import com.fcd.policy.basis.Kind
import com.fcd.policy.change.ChangeSet
import com.fcd.policy.change.Changes
import com.fcd.policy.change.Op
import com.fcd.policy.change.Operation
import com.fcd.policy.check.Checker
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset

object Fixtures {
    val TODAY: LocalDate = LocalDate.of(2026, 11, 29)
    val clock: Clock = Clock.fixed(TODAY.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC)
    val checker = Checker(clock)
    private val json = ObjectMapper()

    /** The start content of the basis (src/test/resources/start.fcd.yaml), fixed for the tests. */
    val startText: String = Fixtures::class.java.getResource("/start.fcd.yaml")!!.readText()

    fun start(): Basis = Derive.apply(BasisYaml.parse(startText).basis)

    fun spec(text: String): ObjectNode = json.readTree(text) as ObjectNode

    fun op(
        op: Op,
        kind: Kind,
        name: String,
        title: String? = null,
        spec: String? = null,
        newName: String? = null,
    ) = Operation(op, kind, name, newName, title, spec?.let { spec(it) })

    /** sim007 approves every open explain of the start content (as in the screen: approver, date, end date). */
    fun approveAll(basis: Basis): List<Operation> =
        basis.of(Kind.Explanation).map { e ->
            val s = e.spec.deepCopy()
            s.put("approver", "sim007")
            s.put("approved", TODAY.toString())
            s.put("until", "2026-12-31")
            Operation(Op.UPDATE, Kind.Explanation, e.name, spec = s)
        }

    /** The start content with every open explain approved: a basis whose check goes on. */
    fun approved(): Basis = Derive.apply(Changes.apply(start(), ChangeSet("", approveAll(start()))))
}
