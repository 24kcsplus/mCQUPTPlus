package com.nichoyonk.mcqupt.plus.hook

import com.nichoyonk.mcqupt.plus.utils.ComputeWeek

/**
 * description ： 保存应用状态
 * author : 24kcsplus
 * email : 24kcsplus@gmail.com
 * date : 2026/5/13 16:29
 */
object HookState {
    @Volatile
    var currentPage = -1

    @Volatile
    var adjustments: ComputeWeek.AdjustmentResult? = null

    @Volatile
    var stuNum: String? = null
}