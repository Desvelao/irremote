package app.ir_remote.core.ir

import app.ir_remote.core.ir.protocols.Jvc
import app.ir_remote.core.ir.protocols.Mitsubishi
import app.ir_remote.core.ir.protocols.Nec
import app.ir_remote.core.ir.protocols.NecExtended
import app.ir_remote.core.ir.protocols.Panasonic
import app.ir_remote.core.ir.protocols.Pioneer
import app.ir_remote.core.ir.protocols.Rc5
import app.ir_remote.core.ir.protocols.Rc6
import app.ir_remote.core.ir.protocols.Samsung
import app.ir_remote.core.ir.protocols.Sony

/** Every protocol the app can encode and decode. Air-conditioner protocols need a state model and come later. */
fun defaultProtocolRegistry(): ProtocolRegistry =
    InMemoryProtocolRegistry(listOf(Nec, NecExtended, Samsung, Sony, Rc5, Rc6, Panasonic, Jvc, Pioneer, Mitsubishi))
