package com.copper1249.cakoche.data.model

import com.copper1249.cakoche.data.double
import com.copper1249.cakoche.data.int

/**
 * 车况数据。与 iOS CarCore/Models/CarStatus.swift 一致：
 * 原始字典 + 候选键名容错解析，单字段缺失不影响其他字段展示。
 *
 * @param raw 车联网接口 car/data?keys=* 返回的字段字典。
 */
class CarStatus(private val raw: Map<String, Any?>) {

    /** 解析入口（与 iOS CarStatus(jsonObject:) 对齐）。 */
    constructor(jsonObject: Any?) : this((jsonObject as? Map<*, *>)?.mapKeys { it.key.toString() } ?: emptyMap())

    private fun number(vararg keys: String): Double? {
        for (key in keys) {
            val v = raw[key] ?: continue
            when (v) {
                is Number -> return v.toDouble()      // Int/Long/Double/Float 全覆盖
                is String -> v.toDoubleOrNull()?.let { return it }
                is Boolean -> return if (v) 1.0 else 0.0
            }
        }
        return null
    }

    private fun isOne(vararg keys: String): Boolean {
        for (key in keys) {
            val v = raw[key] ?: continue
            when (v) {
                is Number -> return v.toDouble() == 1.0
                is String -> return v == "1" || v.lowercase() == "true"
                is Boolean -> return v
            }
        }
        return false
    }

    private fun hasAny(vararg keys: String): Boolean = keys.any { raw.containsKey(it) }

    val remainingRangeKm: Double? get() = number("remainedOilMile", "remainOilMile", "enduranceMileage", "remainMileage")
    val fuelLeftLiters: Double? get() = number("fuelLeftover", "remainOil", "fuelLeft", "oilLeft")
    val totalOdometerKm: Double? get() = number("totalOdometer", "totalMileage", "totalOdo")
    val batteryVoltage: Double? get() = number("batteryVoltage", "voltage", "batteryVoltageValue")
    val vehicleTempC: Double? get() = number("vehicleTemperature", "outsideTemp", "ambientTemperature")

    // ---- 1.14.6 对齐 iOS CarRemote：补齐车况字段（多候选键容错）----
    /** 车系码（用于按 VIN/车系自动匹配 3D 车模）。 */
    val seriesCode: String? get() = text("seriesCode", "series_code", "vehicleSeriesCode", "carSeriesCode", "series", "modelCode", "vehicleModelCode", "carModelCode")
    val seriesName: String? get() = text("seriesName", "series_name", "vehicleSeriesName", "carSeriesName", "modelName")
    /** 空调设定温度。 */
    val acTempC: Double? get() = number("airConditioningSetTemperature", "acTemp", "acSetTemp")
    /** 上次行程里程 / 油耗。 */
    val lastTripKm: Double? get() = number("igniteCumulativeMileage", "lastTripMileage")
    val lastTripOilLiters: Double? get() = number("igniteCumulativeOil", "lastTripOil")
    /** 百公里油耗 / 车内温度。 */
    val avgOil: Double? get() = number("averageOilConsumption", "avgOil", "oilWear")
    val cabinTempC: Double? get() = number("insideTemperature", "cabinTemperature", "interiorTemp")
    /** 续航（电车）。 */
    val remainPower: Double? get() = number("remainPower", "batteryLevel", "soc")

    private fun text(vararg keys: String): String? {
        for (key in keys) {
            val v = raw[key] ?: continue
            if (v is String && v.isNotBlank()) return v
            if (v is Number) return v.toString()
        }
        return null
    }

    /** 车况原始字段字典（供车况页遍历展示全部字段）。 */
    fun allFields(): Map<String, Any?> = raw

    val tirePressures: List<TirePressure>
        get() = listOf(
            TirePressure("左前", number("lfTyrePressure", "leftFrontTyrePressure")),
            TirePressure("右前", number("rfTyrePressure", "rightFrontTyrePressure")),
            TirePressure("左后", number("lrTyrePressure", "leftRearTyrePressure")),
            TirePressure("右后", number("rrTyrePressure", "rightRearTyrePressure"))
        )

    val doorUnlocked: Boolean
        get() = isOne(
            "leftFrontDoorStatus", "rightFrontDoorStatus", "leftRearDoorStatus",
            "rightRearDoorStatus", "trunk", "hood"
        )

    val windowOpen: Boolean
        get() = isOne(
            "diverWindow", "driverWindow", "leftFrontDoorrWindow",
            "leftFrontDoorWindow", "passengerWindow", "leftRearWindow",
            "rightRearWindow", "window"
        )

    val sunroofOpen: Boolean
        get() = isOne("sunroof", "skyWindow", "dormer")

    /** 逐门逐窗状态（3D 车模联动用）。 */
    val doorsAndWindows: DoorsAndWindows
        get() {
            val s = DoorsAndWindows()
            s.sunroofOpen = sunroofOpen
            val fl = isOne("leftFrontDoorStatus")
            val fr = isOne("rightFrontDoorStatus")
            val rl = isOne("leftRearDoorStatus")
            val rr = isOne("rightRearDoorStatus")
            val tk = isOne("trunk")
            val hd = isOne("hood")
            val perDoorSeen = hasAny("leftFrontDoorStatus", "rightFrontDoorStatus", "leftRearDoorStatus", "rightRearDoorStatus")
            if (perDoorSeen) {
                s.leftFrontDoorUnlocked = fl; s.rightFrontDoorUnlocked = fr
                s.leftRearDoorUnlocked = rl; s.rightRearDoorUnlocked = rr
                s.trunkUnlocked = tk; s.hoodUnlocked = hd
            } else {
                val any = doorUnlocked
                s.leftFrontDoorUnlocked = any; s.rightFrontDoorUnlocked = any
                s.leftRearDoorUnlocked = any; s.rightRearDoorUnlocked = any
                s.trunkUnlocked = any; s.hoodUnlocked = any
            }
            s.hasPerDoorFields = perDoorSeen

            val winFL = isOne("diverWindow", "driverWindow", "leftFrontDoorrWindow", "leftFrontDoorWindow")
            val winFR = isOne("passengerWindow")
            val winRL = isOne("leftRearWindow")
            val winRR = isOne("rightRearWindow")
            val perWindowSeen = hasAny(
                "diverWindow", "driverWindow", "leftFrontDoorrWindow", "leftFrontDoorWindow",
                "passengerWindow", "leftRearWindow", "rightRearWindow"
            )
            if (perWindowSeen) {
                s.leftFrontWindowOpen = winFL; s.rightFrontWindowOpen = winFR
                s.leftRearWindowOpen = winRL; s.rightRearWindowOpen = winRR
            } else {
                val any = windowOpen
                s.leftFrontWindowOpen = any; s.rightFrontWindowOpen = any
                s.leftRearWindowOpen = any; s.rightRearWindowOpen = any
            }
            s.hasPerWindowFields = perWindowSeen
            return s
        }

    val engineRunning: Boolean
        get() {
            val speed = number("vehicleSpeed", "speed") ?: 0.0
            if (speed > 0) return true
            number("fireStatus")?.let { if (it == 2.0) return false }
            number("revolutionSpeed", "engineSpeed", "rpm", "engineRevolution")?.let { rpm ->
                if (rpm >= 16383) return false
                if (rpm > 0) return true
            }
            return (number("engineStatus") ?: 0.0) == 1.0
        }

    val isVehicleStarted: Boolean
        get() {
            if ((number("vehicleSpeed", "speed") ?: 0.0) > 0) return true
            number("engineStatus")?.let { if (it == 1.0) return true }
            number("revolutionSpeed", "engineSpeed", "rpm", "engineRevolution")?.let { rpm ->
                if (rpm < 16383 && rpm > 0) return true
                return false
            }
            number("fireStatus")?.let { return it == 1.0 }
            return false
        }

    val shouldRollWheels: Boolean
        get() = number("vehicleSpeed", "speed")?.let { it > 0 } ?: isVehicleStarted

    val location: Pair<Double, Double>?
        get() {
            val lat = number("latitude", "lat", "LAT", "gpsLatitude") ?: return null
            val lon = number("longitude", "lon", "lng", "LON", "gpsLongitude") ?: return null
            if (kotlin.math.abs(lat) > 0.001 && kotlin.math.abs(lon) > 0.001) return lat to lon
            return null
        }

    val stateFlags: CarStateFlags
        get() = CarStateFlags(
            doorUnlocked = doorUnlocked,
            windowOpen = windowOpen,
            sunroofOpen = sunroofOpen,
            engineRunning = engineRunning
        )

    companion object {
        fun format(value: Double?, unit: String = ""): String {
            if (value == null) return "--"
            val rounded = (value * 10).roundToOneDecimal() / 10
            val text = if (rounded == rounded.toInt().toDouble()) "%.0f".format(rounded)
                       else "%.1f".format(rounded)
            return if (unit.isEmpty()) text else text + unit
        }

        private fun Double.roundToOneDecimal(): Double = kotlin.math.round(this)
    }

    /** 逐门逐窗独立状态（3D 车模与真实车况联动）。 */
    data class DoorsAndWindows(
        var leftFrontDoorUnlocked: Boolean = false,
        var rightFrontDoorUnlocked: Boolean = false,
        var leftRearDoorUnlocked: Boolean = false,
        var rightRearDoorUnlocked: Boolean = false,
        var trunkUnlocked: Boolean = false,
        var hoodUnlocked: Boolean = false,
        var leftFrontWindowOpen: Boolean = false,
        var rightFrontWindowOpen: Boolean = false,
        var leftRearWindowOpen: Boolean = false,
        var rightRearWindowOpen: Boolean = false,
        var sunroofOpen: Boolean = false,
        var hasPerDoorFields: Boolean = false,
        var hasPerWindowFields: Boolean = false
    ) {
        val anyDoorUnlocked: Boolean
            get() = leftFrontDoorUnlocked || rightFrontDoorUnlocked ||
                    leftRearDoorUnlocked || rightRearDoorUnlocked || trunkUnlocked || hoodUnlocked
        val anyWindowOpen: Boolean
            get() = leftFrontWindowOpen || rightFrontWindowOpen ||
                    leftRearWindowOpen || rightRearWindowOpen
    }
}
