package com.nichoyonk.mcqupt.plus.utils

import com.highcapable.yukihookapi.hook.log.YLog
import com.nichoyonk.mcqupt.plus.hook.ToastHooker
import de.robv.android.xposed.XposedBridge

object SafeHook {

    inline fun run(tag: String, block: () -> Unit) {
        try {
            block()
        } catch (e: Throwable) {
            YLog.error("[$tag] ${e.message}", e)
            ToastHooker.showToast("模块出现错误，请查看日志")
        }
    }
}
