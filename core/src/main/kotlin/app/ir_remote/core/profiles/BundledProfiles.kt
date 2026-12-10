package app.ir_remote.core.profiles

import app.ir_remote.core.model.DeviceCategory
import app.ir_remote.core.model.IrCommand
import app.ir_remote.core.model.ProfileSource
import app.ir_remote.core.model.ProtocolSignal
import app.ir_remote.core.model.RemoteProfile

/** Ids of the commands every TV profile may define. Remote screens show only the ones a profile has. */
object CommandIds {
    const val POWER = "power"
    const val VOLUME_UP = "volume_up"
    const val VOLUME_DOWN = "volume_down"
    const val MUTE = "mute"
    const val CHANNEL_UP = "channel_up"
    const val CHANNEL_DOWN = "channel_down"
    const val UP = "up"
    const val DOWN = "down"
    const val LEFT = "left"
    const val RIGHT = "right"
    const val OK = "ok"
    const val BACK = "back"
    const val HOME = "home"
    const val MENU = "menu"
    const val INPUT = "input"

    fun digit(n: Int) = "digit_$n"
}

private const val TABLE_NOTE = "Codes from published manufacturer code tables, not captured from a remote."

private fun profile(
    id: String,
    category: DeviceCategory = DeviceCategory.TV,
    manufacturer: String,
    model: String?,
    protocol: String,
    address: Long,
    bitLength: Int? = null,
    notes: String,
    codes: Map<String, Long>,
): RemoteProfile = RemoteProfile(
    id = id,
    category = category,
    manufacturer = manufacturer,
    model = model,
    protocol = protocol,
    commands = codes.map { (cmd, code) ->
        IrCommand(cmd, cmd, ProtocolSignal(protocol, address, code, bitLength))
    },
    version = 1,
    source = ProfileSource.BUNDLED,
    notes = "$TABLE_NOTE $notes",
)

private fun digits(vararg codes: Long): Map<String, Long> = codes.withIndex().associate { (i, c) -> CommandIds.digit(i) to c }

/**
 * Profiles shipped with the app. They are data only: the app copies them into the database, where they are searched
 * and used like any other profile. A manufacturer can have several profiles, because models differ.
 */
object BundledProfiles {
    val lgTv = profile(
        id = "lg_tv_nec_04", manufacturer = "LG", model = null, protocol = "nec", address = 0x04L,
        notes = "Most LG TVs use NEC with address 0x04L. Some models use another address.",
        codes = mapOf(
            CommandIds.POWER to 0x08L, CommandIds.VOLUME_UP to 0x02L, CommandIds.VOLUME_DOWN to 0x03L,
            CommandIds.MUTE to 0x09L, CommandIds.CHANNEL_UP to 0x00L, CommandIds.CHANNEL_DOWN to 0x01L,
            CommandIds.UP to 0x40L, CommandIds.DOWN to 0x41L, CommandIds.LEFT to 0x07L, CommandIds.RIGHT to 0x06L,
            CommandIds.OK to 0x44L, CommandIds.BACK to 0x28L, CommandIds.HOME to 0x7CL, CommandIds.MENU to 0x43L,
            CommandIds.INPUT to 0x0BL,
        ) + digits(0x10L, 0x11L, 0x12L, 0x13L, 0x14L, 0x15L, 0x16L, 0x17L, 0x18L, 0x19L),
    )

    val samsungTv = profile(
        id = "samsung_tv_samsung_07", manufacturer = "Samsung", model = null, protocol = "samsung", address = 0x07L,
        notes = "Samsung32 with address 0x07L.",
        codes = mapOf(
            CommandIds.POWER to 0x02L, CommandIds.VOLUME_UP to 0x07L, CommandIds.VOLUME_DOWN to 0x0BL,
            CommandIds.MUTE to 0x0FL, CommandIds.CHANNEL_UP to 0x12L, CommandIds.CHANNEL_DOWN to 0x10L,
            CommandIds.UP to 0x60L, CommandIds.DOWN to 0x61L, CommandIds.LEFT to 0x65L, CommandIds.RIGHT to 0x62L,
            CommandIds.OK to 0x68L, CommandIds.BACK to 0x58L, CommandIds.HOME to 0x79L, CommandIds.INPUT to 0x01L,
        ),
    )

    val sonyTv = profile(
        id = "sony_tv_sirc12_01", manufacturer = "Sony", model = null, protocol = "sony", address = 1, bitLength = 12,
        notes = "Sony SIRC, 12 bits, device 1.",
        codes = mapOf(
            CommandIds.POWER to 0x15L, CommandIds.VOLUME_UP to 0x12L, CommandIds.VOLUME_DOWN to 0x13L,
            CommandIds.MUTE to 0x14L, CommandIds.CHANNEL_UP to 0x10L, CommandIds.CHANNEL_DOWN to 0x11L,
            CommandIds.INPUT to 0x25L,
        ),
    )

    val philipsTv = profile(
        id = "philips_tv_rc5_00", manufacturer = "Philips", model = null, protocol = "rc5", address = 0,
        notes = "RC5, address 0.",
        codes = mapOf(
            CommandIds.POWER to 0x0CL, CommandIds.VOLUME_UP to 0x10L, CommandIds.VOLUME_DOWN to 0x11L,
            CommandIds.MUTE to 0x0DL, CommandIds.CHANNEL_UP to 0x20L, CommandIds.CHANNEL_DOWN to 0x21L,
        ),
    )

    // The profiles below come from the IRDB code tables (github.com/probonopd/irdb, CC0). IRDB lists "device" and
    // "subdevice": NEC with a subdevice is sent here as nec_ext with address = device or (subdevice shl 8).

    val lgSoundBar = profile(
        id = "lg_audio_nec_ext_2c2c", category = DeviceCategory.AUDIO, manufacturer = "LG", model = "Sound bar",
        protocol = "nec_ext", address = 0x2C2CL,
        notes = "IRDB LG Sound Bar, NEC extended, device 44 / subdevice 44.",
        codes = mapOf(
            CommandIds.POWER to 30L, CommandIds.VOLUME_UP to 23L, CommandIds.VOLUME_DOWN to 22L,
            CommandIds.MUTE to 31L, CommandIds.INPUT to 138L,
        ),
    )

    val sonyReceiver = profile(
        id = "sony_audio_sirc12_16", category = DeviceCategory.AUDIO, manufacturer = "Sony", model = "Receiver",
        protocol = "sony", address = 16, bitLength = 12,
        notes = "IRDB Sony Receiver, SIRC 12 bits, device 16. Other Sony receivers use other devices.",
        codes = mapOf(
            CommandIds.POWER to 21L, CommandIds.VOLUME_UP to 18L, CommandIds.VOLUME_DOWN to 19L,
            CommandIds.MUTE to 20L,
        ),
    )

    val epsonProjector = profile(
        id = "epson_projector_nec_ext_5583", category = DeviceCategory.PROJECTOR, manufacturer = "Epson", model = null,
        protocol = "nec_ext", address = 0x5583L,
        notes = "IRDB Epson Projector, NEC extended, device 131 / subdevice 85. Power is a toggle; Input is Source Search; Mute is A/V Mute.",
        codes = mapOf(
            CommandIds.POWER to 144L, CommandIds.INPUT to 140L, CommandIds.MUTE to 147L, CommandIds.MENU to 154L,
            CommandIds.VOLUME_UP to 152L, CommandIds.VOLUME_DOWN to 153L,
            CommandIds.UP to 176L, CommandIds.RIGHT to 177L, CommandIds.DOWN to 178L, CommandIds.LEFT to 179L,
            CommandIds.OK to 133L, CommandIds.BACK to 132L,
        ),
    )

    val optomaProjector = profile(
        id = "optoma_projector_nec_32", category = DeviceCategory.PROJECTOR, manufacturer = "Optoma", model = null,
        protocol = "nec", address = 50L,
        notes = "IRDB Optoma Projector, NEC, device 50. Power sends Power On; this table has no separate toggle.",
        codes = mapOf(
            CommandIds.POWER to 2L, CommandIds.MENU to 14L,
            CommandIds.VOLUME_UP to 17L, CommandIds.VOLUME_DOWN to 20L,
        ),
    )

    val lgBluRay = profile(
        id = "lg_media_player_nec_ext_2d2d", category = DeviceCategory.MEDIA_PLAYER, manufacturer = "LG",
        model = "Blu-ray player", protocol = "nec_ext", address = 0x2D2DL,
        notes = "IRDB LG Blu-Ray, NEC extended, device 45 / subdevice 45.",
        codes = mapOf(
            CommandIds.POWER to 48L, CommandIds.UP to 71L, CommandIds.DOWN to 72L, CommandIds.LEFT to 89L,
            CommandIds.RIGHT to 90L, CommandIds.OK to 88L, CommandIds.BACK to 69L, CommandIds.HOME to 103L,
        ) + digits(68L, 59L, 60L, 61L, 62L, 63L, 64L, 65L, 66L, 67L),
    )

    val sonyBluRay = profile(
        id = "sony_media_player_sirc20_1c5a", category = DeviceCategory.MEDIA_PLAYER, manufacturer = "Sony",
        model = "Blu-ray player", protocol = "sony", address = 0x1C5AL, bitLength = 20,
        notes = "IRDB Sony Bluray player, SIRC 20 bits, device 26 / extended 226. Menu is Top Menu.",
        codes = mapOf(
            CommandIds.POWER to 21L, CommandIds.UP to 57L, CommandIds.DOWN to 58L, CommandIds.LEFT to 59L,
            CommandIds.RIGHT to 60L, CommandIds.OK to 61L, CommandIds.BACK to 67L, CommandIds.HOME to 66L,
            CommandIds.MENU to 44L,
        ) + digits(9L, 0L, 1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L),
    )

    val all: List<RemoteProfile> = listOf(
        lgTv, samsungTv, sonyTv, philipsTv,
        lgSoundBar, sonyReceiver, epsonProjector, optomaProjector, lgBluRay, sonyBluRay,
    )
}
