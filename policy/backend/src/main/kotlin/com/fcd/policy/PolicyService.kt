package com.fcd.policy

import com.fcd.policy.basis.Basis
import com.fcd.policy.basis.BasisYaml
import com.fcd.policy.basis.Derive
import com.fcd.policy.basis.Parsed
import com.fcd.policy.change.ChangeSet
import com.fcd.policy.change.Changes
import com.fcd.policy.check.CheckResult
import com.fcd.policy.check.Checker
import com.github.difflib.DiffUtils
import com.github.difflib.UnifiedDiffUtils
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

/** The file changed since the preview (409). */
class StaleError(
    message: String,
) : Exception(message)

/** The check stops (422): findings without an explain. */
class CheckStops(
    val result: CheckResult,
) : Exception("de controle stopt: ${result.findings.count { it.stops }} bevinding(en) zonder explain")

data class Current(
    val text: String?,
    val version: String,
    val parsed: Parsed,
)

data class Preview(
    val basis: Basis,
    val yaml: String,
    val diff: String,
    val check: CheckResult,
) {
    val canSave: Boolean get() = check.ok
}

/**
 * Reads and writes the basis in the local clone of fcd-policy (I1). Does nothing with git:
 * sim007 commits and pushes. Every change: first a preview (S6), then the save, only when the check goes on (S3).
 */
class PolicyService(
    private val file: Path,
    private val checker: Checker = Checker(),
) {
    private val lock = Any()

    fun current(): Current {
        if (!Files.exists(file)) return Current(null, "", Parsed(Basis(emptyList()), emptyList()))
        val bytes = Files.readAllBytes(file)
        val text = String(bytes, Charsets.UTF_8)
        return Current(text, sha256(bytes), BasisYaml.parse(text))
    }

    fun check(current: Current = current()): CheckResult = checker.check(current.parsed.basis, current.parsed.unreadable)

    fun preview(changes: ChangeSet): Preview = synchronized(lock) { build(current(), changes) }

    fun save(changes: ChangeSet): Pair<String, CheckResult> =
        synchronized(lock) {
            val current = current()
            val preview = build(current, changes)
            if (!preview.check.ok) throw CheckStops(preview.check)
            val bytes = preview.yaml.toByteArray(Charsets.UTF_8)
            write(bytes)
            sha256(bytes) to preview.check
        }

    private fun build(
        current: Current,
        changes: ChangeSet,
    ): Preview {
        if (changes.baseVersion != current.version) {
            throw StaleError("het bestand is veranderd sinds je het opende; laad opnieuw")
        }
        val next = Derive.apply(Changes.apply(current.parsed.basis, changes)).sorted()
        val yaml = BasisYaml.write(next)
        // The check of what will be written: parsed back, so the preview shows exactly what the file will hold.
        val reparsed = BasisYaml.parse(yaml)
        val check = checker.check(reparsed.basis, current.parsed.unreadable)
        return Preview(reparsed.basis, yaml, diff(current.text.orEmpty(), yaml), check)
    }

    private fun write(bytes: ByteArray) {
        val dir = file.toAbsolutePath().parent
        Files.createDirectories(dir)
        val tmp = Files.createTempFile(dir, ".fcd-policy-", ".tmp")
        try {
            Files.write(tmp, bytes)
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } finally {
            Files.deleteIfExists(tmp)
        }
    }

    companion object {
        fun sha256(bytes: ByteArray): String =
            MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

        fun diff(
            old: String,
            new: String,
        ): String {
            val a = old.lines()
            val b = new.lines()
            val patch = DiffUtils.diff(a, b)
            if (patch.deltas.isEmpty()) return ""
            return UnifiedDiffUtils.generateUnifiedDiff("fcd.fcd.yaml (nu)", "fcd.fcd.yaml (straks)", a, patch, 3).joinToString("\n")
        }

        /** Rewrites a basis in the fixed form (derived fields, order), as FCD-policy saves it. */
        fun normalize(text: String): String = BasisYaml.write(Derive.apply(BasisYaml.parse(text).basis).sorted())
    }
}
