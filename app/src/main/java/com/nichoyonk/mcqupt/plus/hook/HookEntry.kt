package com.nichoyonk.mcqupt.plus.hook

import com.highcapable.yukihookapi.annotation.xposed.InjectYukiHookWithXposed
import com.highcapable.yukihookapi.hook.factory.configs
import com.highcapable.yukihookapi.hook.factory.encase
import com.highcapable.yukihookapi.hook.xposed.proxy.IYukiHookXposedInit

@InjectYukiHookWithXposed
class HookEntry : IYukiHookXposedInit {

    companion object {
        init {
            System.loadLibrary("dexkit")
        }
    }

    override fun onInit() = configs {
        // Your code here.
    }

    override fun onHook() = encase {
        loadApp(
            isExcludeSelf = true, ToastHooker, CurrentPageHooker, StuLessonBeanHooker,
            StartActivityHooker
        )
    }
}