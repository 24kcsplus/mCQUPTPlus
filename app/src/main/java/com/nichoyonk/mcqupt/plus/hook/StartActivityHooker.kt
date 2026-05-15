package com.nichoyonk.mcqupt.plus.hook

import android.content.Intent
import com.highcapable.yukihookapi.hook.entity.YukiBaseHooker
import com.highcapable.yukihookapi.hook.log.YLog
import com.nichoyonk.mcqupt.plus.utils.SafeHook
import org.luckypray.dexkit.DexKitBridge
import java.lang.reflect.Modifier

object StartActivityHooker : YukiBaseHooker() {
    override fun onHook() {
        YLog.info("StartActivityAndWebViewHooker Hooking")
        DexKitBridge.create(appInfo.sourceDir).use { bridge ->
            val results = bridge.findMethod {
                matcher {
                    modifiers = Modifier.PUBLIC or Modifier.FINAL or Modifier.STATIC
                    declaredClass { source = "ServiceManager.android.kt" }
                    paramCount = 2
                }
            }
            YLog.info("startActivity results: $results")

            val startActivityMethod = results.firstOrNull() ?: return
            YLog.info("startActivity found: $startActivityMethod")
            val methodInstance = appClassLoader?.let { startActivityMethod.getMethodInstance(it) }
            methodInstance?.hook {
                before {
                    SafeHook.run("StartActivityAndWebViewHooker") {
                        val implName = args[0] as String
                        YLog.info("startActivity called with implName: $implName")
                        if (implName == "/grades/discover/entry") {
                            YLog.info("intercepting /grades/discover/entry -> ExamScheduleActivity")
                            val intent = Intent().apply {
                                setClassName(
                                    "com.nichoyonk.mcqupt.plus",
                                    "com.nichoyonk.mcqupt.plus.ui.activity.ExamScheduleActivity"
                                )
                                putExtra("stuid", HookState.stuNum ?: "")
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            appContext?.startActivity(intent)
                            resultNull()
                        }
                    }
                }
            }
        }
    }
}
