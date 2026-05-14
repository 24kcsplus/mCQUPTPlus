package com.nichoyonk.mcqupt.plus.utils

import com.nichoyonk.mcqupt.plus.bean.CurriculumResponse
import com.nichoyonk.mcqupt.plus.bean.HolidayAdjustment
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * description ： 计算调休日的周数
 * author : 24kcsplus
 * email : 24kcsplus@gmail.com
 * date : 2026/5/13 16:34
 */
class ComputeWeek {

    data class HolidayWeek(val week: Int, val hashDay: List<Int>)

    // 补课信息：在 makeupWeek 周的 makeupHashDay 补上 originalHashDay 的课
    data class MakeupDay(val makeupWeek: Int, val makeupHashDay: Int, val originalWeek: Int, val originalHashDay: Int)

    data class AdjustmentResult(
        val holidays: List<HolidayWeek>,
        val makeups: List<MakeupDay>
    )

    private fun fetchAdjustmentResult(stuNum: String): AdjustmentResult {
        val curriculum = ApiClient.fetch<CurriculumResponse>(
            "/curriculum/$stuNum/curriculum.json"
        ) ?: return AdjustmentResult(emptyList(), emptyList())

        val adjustments = ApiClient.fetch<Map<String, HolidayAdjustment>>(
            "/adjustments.json"
        ) ?: return AdjustmentResult(emptyList(), emptyList())

        val week1Monday = LocalDate.parse(curriculum.week1Monday, DateTimeFormatter.ISO_DATE_TIME)

        val weekDaysMap = mutableMapOf<Int, MutableList<Int>>()
        val makeups = mutableListOf<MakeupDay>()

        for ((_, holiday) in adjustments) {
            for (suspendDateStr in holiday.daysSuspend) {
                val suspendDate = LocalDate.parse(suspendDateStr)
                val daysSinceStart = ChronoUnit.DAYS.between(week1Monday, suspendDate)
                if (daysSinceStart < 0) continue

                val weekNum = (daysSinceStart / 7).toInt() + 1
                val hashDay = suspendDate.dayOfWeek.value - 1
                weekDaysMap.getOrPut(weekNum) { mutableListOf() }.add(hashDay)
            }

            for ((makeupDateStr, originalDateStr) in holiday.daysMapping) {
                val makeupDate = LocalDate.parse(makeupDateStr)
                val originalDate = LocalDate.parse(originalDateStr)
                val makeupDays = ChronoUnit.DAYS.between(week1Monday, makeupDate)
                val originalDays = ChronoUnit.DAYS.between(week1Monday, originalDate)
                if (makeupDays < 0) continue

                makeups.add(
                    MakeupDay(
                        makeupWeek = (makeupDays / 7).toInt() + 1,
                        makeupHashDay = makeupDate.dayOfWeek.value - 1,
                        originalWeek = (originalDays / 7).toInt() + 1,
                        originalHashDay = originalDate.dayOfWeek.value - 1
                    )
                )
            }
        }

        val holidays = weekDaysMap.map { (week, days) ->
            HolidayWeek(week = week, hashDay = days.sorted())
        }.sortedBy { it.week }

        return AdjustmentResult(holidays, makeups)
    }

    fun getAdjustments(stuNum: String): AdjustmentResult = fetchAdjustmentResult(stuNum)
}
