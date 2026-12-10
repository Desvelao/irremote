package app.ir_remote.core.model

/** Open set of categories: a new one is just a new id, so the IR engine never changes for it. */
@JvmInline
value class DeviceCategory(val id: String) {
    companion object {
        val TV = DeviceCategory("tv")
        val AIR_CONDITIONER = DeviceCategory("air_conditioner")
        val AUDIO = DeviceCategory("audio")
        val PROJECTOR = DeviceCategory("projector")
        val FAN = DeviceCategory("fan")
        val SET_TOP_BOX = DeviceCategory("set_top_box")
        val MEDIA_PLAYER = DeviceCategory("media_player")
        val GENERIC = DeviceCategory("generic")
    }
}

/** A room of the home ("Living room"). Named HomeRoom to avoid a clash with the Room library. */
data class HomeRoom(val id: String, val name: String, val sortOrder: Int = 0)

data class Device(
    val id: String,
    val name: String,
    val category: DeviceCategory,
    val manufacturer: String? = null,
    val model: String? = null,
    val roomId: String? = null,
    val profileId: String? = null,
    val createdAt: Long,
)

/** Where a profile came from, for the future online database and community contributions. */
enum class ProfileSource { BUNDLED, USER_CREATED, IMPORTED, LEARNED }

/** A named command of a profile. [signal] is what gets transmitted. */
data class IrCommand(
    val id: String,
    val name: String,
    val signal: IrSignal,
    val notes: String? = null,
)

data class RemoteProfile(
    val id: String,
    val category: DeviceCategory,
    val manufacturer: String? = null,
    val model: String? = null,
    val protocol: String? = null,
    val commands: List<IrCommand> = emptyList(),
    val version: Int = 1,
    val source: ProfileSource = ProfileSource.USER_CREATED,
    val notes: String? = null,
)

/** How far decoding of a captured signal got. The raw data is kept in every case. */
enum class DecodingStatus { DECODED, PARTIAL, UNKNOWN_PROTOCOL, FAILED }

data class LearnedSignal(
    val id: String,
    val deviceId: String,
    val commandId: String,
    val capturedAt: Long,
    val raw: RawSignal,
    val protocol: String? = null,
    val decodingStatus: DecodingStatus = DecodingStatus.UNKNOWN_PROTOCOL,
    val receiverInfo: String? = null,
)
