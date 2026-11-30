package com.copper1249.cakoche.data.model

import com.copper1249.cakoche.data.string

data class CarInfo(val carId: String, val displayName: String) {
    companion object {
        fun parse(from: List<Any>): List<CarInfo> = from.mapNotNull { item ->
            val map = (item as? Map<*, *>)?.mapKeys { it.key.toString() } ?: return@mapNotNull null
            val id = map.string("carId") ?: map.string("carID") ?: map.string("id")
            val name = map.string("carName") ?: map.string("seriesName")
                ?: map.string("modelName") ?: map.string("name") ?: "我的爱车"
            if (!id.isNullOrEmpty()) CarInfo(id, name) else null
        }
    }
}

data class CommandResult(val ok: Boolean, val message: String, val taskId: String? = null)

data class TirePressure(val label: String, val valueKPa: Double?) {
    val isLow: Boolean
        get() = valueKPa?.let { it > 0 && it < 220 } ?: false
}
