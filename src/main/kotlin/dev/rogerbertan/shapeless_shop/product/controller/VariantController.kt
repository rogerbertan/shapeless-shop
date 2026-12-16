package dev.rogerbertan.shapeless_shop.product.controller

import dev.rogerbertan.shapeless_shop.product.domain.Variant
import dev.rogerbertan.shapeless_shop.product.dto.AdjustStockRequest
import dev.rogerbertan.shapeless_shop.product.dto.UpdatePriceRequest
import dev.rogerbertan.shapeless_shop.product.dto.VariantRequest
import dev.rogerbertan.shapeless_shop.product.service.VariantService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/products/{productId}/variants")
class VariantController(private val service: VariantService) {

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun add(@PathVariable productId: String, @Valid @RequestBody request: VariantRequest): Variant =
        service.add(productId, request.toVariant())

    @PatchMapping("/{sku}/stock")
    fun adjustStock(
        @PathVariable productId: String,
        @PathVariable sku: String,
        @Valid @RequestBody request: AdjustStockRequest,
    ): Variant = service.adjustStock(productId, sku, request.quantity)

    @PatchMapping("/{sku}/price")
    fun updatePrice(
        @PathVariable productId: String,
        @PathVariable sku: String,
        @Valid @RequestBody request: UpdatePriceRequest,
    ): Variant = service.updatePrice(productId, sku, request.price)
}
