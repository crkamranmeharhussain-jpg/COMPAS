package com.example.core.dsa

/**
 * Tamper-evident hash-chained chain-of-custody audit log.
 * Each entry binds SHA-256(index | timestamp | actor | action | detail | prevHash).
 * Append: O(1). Full integrity verification: O(n).
 */
class AuditChain {
    private val entries: MutableList<AuditEntry> = mutableListOf()

    companion object {
        const val GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"
    }

    fun load(saved: List<AuditEntry>) {
        entries.clear()
        entries.addAll(saved.sortedBy { it.index })
    }

    fun getAll(): List<AuditEntry> = entries.toList()

    fun append(actor: String, action: String, detail: String, timestampMs: Long = System.currentTimeMillis()): AuditEntry {
        val index = entries.size
        val prevHash = entries.lastOrNull()?.entryHash ?: GENESIS_HASH
        val hash = computeHash(index, timestampMs, actor, action, detail, prevHash)
        val entry = AuditEntry(
            index = index,
            timestampMs = timestampMs,
            actor = actor,
            action = action,
            detail = detail,
            prevHash = prevHash,
            entryHash = hash
        )
        entries.add(entry)
        return entry
    }

    fun verifyIntegrity(): AuditVerificationResult {
        if (entries.isEmpty()) {
            return AuditVerificationResult(
                isIntact = true,
                checkedEntries = 0,
                message = "Chain empty — genesis ready."
            )
        }
        var expectedPrev = GENESIS_HASH
        for ((pos, entry) in entries.withIndex()) {
            if (entry.prevHash != expectedPrev) {
                return AuditVerificationResult(
                    isIntact = false,
                    checkedEntries = pos + 1,
                    brokenAtIndex = entry.index,
                    message = "LINK BROKEN at block #${entry.index}: previous hash mismatch."
                )
            }
            val recomputed = computeHash(
                entry.index,
                entry.timestampMs,
                entry.actor,
                entry.action,
                entry.detail,
                entry.prevHash
            )
            if (entry.entryHash != recomputed) {
                return AuditVerificationResult(
                    isIntact = false,
                    checkedEntries = pos + 1,
                    brokenAtIndex = entry.index,
                    message = "TAMPER DETECTED at block #${entry.index}: digest mismatch."
                )
            }
            expectedPrev = entry.entryHash
        }
        return AuditVerificationResult(
            isIntact = true,
            checkedEntries = entries.size,
            message = "ALL ${entries.size} BLOCKS VERIFIED — SHA-256 chain intact."
        )
    }

    /** Educational test hook: mutates a block payload without rehashing to show tamper detection. */
    fun simulateTamperForDemo(): Boolean {
        if (entries.size < 2) return false
        val targetIdx = entries.size - 1
        val target = entries[targetIdx]
        entries[targetIdx] = target.copy(detail = "${target.detail} [MODIFIED_UNVERIFIED]")
        return true
    }

    fun clear() {
        entries.clear()
    }

    private fun computeHash(
        index: Int,
        timestampMs: Long,
        actor: String,
        action: String,
        detail: String,
        prevHash: String
    ): String {
        val payload = "$index|$timestampMs|$actor|$action|$detail|$prevHash"
        return ImageForensics.sha256Hex(payload)
    }
}
