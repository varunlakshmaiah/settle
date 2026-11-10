package dev.oneos.launcher.data

import android.content.Context
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

interface Torch {
    /** Whether the torch is lit, including when something else lit it. */
    val on: StateFlow<Boolean>

    /** Turns the torch on or off. False if the phone has none or the camera is busy. */
    fun set(on: Boolean): Boolean
}

/**
 * The phone's flash as a torch. Android's torch switch needs no camera permission and opens no
 * camera, so the rule that the launcher holds no camera permission still stands (5.6).
 */
class AndroidTorch(context: Context) : Torch {

    private val cameras = context.getSystemService(CameraManager::class.java)
    private val flashCamera: String? by lazy {
        try {
            cameras.cameraIdList.firstOrNull {
                cameras.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (e: CameraAccessException) {
            null
        }
    }

    override val on = MutableStateFlow(false)

    init {
        cameras.registerTorchCallback(
            object : CameraManager.TorchCallback() {
                override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                    if (cameraId == flashCamera) on.value = enabled
                }
            },
            null,
        )
    }

    override fun set(on: Boolean): Boolean = try {
        flashCamera?.let { cameras.setTorchMode(it, on) } != null
    } catch (e: CameraAccessException) {
        false
    } catch (e: IllegalArgumentException) {
        false
    }
}
