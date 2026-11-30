package com.copper1249.cakoche.ui

import com.copper1249.cakoche.storage.SharedStore

/**
 * CAKOCHE 全系 12 款长安官方 GLB 车模（与 iOS CakocheCarModels.swift 逐值对齐）。
 * 车模资产与正式版「我的爱车」同源，均为带 Int_P 内饰节点的真 3D 模型。
 */
data class CakocheModel(
    val id: String,
    val name: String,
    val group: String,
    val tankL: Double,
    val fullInterior: Boolean = false
) {
    val glb: String get() = "$id.glb"
}

object CakocheModels {
    val all: List<CakocheModel> = listOf(
        CakocheModel("c211", "逸动 PLUS", "轿车", 53.0, fullInterior = true),
        CakocheModel("c589", "逸达 / 三代逸动", "轿车", 53.0),
        CakocheModel("c281", "UNI-V", "轿车", 51.0),
        CakocheModel("c281phev", "UNI-V 智电 iDD", "新能源", 45.0),
        CakocheModel("s311", "CS75 PLUS 二代", "SUV", 58.0, fullInterior = true),
        CakocheModel("s311mca", "CS75 PLUS 改款", "SUV", 58.0),
        CakocheModel("s311mca1phev", "CS75 PLUS 三代 iDD", "新能源", 58.0),
        CakocheModel("s203", "CS55 PLUS", "SUV", 55.0),
        CakocheModel("s203phev", "CS55 PLUS 智电", "新能源", 55.0),
        CakocheModel("s202", "UNI-T", "SUV", 55.0),
        CakocheModel("cd569", "UNI-K", "SUV", 56.0),
        CakocheModel("c236", "深蓝 SL03", "新能源", 45.0)
    )

    var selectedID: String
        get() {
            val saved = SharedStore.loadSelectedModel()
            return if (all.any { it.id == saved }) saved else "c211"
        }
        set(value) { SharedStore.saveSelectedModel(value) }

    val selected: CakocheModel
        get() = all.firstOrNull { it.id == selectedID } ?: all[0]

    /** 座舱模型：只有完整分件座舱的车型用自己，其余统一借白逸动 c211 完整内饰。 */
    fun cockpitGLB(model: CakocheModel): String =
        if (model.fullInterior) model.glb else "c211.glb"
}
