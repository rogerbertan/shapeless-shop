package dev.rogerbertan.shapeless_shop.report.domain

object TypeName {

    fun capitalize(raw: String): String = raw.lowercase().replaceFirstChar { it.titlecase() }
}
