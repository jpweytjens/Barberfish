package com.jpweytjens.barberfish.log

private const val LATEST_PROBLEMS = 5

/** A warning or error, as the share page lists it. */
data class LogProblem(
    val time: String,
    val level: String,
    val component: String,
    val message: String,
    val exception: String?,
)

/** What the share page shows at a glance, read from the log file each time it is asked for. */
data class LogSummary(
    val versions: List<Versions>,
    val firstTime: String?,
    val lastTime: String?,
    val lines: Int,
    val starts: Int,
    val warnings: Int,
    val errors: Int,
    val byComponent: Map<String, Int>,
    val latestProblems: List<LogProblem>,
)

/**
 * Summarises a log: the versions in its start records, oldest first and each change once (more than
 * one when Barberfish or the Karoo was updated while logging), the span of times, counts per level
 * and component, and the newest warnings and errors first. A line without a `time` is not a record
 * and is skipped. A [repeated] record is counted nowhere, but still names the version when the
 * start record it copies has rolled out of the log.
 */
/** This list with each run of equal neighbours kept once: what changed, in order. */
internal fun <T> List<T>.changes(): List<T> =
    fold(emptyList()) { kept, next -> if (kept.lastOrNull() == next) kept else kept + next }

fun summarize(log: ByteArray): LogSummary {
    val all =
        log.decodeToString().lineSequence().map(::parseLogfmt).filter { "time" in it }.toList()
    fun startsIn(records: List<Map<String, String>>) =
        records
            .filter { it["component"] == LogComponent.APP.key }
            .mapNotNull { it["message"] }
            .filter { it.startsWith(START_RECORD_PREFIX) }
    val records = all.filter { REPEAT_KEY !in it }
    val starts = startsIn(records)
    val problems = records.filter { it["level"] == "warn" || it["level"] == "error" }
    return LogSummary(
        versions = startsIn(all).mapNotNull(Versions::fromStartMessage).changes(),
        firstTime = records.firstOrNull()?.get("time"),
        lastTime = records.lastOrNull()?.get("time"),
        lines = records.size,
        starts = starts.size,
        warnings = records.count { it["level"] == "warn" },
        errors = records.count { it["level"] == "error" },
        byComponent =
            records.groupingBy { it["component"] ?: OTHER_COMPONENT }.eachCount().toSortedMap(),
        latestProblems =
            problems.takeLast(LATEST_PROBLEMS).reversed().map {
                LogProblem(
                    time = it["time"].orEmpty(),
                    level = it["level"].orEmpty(),
                    component = it["component"].orEmpty(),
                    message = it["message"].orEmpty(),
                    exception = it["exception"],
                )
            },
    )
}
