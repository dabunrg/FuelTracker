package kz.fueltracker.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class DueState { NO_DATA, OK, SOON, OVERDUE }

data class DueStatus(
    val state: DueState,
    /** null - бұл жұмыс жол бойынша бақыланбайды. */
    val remainingKm: Int? = null,
    /** null - бұл жұмыс уақыт бойынша бақыланбайды. */
    val remainingDays: Long? = null,
    /** 0 - жаңа ғана жасалды, 1 - мерзімі бітті. */
    val usedFraction: Float = 0f,
)

/** Кез келген ТО жұмысының мерзімі: жол немесе уақыт - қайсысы бұрын бітсе, сол шешеді. */
object MaintenanceEvaluator {
    const val SOON_KM = 1000
    const val SOON_DAYS = 14L

    /** Аралық 0 болса, сол шарт ескерілмейді (мысалы, аккумулятор тек уақытпен өлшенеді). */
    fun evaluate(
        lastOdometerKm: Int?,
        lastEpochDay: Long?,
        currentOdometerKm: Int,
        todayEpochDay: Long,
        intervalKm: Int,
        intervalMonths: Int,
    ): DueStatus {
        if (lastOdometerKm == null || lastEpochDay == null) return DueStatus(DueState.NO_DATA)
        if (intervalKm <= 0 && intervalMonths <= 0) return DueStatus(DueState.NO_DATA)

        val remainingKm = if (intervalKm > 0) lastOdometerKm + intervalKm - currentOdometerKm else null

        val lastDate = LocalDate.ofEpochDay(lastEpochDay)
        val dueDate = lastDate.plusMonths(intervalMonths.toLong())
        val remainingDays = if (intervalMonths > 0) {
            ChronoUnit.DAYS.between(LocalDate.ofEpochDay(todayEpochDay), dueDate)
        } else {
            null
        }

        val state = when {
            (remainingKm != null && remainingKm <= 0) || (remainingDays != null && remainingDays <= 0) ->
                DueState.OVERDUE
            (remainingKm != null && remainingKm <= SOON_KM) ||
                (remainingDays != null && remainingDays <= SOON_DAYS) -> DueState.SOON
            else -> DueState.OK
        }
        val usedByKm = remainingKm?.let { 1f - it.toFloat() / intervalKm } ?: 0f
        val usedByTime = remainingDays?.let {
            1f - it.toFloat() / ChronoUnit.DAYS.between(lastDate, dueDate)
        } ?: 0f
        return DueStatus(state, remainingKm, remainingDays, maxOf(usedByKm, usedByTime).coerceIn(0f, 1f))
    }
}
