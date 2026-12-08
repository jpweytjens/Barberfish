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
    val start: String?,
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
 * Summarises a log: the latest start record without its prefix, the span of times, counts per level
 * and component, and the newest warnings and errors first. A line without a `time` is not a record
 * and is skipped.
 */
fun summarize(log: ByteArray): LogSummary {
    val records =
        log.decodeToString().lineSequence().map(::parseLogfmt).filter { "time" in it }.toList()
    val starts =
        records
            .filter { it["component"] == LogComponent.APP.key }
            .filter { it["message"]?.startsWith(START_RECORD_PREFIX) == true }
            // A rollover repeats the start record at the top of the new file: the same record.
            .distinct()
            .mapNotNull { it["message"] }
    val problems = records.filter { it["level"] == "warn" || it["level"] == "error" }
    return LogSummary(
        start = starts.lastOrNull()?.removePrefix(START_RECORD_PREFIX),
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
