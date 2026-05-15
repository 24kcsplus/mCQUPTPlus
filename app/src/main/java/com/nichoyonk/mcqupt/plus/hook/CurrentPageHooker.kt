package com.nichoyonk.mcqupt.plus.hook

import com.highcapable.kavaref.KavaRef.Companion.resolve
import com.highcapable.yukihookapi.hook.entity.YukiBaseHooker
import com.highcapable.yukihookapi.hook.log.YLog
import org.luckypray.dexkit.DexKitBridge

/**  
 * description ： 获取当前是第几页的 Hooker，目前可能没什么用
 * author : 24kcsplus
 * email : 24kcsplus@gmail.com
 * date : 2026/5/12 17:27
 */
object CurrentPageHooker : YukiBaseHooker(){
    override fun onHook() {
        YLog.info(msg = "CurrentPageHooker Hooking")
        DexKitBridge.create(appInfo.sourceDir).use { bridge ->
            val AbstractHeaderCourseVpFragment = bridge.findClass {
                searchPackages("ib")
                matcher {
                    methods {
                        count = 3
                        add {
                            params {
                                add {
                                    type {
                                        className = "int"
                                    }
                                }
                                add {
                                    type {
                                        className = "int"
                                    }
                                }
                                add {
                                    type {
                                        className = "float"
                                    }
                                }
                            }
                        }
                        add {
                            params {
                                add {
                                    type {
                                        className = "int"
                                    }
                                }
                            }
                        }
                    }
                }
            }
            YLog.info("found AbstractHeaderCourseVpFragment: $AbstractHeaderCourseVpFragment")
            val onPageSelected = bridge.findMethod {
                searchInClass(AbstractHeaderCourseVpFragment)
                matcher {
                    params {
                        add {
                            type {
                                className("int")
                            }
                        }
                    }
                }
            }.single()
            YLog.info("found onPageSelected: $onPageSelected")
            runCatching {
                val numClazz = onPageSelected.className.toClass()
                val targetOnPageSelected = numClazz.resolve().firstMethod {
                    name = onPageSelected.methodName
                }
                targetOnPageSelected.hook {
                    before {
                        YLog.info("onPageSelected args: ${args.toList()}")
                        HookState.currentPage = args[0] as Int
                    }
                }
            }.onFailure {
                YLog.error(msg = "error: $it")
            }
        }
    }
}