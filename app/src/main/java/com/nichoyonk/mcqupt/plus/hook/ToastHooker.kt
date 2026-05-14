package com.nichoyonk.mcqupt.plus.hook

import com.highcapable.yukihookapi.hook.entity.YukiBaseHooker
import com.highcapable.yukihookapi.hook.log.YLog
import java.lang.reflect.Method

/**
 * description ： Hook 掌上重邮的 Toast 工具，供模块复用
 * author : 24kcsplus
 * email : 24kcsplus@gmail.com
 * date : 2026/5/14
 */
object ToastHooker : YukiBaseHooker() {

    private var toastMethod: Method? = null

    fun showToast(text: String) {
        try {
            toastMethod?.invoke(null, text as CharSequence)
        } catch (e: Throwable) {
            YLog.error("ToastHooker showToast failed: ${e.message}")
        }
    }

    override fun onHook() {
        YLog.info("ToastHooker Hooking")
        runCatching {
            val clazz = appClassLoader?.loadClass("com.cyxbs.components.utils.extensions.i0")
            toastMethod = clazz?.getMethod("b", CharSequence::class.java)
            YLog.info("ToastHooker: toast method found")
        }.onFailure {
            YLog.error("ToastHooker: failed to find toast method: ${it.message}")
        }
    }
}
