package dev.rogerbertan.shapeless_shop.report.service

import dev.rogerbertan.shapeless_shop.report.domain.ProductSales
import dev.rogerbertan.shapeless_shop.report.domain.TypeAveragePrice
import dev.rogerbertan.shapeless_shop.report.domain.TypeName
import dev.rogerbertan.shapeless_shop.report.repository.ReportRepository
import org.springframework.stereotype.Service

@Service
class ReportService(private val repository: ReportRepository) {

    fun averagePriceByType(): List<TypeAveragePrice> =
        repository.averagePriceByType().map { it.copy(type = TypeName.capitalize(it.type)) }

    fun salesByProduct(): List<ProductSales> = repository.salesByProduct()
}
