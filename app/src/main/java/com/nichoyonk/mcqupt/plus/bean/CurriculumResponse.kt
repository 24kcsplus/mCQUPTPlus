package com.nichoyonk.mcqupt.plus.bean

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class CurriculumResponse(
    @SerialName("student_id") val studentId: String,
    @SerialName("student_name") val studentName: String,
    @SerialName("academic_year") val academicYear: String,
    val semester: String,
    @SerialName("week_1_monday") val week1Monday: String,
    val instances: List<CourseInstance>
)

@Serializable
data class CourseInstance(
    val course: String? = null,
    @SerialName("course_id") val courseId: String? = null,
    @SerialName("class_id") val classId: String? = null,
    @SerialName("course_type") val courseType: String? = null,
    val credit: String? = null,
    val teacher: String? = null,
    val week: Int,
    @SerialName("week_str") val weekStr: String? = null,
    val day: Int,
    val periods: List<Int> = emptyList(),
    val date: String,
    @SerialName("start_time") val startTime: String? = null,
    @SerialName("end_time") val endTime: String? = null,
    val location: String? = null,
    val description: String? = null,
    val conflicts: JsonElement? = null,
    val type: String? = null
)
