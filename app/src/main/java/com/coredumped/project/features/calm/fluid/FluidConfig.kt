package com.coredumped.project.features.calm.fluid

import android.app.ActivityManager
import android.content.Context
import android.util.Log

private const val TAG = "FluidConfig"

enum class DeviceTier {
    LOW,
    MEDIUM,
    HIGH
}

data class FluidConfig(
    val simResolution: Int = 128,
    val dyeResolution: Int = 512,
    val densityDissipation: Float = 1.65f,
    val velocityDissipation: Float = 0.2f,
    val pressure: Float = 0.8f,
    val pressureIterations: Int = 20,
    val curl: Float = 30f,
    val splatRadius: Float = 0.25f,
    val splatForce: Float = 6000f,
    val shading: Boolean = true,
    val colorful: Boolean = true,
    val colorUpdateSpeed: Float = 10f,
    val backColorR: Float = 0f,
    val backColorG: Float = 0f,
    val backColorB: Float = 0f,
    val bloom: Boolean = true,
    val bloomIterations: Int = 8,
    val bloomResolution: Int = 256,
    val bloomIntensity: Float = 0.20f,
    val bloomThreshold: Float = 0.75f,
    val bloomSoftKnee: Float = 0.7f,
    val sunrays: Boolean = true,
    val sunraysResolution: Int = 196,
    val sunraysWeight: Float = 0.40f
)

private val HIGH_END_GPU_REGEX = Regex(
    """adreno.*(650|660|[78]\d{2})|mali-g(77|78|710|715|720)|immortalis|xclipse"""
)
private val LOW_END_GPU_REGEX = Regex(
    """adreno.*([345]\d{2})|mali-(4\d{2}|t\d{3})|swiftshader|llvmpipe"""
)

fun detectDeviceTier(context: Context, glRenderer: String): DeviceTier {
    val renderer = glRenderer.lowercase()
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    activityManager?.getMemoryInfo(memInfo)

    val totalMemGb = if (memInfo.totalMem > 0L) {
        memInfo.totalMem.toDouble() / (1024.0 * 1024.0 * 1024.0)
    } else {
        4.0
    }
    val isLowRam = activityManager?.isLowRamDevice == true

    Log.d(
        TAG,
        "Device Memory: ${"%.2f".format(totalMemGb)} GB, isLowRam: $isLowRam, Renderer: $renderer"
    )

    if (!isLowRam && totalMemGb >= 6.0 && HIGH_END_GPU_REGEX.containsMatchIn(renderer)) {
        Log.d(TAG, "Device Tier: HIGH")
        return DeviceTier.HIGH
    }

    if (isLowRam || totalMemGb <= 3.0 || LOW_END_GPU_REGEX.containsMatchIn(renderer)) {
        Log.d(TAG, "Device Tier: LOW")
        return DeviceTier.LOW
    }

    Log.d(TAG, "Device Tier: MEDIUM")
    return DeviceTier.MEDIUM
}

fun createConfigForDevice(
    context: Context,
    glRenderer: String,
    supportLinearFiltering: Boolean
): FluidConfig {
    val base = when (detectDeviceTier(context, glRenderer)) {
        DeviceTier.HIGH -> FluidConfig(
            simResolution = 128,
            dyeResolution = 1024,
            pressureIterations = 20,
            shading = true,
            bloom = true,
            sunrays = true
        )
        DeviceTier.MEDIUM -> FluidConfig(
            simResolution = 64,
            dyeResolution = 512,
            pressureIterations = 15,
            shading = true,
            bloom = true,
            sunrays = true
        )
        DeviceTier.LOW -> FluidConfig(
            simResolution = 64,
            dyeResolution = 384,
            pressureIterations = 12,
            shading = true,
            bloom = false,
            sunrays = false
        )
    }

    return if (!supportLinearFiltering) {
        base.copy(
            dyeResolution = minOf(base.dyeResolution, 512),
            shading = false,
            bloom = false,
            sunrays = false
        )
    } else {
        base
    }
}
