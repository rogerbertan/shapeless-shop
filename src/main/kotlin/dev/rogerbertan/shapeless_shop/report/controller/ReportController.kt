package dev.rogerbertan.shapeless_shop.report.controller

import dev.rogerbertan.shapeless_shop.report.domain.ProductSales
import dev.rogerbertan.shapeless_shop.report.domain.TypeAveragePrice
import dev.rogerbertan.shapeless_shop.report.service.ReportService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/reports")
class ReportController(private val service: ReportService) {

    @GetMapping("/average-price-by-type")
    fun averagePriceByType(): List<TypeAveragePrice> = service.averagePriceByType()

    @GetMapping("/sales-by-product")
    fun salesByProduct(): List<ProductSales> = service.salesByProduct()
}
