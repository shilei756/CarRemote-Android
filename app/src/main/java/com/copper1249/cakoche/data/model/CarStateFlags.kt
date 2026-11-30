package com.copper1249.cakoche.data.model

/**
 * 车况汇总标志（与网页版判定逻辑一致）。
 * 与 iOS CarCore/Models/CarModels.swift 的 CarStateFlags 对齐。
 */
data class CarStateFlags(
    var doorUnlocked: Boolean = false,
    var windowOpen: Boolean = false,
    var sunroofOpen: Boolean = false,
    var engineRunning: Boolean = false
) {
    val summaryText: String
        get() {
            val list = mutableListOf<String>()
            if (doorUnlocked) list.add("车辆已开锁")
            if (windowOpen) list.add("车窗未关")
            if (sunroofOpen) list.add("天窗未关")
            if (engineRunning) list.add("发动机已启动")
            if (list.isEmpty()) return "一切正常"
            if (list.size == 1) return list[0]
            if (list.size == 2) return "${list[0]} · ${list[1]}"
            return "${list[0]} · ${list[1]} 等${list.size}项"
        }
}
