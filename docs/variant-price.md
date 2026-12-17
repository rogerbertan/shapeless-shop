# Preço da variante

Cada variante tem um `price` obrigatório, enviado ao criar a variante (`POST /api/v1/products/{productId}/variants`) ou junto com o produto. O preço é maior que zero e tem no máximo 2 casas decimais (`10.500` vale, `10.999` não), e é guardado sempre com 2 casas (`49.9` vira `49.90`). Ele aparece no JSON como número e fica gravado no MongoDB como `Decimal128`, sem perder centavos.

`PATCH /api/v1/products/{productId}/variants/{sku}/price` com `{ "price": 39.90 }` troca o preço e responde `200` com a variante atualizada. Preço inválido responde `400`, e produto ou SKU inexistente responde `404`.

Na inicialização, uma migração dá um preço gerado (de `9.90` a `999.90`) a cada variante gravada antes de o preço existir. As que já têm preço não mudam, e reiniciar não altera nada.
