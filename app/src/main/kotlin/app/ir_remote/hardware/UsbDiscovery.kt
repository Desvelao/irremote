package app.ir_remote.hardware

import android.content.Context
import android.hardware.usb.UsbManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** A USB device that is plugged in. Seeing it here does not mean the app can use it. */
data class UsbDeviceInfo(val vendorId: Int, val productId: Int, val name: String?)

/** Read-only: lists attached USB devices so a driver can later be written for the right ids. No permission, no I/O. */
@Singleton
class UsbDiscovery @Inject constructor(@ApplicationContext private val context: Context) {
    fun attached(): List<UsbDeviceInfo> {
        val manager = context.getSystemService(Context.USB_SERVICE) as? UsbManager ?: return emptyList()
        return try {
            manager.deviceList.values.map { UsbDeviceInfo(it.vendorId, it.productId, it.productName) }
                .sortedWith(compareBy({ it.vendorId }, { it.productId }))
        } catch (e: SecurityException) {
            emptyList()
        }
    }
}
