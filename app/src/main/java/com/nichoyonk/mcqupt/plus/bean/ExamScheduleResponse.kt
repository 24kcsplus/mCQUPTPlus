package com.nichoyonk.mcqupt.plus.bean

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ExamScheduleResponse(
    val code: Int = 0,
    val info: String = "",
    val data: List<ExamItem> = emptyList()
)

@Serializable
data class ExamItem(
    val xnxq: String = "",
    val classroom: String = "",
    val ksxq: Int = 0,
    val ksType: String = "",
    val kcbh: String = "",
    val kcmc: String = "",
    val xh: String = "",
    val xm: String = "",
    val zym: String = "",
    val isOpen: Int = 0,
    val kszg: Int = 0,
    val ksId: Int = 0,
    val jxb: String = "",
    val ksapId: Int = 0,
    val ksTime: String = "",
    val ksDate: String = ""
)
