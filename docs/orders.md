# Pedidos

`POST /api/v1/orders`

```json
{ "items": [{ "productId": "...", "sku": "CAM-AZ-M", "quantity": 2 }] }
```

- Responde `201` com o pedido: `id`, `items` (`productId`, `productName`, `sku`, `unitPrice`, `quantity`, `subtotal`), `total` e `createdAt`. Nome, preço, subtotal e total enviados pelo cliente são ignorados.
- Cada item baixa o estoque da variante. Se um item falha, nada é gravado e nenhum estoque muda, nem o dos itens que tinham estoque.
- Lista vazia, item sem `productId` ou `sku`, `quantity` menor que 1 ou o mesmo `productId` + `sku` em dois itens respondem `400`. Produto ou SKU inexistente responde `404`, e estoque insuficiente responde `409`.

`GET /api/v1/orders/{orderId}` devolve o pedido (`404` se não existe). `GET /api/v1/orders` lista os pedidos do mais recente para o mais antigo, sem paginação.

## Snapshot: por que o pedido copia nome e preço

O pedido guarda uma cópia do nome do produto e do preço da variante no momento da compra. Se o preço ou o nome mudar depois, ou se o produto for apagado, o pedido continua mostrando o que o cliente pagou, e a consulta nem lê a coleção `products`.

A review faz o contrário: guarda só o `productId` e o produto mantém um resumo. Lá a referência é a escolha certa, porque a review sempre fala do produto atual. No pedido o certo é copiar, porque o valor de uma compra não pode mudar sozinho.

## Transação

A baixa de estoque de todos os itens e a gravação do pedido acontecem numa transação do MongoDB, que exige um replica set. O `compose.yaml` sobe o MongoDB como replica set de um nó, na porta fixa `27017` e sem senha, e os testes usam o `MongoDBContainer` com `withReplicaSet()`.

Quando dois pedidos da mesma variante chegam juntos, o MongoDB recusa um deles com um conflito de escrita marcado como `TransientTransactionError`. O serviço repete a transação inteira nesse caso, com até 10 novas tentativas.
