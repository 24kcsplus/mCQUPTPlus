package com.nichoyonk.mcqupt.plus.hook

import com.highcapable.kavaref.KavaRef.Companion.asResolver
import com.highcapable.yukihookapi.hook.entity.YukiBaseHooker
import com.highcapable.yukihookapi.hook.log.YLog
import com.nichoyonk.mcqupt.plus.utils.ComputeWeek
import com.nichoyonk.mcqupt.plus.utils.SafeHook
import org.luckypray.dexkit.DexKitBridge

/**  
 * description ： Hook StuLessonBean 类
 * author : 24kcsplus
 * email : 24kcsplus@gmail.com
 * date : 2026/5/12 17:48
 */
object StuLessonBeanHooker : YukiBaseHooker() {
    override fun onHook() {
        YLog.info("StuLessonBeanHooker Hooking")
        val bridge = DexKitBridge.create(appInfo.sourceDir)
        val applyMethod = bridge.findMethod {
            matcher {
                declaredClass {
                    usingStrings("当前教务在线不可用")
                }
                name = "apply"
                paramCount = 1
            }
        }.single()
        YLog.info("found applyMethod: $applyMethod")
        val applyMethodInstance = appClassLoader?.let { applyMethod.getMethodInstance(it) }
        applyMethodInstance?.hook {
            before {
                SafeHook.run("StuLessonBeanHooker") {
                    YLog.info("StuLesson get current page: ${HookState.currentPage}")
                    val bean = args[0]
                    val stuNum = bean?.asResolver()?.firstField {
                        name = "stuNum"
                    }?.get() as String

                    if (HookState.adjustments == null) {
                        HookState.adjustments = ComputeWeek().getAdjustments(stuNum)
                        YLog.info("adjustments loaded: ${HookState.adjustments}")
                    }
                    val adj = HookState.adjustments ?: return@before
                    val holidayMap = adj.holidays.associate { it.week to it.hashDay.toSet() }
                    val originalToMakeupDayMap = adj.makeups.associate {
                        Pair(
                            it.originalWeek, it.originalHashDay
                        ) to Pair(
                            it.makeupWeek, it.makeupHashDay
                        )
                    }

                    val dataField = bean.asResolver().firstField {
                        name = "data"
                    }
                    val itemClasses = dataField.get() as List<*>
                    val clonesToAdd = mutableListOf<Any>()

                    itemClasses.forEach { lesson ->
                        val course = lesson?.asResolver()?.firstField {
                            name = "course"
                        }?.get()
                        val teacher = lesson?.asResolver()?.firstField {
                            name = "teacher"
                        }?.get()
                        val classroom = lesson?.asResolver()?.firstField {
                            name = "classroom"
                        }?.get()
                        val lessonHashDayField = lesson?.asResolver()?.firstField {
                            name = "hashDay"
                        }
                        val lessonHashDay = lessonHashDayField?.get() as? Int ?: return@forEach
                        val beginLesson = lesson.asResolver().firstField {
                            name = "beginLesson"
                        }.get()
                        val period = lesson.asResolver().firstField {
                            name = "period"
                        }.get()
                        val weekField = lesson.asResolver().firstField {
                            name = "week"
                        }

                        val currentWeekList = weekField.get() as? List<*> ?: return@forEach
                        // 复制调休课
                        val courseToMakeup = originalToMakeupDayMap.filter { (originalPair, _) ->
                            originalPair.first in currentWeekList && originalPair.second == lessonHashDay
                        }.values
                        if (courseToMakeup.isNotEmpty()) {
                            val clone = deepCopy(lesson)
                            val makeupWeek = courseToMakeup.first().first
                            val makeupHashDay = courseToMakeup.first().second
                            val cloneWeekField = clone.asResolver().firstField {
                                name = "week"
                            }
                            val cloneHashDayField = clone.asResolver().firstField {
                                name = "hashDay"
                            }
                            cloneWeekField.set(listOf(makeupWeek))
                            cloneHashDayField.set(makeupHashDay)
                            clonesToAdd.add(clone)
                            YLog.info("add course: $course week: $makeupWeek hashDay: $makeupHashDay")
                        }


                        // 移除放假周
                        val weeksToRemove =
                            holidayMap.filter { (_, suspendDays) -> lessonHashDay in suspendDays }.keys
                        if (weeksToRemove.isNotEmpty()) {
                            val filtered = currentWeekList.filter { it !in weeksToRemove }
                            if (filtered.size != currentWeekList.size) {
                                weekField.set(filtered)
                                YLog.info("removed weeks $weeksToRemove from [$course] (day=$lessonHashDay)")
                            }
                        }

                        YLog.info("  lesson: $course | $teacher | $classroom | week=${weekField.get()} day=$lessonHashDay begin=$beginLesson period=$period")
                    }
                    dataField.set(itemClasses + clonesToAdd)
                }
            }
        }
    }

    private fun deepCopy(obj: Any, classLoader: ClassLoader? = appClassLoader): Any {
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