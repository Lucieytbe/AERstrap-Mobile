package com.aerstrap.mobile

object Benchmarks {

    data class Result(
        val name: String,
        val iterations: Int,
        val totalMs: Double
    ) {
        val perOpUs: Double
            get() = if (iterations == 0) 0.0 else totalMs * 1000.0 / iterations

        fun summary(): String {
            return name + " : " + iterations + " itérations, " +
                String.format("%.2f", totalMs) + " ms total, " +
                String.format("%.2f", perOpUs) + " µs/op"
        }
    }

    fun measure(
        name: String,
        iterations: Int,
        block: () -> Unit
    ): Result {
        require(iterations > 0) { "iterations doit être > 0" }
        repeat(10) { block() }
        val start = System.nanoTime()
        repeat(iterations) { block() }
        val elapsedMs = (System.nanoTime() - start) / 1_000_000.0
        return Result(name, iterations, elapsedMs)
    }

    fun runAll(flags: Map<String, String>): List<Result> {
        val json = FastFlags.toJson(flags)
        return listOf(
            measure("validate allowlist", 1000) {
                FastFlags.validate(flags)
            },
            measure("filtered allowlist", 1000) {
                FastFlags.filtered(flags)
            },
            measure("toJson", 200) {
                FastFlags.toJson(flags)
            },
            measure("parse JSON", 200) {
                FastFlags.parse(json)
            },
            measure("compareMaps", 1000) {
                RobloxCheck.compareMaps(flags, flags)
            }
        )
    }

    fun summary(results: List<Result>): String {
        return results.joinToString("\n") { r -> r.summary() }
    }
}
