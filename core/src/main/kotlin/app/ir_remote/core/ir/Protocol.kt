package app.ir_remote.core.ir

import app.ir_remote.core.model.ProtocolSignal
import app.ir_remote.core.model.RawSignal

/** One IR protocol with its own encoder and decoder. Protocols are not interchangeable. */
interface IrProtocol {
    val id: String

    /** Null when [signal] has fields this protocol cannot represent. */
    fun encode(signal: ProtocolSignal): RawSignal?

    /** Null when [signal] is not a valid frame of this protocol (wrong timings, carrier or check bits). */
    fun decode(signal: RawSignal): ProtocolSignal?
}

/** Extensible lookup of protocols by id. */
interface ProtocolRegistry {
    fun all(): List<IrProtocol>

    fun find(id: String): IrProtocol?
}

class InMemoryProtocolRegistry(protocols: List<IrProtocol> = emptyList()) : ProtocolRegistry {
    private val byId = protocols.associateBy { it.id }

    override fun all(): List<IrProtocol> = byId.values.toList()

    override fun find(id: String): IrProtocol? = byId[id]
}
