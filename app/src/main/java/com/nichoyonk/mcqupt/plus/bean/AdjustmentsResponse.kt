package com.nichoyonk.mcqupt.plus.bean

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class HolidayAdjustment(
    @SerialName("days_suspend") val daysSuspend: List<String>,
    @SerialName("days_mapping") val daysMapping: Map<String, String> = emptyMap()
)
