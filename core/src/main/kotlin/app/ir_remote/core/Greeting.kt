package app.ir_remote.core

/** Pure Kotlin/JVM, no Android dependencies: put domain rules here so they stay unit-testable. */
object Greeting {
    fun forName(name: String): String = if (name.isBlank()) "Hello" else "Hello, ${name.trim()}"
}
