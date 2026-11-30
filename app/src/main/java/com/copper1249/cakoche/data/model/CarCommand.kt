package com.copper1249.cakoche.data.model

/**
 * 控车指令。指令码与车联网开放平台一致（网页版同款）。
 * 与 iOS CarCore/Models/CarModels.swift 的 CarCommand 对齐。
 */
enum class CarCommand(val rawValue: String) {
    FlashLight("FlashLight"),
    UnLockDoor("UnLockDoor"),
    LockDoor("LockDoor"),
    OneKeyLock("OneKeyLock"),
    Whistle("Whistle"),
    RemoteSearchCar("RemoteSearchCar"),
    OpenEngine("OpenEngine"),
    CloseEngine("CloseEngine"),
    OpenWindow("OpenWindow"),
    CloseWindow("CloseWindow"),
    WindowSlit("WindowSlit"),
    CloseDormer("CloseDormer"),
    SkyWindowLiftUp("SkyWindowLiftUp"),
    OpenAir("openair"),
    CloseAir("closeair");

    /** 开放平台（newAC）使用的指令名：必须用驼峰，否则网关返回 40001。 */
    val openPlatformCmd: String
        get() = when (this) {
            OpenAir -> "openAir"
            CloseAir -> "closeAir"
            UnLockDoor -> "unlock"
            LockDoor -> "lock"
            OpenEngine -> "startEngine"
            CloseEngine -> "stopEngine"
            OpenWindow -> "openWindow"
            CloseWindow -> "closeWindow"
            else -> rawValue
        }

    val displayName: String
        get() = when (this) {
            FlashLight -> "闪灯"
            UnLockDoor -> "开锁"
            LockDoor -> "闭锁"
            OneKeyLock -> "一键闭锁"
            Whistle -> "鸣笛"
            RemoteSearchCar -> "寻车"
            OpenEngine -> "点火"
            CloseEngine -> "熄火"
            OpenWindow -> "开窗"
            CloseWindow -> "关窗"
            WindowSlit -> "留缝"
            CloseDormer -> "关天窗"
            SkyWindowLiftUp -> "天窗上升"
            OpenAir -> "空调开"
            CloseAir -> "空调关"
        }

    /** 对应 Material 图标名（iOS 用 SF Symbols，安卓用 Material Icons）。 */
    val materialIcon: String
        get() = when (this) {
            FlashLight -> "flashlight_on"
            UnLockDoor -> "lock_open"
            LockDoor -> "lock"
            OneKeyLock -> "lock"
            Whistle -> "campaign"
            RemoteSearchCar -> "search"
            OpenEngine -> "local_fire_department"
            CloseEngine -> "stop_circle"
            OpenWindow -> "air"
            CloseWindow -> "arrow_downward"
            WindowSlit -> "air"
            CloseDormer -> "wb_sunny"
            SkyWindowLiftUp -> "wb_sunny"
            OpenAir -> "ac_unit"
            CloseAir -> "ac_unit"
        }

    /** 高危操作（语音/快捷执行前应提醒）。 */
    val isDangerous: Boolean
        get() = this in listOf(UnLockDoor, LockDoor, OneKeyLock, OpenEngine, CloseEngine)

    companion object {
        fun from(raw: String?): CarCommand? = entries.firstOrNull { it.rawValue == raw }

        val primaryCommands: List<CarCommand> =
            listOf(FlashLight, UnLockDoor, OneKeyLock, LockDoor, Whistle)

        val extraCommands: List<CarCommand> = listOf(
            RemoteSearchCar, OpenEngine, CloseEngine,
            OpenWindow, CloseWindow, CloseDormer,
            SkyWindowLiftUp, WindowSlit, OpenAir, CloseAir
        )
    }
}
