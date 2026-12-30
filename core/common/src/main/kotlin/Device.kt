package dev.builderapp

data class Device(val abi: String, val api: Int, val free: Long, val memory: Long) {
    fun blocker(project: Boolean, release: Boolean, reserveMiB: Int): Blocker? = when {
        project -> Blocker.NO_SANDBOX
        release -> Blocker.NO_RELEASE
        api < 26 || abi != "arm64-v8a" -> Blocker.DEVICE
        free < reserveMiB * 1048576L || memory < 128 * 1048576L -> Blocker.RESOURCES
        else -> null
    }
}

enum class Blocker { NO_SANDBOX, NO_RELEASE, DEVICE, RESOURCES }
