package com.example.core.security

import com.example.core.dsa.OperatorRecord
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Operator authentication engine demonstrating:
 * - HashMap<String, OperatorRecord> for O(1) average operator lookup
 * - PBKDF2-HMAC-SHA256 salted password derivation
 * - Constant-time digest comparison via MessageDigest.isEqual
 * - ArrayDeque<Long> sliding-window failed-login rate limiter (5 attempts / 60s)
 */
class AuthEngine(
    private val maxFailuresPerWindow: Int = 5,
    private val windowMs: Long = 60_000L
) {
    private val operators: HashMap<String, OperatorRecord> = HashMap()
    private val failureWindows: HashMap<String, ArrayDeque<Long>> = HashMap()
    private val secureRandom = SecureRandom()

    fun loadOperators(records: List<OperatorRecord>) {
        operators.clear()
        for (record in records) {
            operators[record.username.lowercase()] = record
        }
    }

    fun getAllOperators(): List<OperatorRecord> = operators.values.toList()

    fun operatorCount(): Int = operators.size

    fun register(
        username: String,
        password: String,
        displayName: String,
        roleBadge: String = "ALPHA OPERATOR"
    ): Result<OperatorRecord> {
        val key = username.trim().lowercase()
        if (key.length < 3) {
            return Result.failure(IllegalArgumentException("Operator ID must be at least 3 characters."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Passcode must be at least 6 characters."))
        }
        if (operators.containsKey(key)) {
            return Result.failure(IllegalArgumentException("Operator '$key' already exists in hash table."))
        }

        val salt = ByteArray(16).also { secureRandom.nextBytes(it) }
        val iterations = 120_000
        val digest = pbkdf2(password, salt, iterations)

        val record = OperatorRecord(
            username = key,
            displayName = displayName.trim().ifBlank { key.uppercase() },
            roleBadge = roleBadge.trim().ifBlank { "ALPHA OPERATOR" },
            saltHex = salt.toHex(),
            passwordDigestHex = digest.toHex(),
            iterations = iterations
        )
        operators[key] = record
        return Result.success(record)
    }

    fun login(username: String, password: String, nowMs: Long = System.currentTimeMillis()): Result<OperatorRecord> {
        val key = username.trim().lowercase()
        if (key.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter both Operator ID and passcode."))
        }

        val remainingLockSec = remainingLockoutSeconds(key, nowMs)
        if (remainingLockSec > 0) {
            return Result.failure(
                IllegalStateException("Rate-limited (deque sliding window). Retry in ${remainingLockSec}s.")
            )
        }

        val record = operators[key]
        if (record == null) {
            recordFailure(key, nowMs)
            return Result.failure(IllegalArgumentException("Invalid credentials. Failed attempt logged."))
        }

        val saltBytes = record.saltHex.fromHex()
        val expectedBytes = record.passwordDigestHex.fromHex()
        val computedBytes = pbkdf2(password, saltBytes, record.iterations)

        // Constant-time comparison mitigates timing side-channel leaks.
        val matches = MessageDigest.isEqual(expectedBytes, computedBytes)
        return if (matches) {
            failureWindows.remove(key)
            Result.success(record)
        } else {
            recordFailure(key, nowMs)
            val recent = getRecentFailures(key, nowMs)
            val left = (maxFailuresPerWindow - recent).coerceAtLeast(0)
            Result.failure(
                IllegalArgumentException(
                    if (left == 0) "Too many failed attempts. Account locked for 60s."
                    else "Invalid credentials. $left attempt(s) remaining in 60s window."
                )
            )
        }
    }

    fun getRecentFailures(username: String, nowMs: Long = System.currentTimeMillis()): Int {
        val key = username.trim().lowercase()
        val deque = failureWindows[key] ?: return 0
        pruneWindow(deque, nowMs)
        return deque.size
    }

    fun remainingLockoutSeconds(username: String, nowMs: Long = System.currentTimeMillis()): Int {
        val key = username.trim().lowercase()
        val deque = failureWindows[key] ?: return 0
        pruneWindow(deque, nowMs)
        if (deque.size < maxFailuresPerWindow) return 0
        val oldest = deque.firstOrNull() ?: return 0
        val waitMs = (windowMs - (nowMs - oldest)).coerceAtLeast(0L)
        return ((waitMs + 999L) / 1000L).toInt()
    }

    private fun recordFailure(key: String, nowMs: Long) {
        val deque = failureWindows.getOrPut(key) { ArrayDeque() }
        pruneWindow(deque, nowMs)
        deque.addLast(nowMs)
    }

    private fun pruneWindow(deque: ArrayDeque<Long>, nowMs: Long) {
        // Amortized O(1) sliding window eviction.
        while (deque.isNotEmpty() && nowMs - deque.first() > windowMs) {
            deque.removeFirst()
        }
    }

    private fun pbkdf2(password: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.fromHex(): ByteArray {
        val len = length
        val out = ByteArray(len / 2)
        var i = 0
        while (i < len) {
            out[i / 2] = ((Character.digit(this[i], 16) shl 4) +
                Character.digit(this[i + 1], 16)).toByte()
            i += 2
        }
        return out
    }
}
