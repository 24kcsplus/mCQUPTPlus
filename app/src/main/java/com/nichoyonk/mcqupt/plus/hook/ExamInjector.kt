package com.nichoyonk.mcqupt.plus.hook

import com.highcapable.kavaref.KavaRef.Companion.asResolver
import com.highcapable.yukihookapi.hook.log.YLog
import com.nichoyonk.mcqupt.plus.bean.ExamScheduleResponse
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import kotlin.math.abs

object ExamInjector {

    private data class LessonTime(val startH: Int, val startM: Int, val endH: Int, val endM: Int)

    private val lessonTimes = listOf(
        LessonTime(8, 0, 8, 45),     // 1
        LessonTime(8, 55, 9, 40),    // 2
        LessonTime(10, 15, 11, 0),   // 3
        LessonTime(11, 10, 11, 55),  // 4
        LessonTime(14, 0, 14, 45),   // 5
        LessonTime(14, 55, 15, 40),  // 6
        LessonTime(16, 15, 17, 0),   // 7
        LessonTime(17, 10, 17, 55),  // 8
        LessonTime(19, 0, 19, 45),   // 9
        LessonTime(19, 55, 20, 40),  // 10
        LessonTime(20, 50, 21, 35),  // 11
        LessonTime(21, 45, 22, 30)   // 12
    )

    data class ParsedExamTime(val week: Int, val hashDay: Int, val beginLesson: Int, val period: Int)

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    fun injectExams(
        stuNum: String,
        templateLesson: Any?,
        classLoader: ClassLoader?,
        clonesToAdd: MutableList<Any>
    ) {
        if (templateLesson == null) return

        val request = Request.Builder()
            .url("http://jwzxm.cqupt.edu.cn/mjwzx2022/ks/data/json_stuKsap.php?xh=$stuNum")
            .build()

        val response = client.newCall(request).execute()
        if (!response.isSuccessful) {
            YLog.error("考试 API 请求失败: ${response.code}")
            return
        }
        val body = response.body.string()
        response.close()

        val result = json.decodeFromString<ExamScheduleResponse>(body)
        if (result.code != 0) {
            YLog.error("考试 API 返回错误: code=${result.code} ${result.info}")
            return
        }

        result.data.forEach { exam ->
            runCatching {
                val parsed = parseTime(exam.ksTime) ?: return@forEach
                val clone = deepCopy(templateLesson, classLoader)
                val resolver = clone.asResolver()

                resolver.firstField { name = "course" }.set("[${exam.ksType}] ${exam.kcmc}")
                resolver.firstField { name = "teacher" }.set("考试")
                resolver.firstField { name = "classroom" }.set(exam.classroom)
                resolver.firstField { name = "hashDay" }.set(parsed.hashDay)
                resolver.firstField { name = "beginLesson" }.set(parsed.beginLesson)
                resolver.firstField { name = "period" }.set(parsed.period)
                resolver.firstField { name = "week" }.set(listOf(parsed.week))
                resolver.firstField { name = "rawWeek" }.set(exam.ksTime)

                clonesToAdd.add(clone)
                YLog.info("注入考试: [${exam.ksType}] ${exam.kcmc} week=${parsed.week} day=${parsed.hashDay} lesson=${parsed.beginLesson}-${parsed.beginLesson + parsed.period - 1}")
            }.onFailure {
                YLog.error("构造考试项失败: ${exam.kcmc}", it)
            }
        }
    }

    private fun parseTime(ksTime: String): ParsedExamTime? {
        val regex = Regex("""(\d+)周 星期(\d+) (\d{1,2}):(\d{2})-(\d{1,2}):(\d{2})""")
        val match = regex.find(ksTime) ?: return null
        val (weekStr, dayStr, sh, sm, eh, em) = match.destructured

        val week = weekStr.toInt()
        val hashDay = dayStr.toInt() - 1
        val startMin = sh.toInt() * 60 + sm.toInt()
        val endMin = eh.toInt() * 60 + em.toInt()

        var bestStartLesson = 0
        var bestStartDiff = Int.MAX_VALUE
        for ((i, lt) in lessonTimes.withIndex()) {
            val diff = abs(startMin - (lt.startH * 60 + lt.startM))
            if (diff < bestStartDiff) {
                bestStartDiff = diff
                bestStartLesson = i + 1
            }
        }

        // 取前一节，除非考试时间在课间/午休/晚休内
        val inBreak = startMin in 580..614 || startMin in 720..839 ||
                startMin in 940..974 || startMin in 1080..1139
        if (!inBreak) {
            bestStartLesson = (bestStartLesson - 1).coerceAtLeast(1)
        }

        var bestEndLesson = 0
        var bestEndDiff = Int.MAX_VALUE
        for ((i, lt) in lessonTimes.withIndex()) {
            val diff = abs(endMin - (lt.endH * 60 + lt.endM))
            if (diff < bestEndDiff) {
                bestEndDiff = diff
                bestEndLesson = i + 1
            }
        }

        val period = (bestEndLesson - bestStartLesson + 1).coerceAtLeast(1)
        return ParsedExamTime(week, hashDay, bestStartLesson, period)
    }

    fun deepCopy(obj: Any, classLoader: ClassLoader?): Any {
        val baos = java.io.ByteArrayOutputStream()
        java.io.ObjectOutputStream(baos).use { it.writeObject(obj) }
        val bais = java.io.ByteArrayInputStream(baos.toByteArray())
        val ois = object : java.io.ObjectInputStream(bais) {
            override fun resolveClass(desc: java.io.ObjectStreamClass): Class<*> {
                return Class.forName(desc.name, false, classLoader)
            }
        }
        return ois.readObject()
    }
}
