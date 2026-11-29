package com.fcd.policy.basis

import com.fcd.policy.Fixtures
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class BasisYamlTest {
    @Test
    fun `the start content has what the document has`() {
        val basis = Fixtures.start()
        assertEquals(11, basis.of(Kind.Perspective).size)
        assertEquals(29, basis.of(Kind.Principle).size)
        assertEquals(37, basis.of(Kind.Policy).size)
        assertEquals(5, basis.of(Kind.QualityGate).size)
        assertEquals(18, basis.of(Kind.Step).size)
        assertEquals(9, basis.of(Kind.Explanation).size)
        assertEquals(1, basis.of(Kind.Pipeline).size)
    }

    @Test
    fun `writing and reading again gives the same basis`() {
        val basis = Fixtures.start()
        val text = BasisYaml.write(basis)
        val again = BasisYaml.parse(text).basis
        assertEquals(basis.sorted().docs.map { it.toNode() }, again.docs.map { it.toNode() })
        assertEquals(text, BasisYaml.write(again))
    }

    @Test
    fun `an open title stays the text question mark`() {
        val again = BasisYaml.parse(BasisYaml.write(Fixtures.start())).basis
        assertEquals("?", again.find(Kind.Policy, "tdd-open")!!.title)
        assertEquals("?", again.find(Kind.Principle, "open-static-check")!!.text("statement"))
    }

    @Test
    fun `kinds are written in a fixed order and fields in a fixed order`() {
        val text = BasisYaml.write(Fixtures.start())
        val kinds =
            Regex("^kind: (\\w+)", RegexOption.MULTILINE)
                .findAll(text)
                .map { it.groupValues[1] }
                .distinct()
                .toList()
        assertEquals(Kind.entries.map { it.name }, kinds)
        assertTrue(text.startsWith(BasisYaml.HEADER))
    }

    @Test
    fun `a document without kind or name is reported, not dropped silently`() {
        val parsed =
            BasisYaml.parse(
                "---\napiVersion: fcd/v0\nkind: Nonsense\nmetadata: {name: x}\n---\napiVersion: fcd/v0\nkind: Policy\n",
            )
        assertEquals(2, parsed.unreadable.size)
    }

    @Test
    fun `text that is not YAML is an error`() {
        assertFailsWith<YamlError> { BasisYaml.parse("kind: [unclosed") }
    }
}
