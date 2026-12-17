# shapeless-shop

## Busca por atributo

`GET /api/v1/products?attr=<nome>&op=<comparação>&value=<inteiro>` lista os produtos com um atributo numérico que atende à comparação.

| `op`  | Significado |
|-------|-------------|
| `eq`  | igual |
| `gt`  | maior que |
| `gte` | maior ou igual |
| `lt`  | menor que |
| `lte` | menor ou igual |

Exemplo: `GET /api/v1/products?attr=ram&op=gte&value=8`.

- Nome e valor são conferidos no **mesmo** atributo: um produto com `ram = 4` e `armazenamento = 128` não aparece em `ram >= 8`.
- O nome não diferencia maiúsculas de minúsculas (`RAM` encontra `ram`).
- Atributos com valor de texto, atributos das variantes e a unidade (`unit`) são ignorados.
- Sem paginação. Parâmetro ausente ou inválido responde `400` (Problem Details).

## Reviews

As reviews ficam na coleção `reviews`, separada de `products`, e cada uma aponta para o produto pelo `productId`. O produto guarda só o resumo `rating` (`avg` e `count`), então o documento dele não cresce com o número de reviews.

### Criar uma review

`POST /api/v1/products/{productId}/reviews`

```json
{ "author": "ana", "rating": 4, "comment": "Ótima camiseta" }
```

- `author` é obrigatório (texto livre, sem login). `rating` é um inteiro de 1 a 5. `comment` é opcional e pode ser vazio.
- Responde `201` com a review criada (`id`, `productId`, `author`, `rating`, `comment`, `createdAt`). O `createdAt` é definido pelo servidor.
- Cada autor avalia um produto uma única vez: `ana`, `Ana`, ` ANA ` e `Aná` são o mesmo autor, e a segunda review responde `409`. O mesmo autor pode avaliar produtos diferentes.
- Produto inexistente responde `404`. Corpo inválido responde `400`. Todos os erros vêm em Problem Details.

### Listar as reviews

`GET /api/v1/products/{productId}/reviews` responde `200` com as reviews do produto, da mais recente para a mais antiga, sem paginação. Produto sem reviews devolve lista vazia, e produto inexistente responde `404`.

### Resumo no produto

Ao salvar uma review, o sistema atualiza `rating.count` e `rating.avg` do produto em uma única operação atômica, então envios simultâneos não perdem contagem. A média é arredondada para 1 casa decimal (`4.3`) a partir da soma real das notas. Um produto sem reviews não tem o campo `rating`, e um `rating` enviado ao criar o produto é ignorado.

O MongoDB arredonda empates para o par mais próximo (`4.25` vira `4.2`).

Se a atualização do resumo falhar depois de a review ser gravada, a review fica salva, o `POST` responde `201` e o erro vai para o log. O resumo fica defasado, e não há correção automática.

## Preço da variante

Cada variante tem um `price` obrigatório, enviado ao criar a variante (`POST /api/v1/products/{productId}/variants`) ou junto com o produto. O preço é maior que zero e tem no máximo 2 casas decimais (`10.500` vale, `10.999` não), e é guardado sempre com 2 casas (`49.9` vira `49.90`). Ele aparece no JSON como número e fica gravado no MongoDB como `Decimal128`, sem perder centavos.

`PATCH /api/v1/products/{productId}/variants/{sku}/price` com `{ "price": 39.90 }` troca o preço e responde `200` com a variante atualizada. Preço inválido responde `400`, e produto ou SKU inexistente responde `404`.

Na inicialização, uma migração dá um preço gerado (de `9.90` a `999.90`) a cada variante gravada antes de o preço existir. As que já têm preço não mudam, e reiniciar não altera nada.

## Pedidos

`POST /api/v1/orders`

```json
{ "items": [{ "productId": "...", "sku": "CAM-AZ-M", "quantity": 2 }] }
```

- Responde `201` com o pedido: `id`, `items` (`productId`, `productName`, `sku`, `unitPrice`, `quantity`, `subtotal`), `total` e `createdAt`. Nome, preço, subtotal e total enviados pelo cliente são ignorados.
- Cada item baixa o estoque da variante. Se um item falha, nada é gravado e nenhum estoque muda, nem o dos itens que tinham estoque.
- Lista vazia, item sem `productId` ou `sku`, `quantity` menor que 1 ou o mesmo `productId` + `sku` em dois itens respondem `400`. Produto ou SKU inexistente responde `404`, e estoque insuficiente responde `409`.

`GET /api/v1/orders/{orderId}` devolve o pedido (`404` se não existe). `GET /api/v1/orders` lista os pedidos do mais recente para o mais antigo, sem paginação.

### Snapshot: por que o pedido copia nome e preço

O pedido guarda uma cópia do nome do produto e do preço da variante no momento da compra. Se o preço ou o nome mudar depois, ou se o produto for apagado, o pedido continua mostrando o que o cliente pagou, e a consulta nem lê a coleção `products`.

A review faz o contrário: guarda só o `productId` e o produto mantém um resumo. Lá a referência é a escolha certa, porque a review sempre fala do produto atual. No pedido o certo é copiar, porque o valor de uma compra não pode mudar sozinho.

### Transação

A baixa de estoque de todos os itens e a gravação do pedido acontecem numa transação do MongoDB, que exige um replica set. O `compose.yaml` sobe o MongoDB como replica set de um nó, na porta fixa `27017` e sem senha, e os testes usam o `MongoDBContainer` com `withReplicaSet()`.

Quando dois pedidos da mesma variante chegam juntos, o MongoDB recusa um deles com um conflito de escrita marcado como `TransientTransactionError`. O serviço repete a transação inteira nesse caso, com até 10 novas tentativas.

## Relatórios

Os dois relatórios são somente leitura, calculados por uma aggregation no MongoDB a cada requisição. Não têm filtro nem paginação, e respondem `200` com lista vazia quando não há dados.

### Preço médio por tipo

`GET /api/v1/reports/average-price-by-type` devolve uma entrada por tipo de produto: `type`, `averagePrice` e `productCount`.

- Cada produto pesa igual: primeiro calcula-se a média de preço das variantes do produto (com ou sem estoque), depois a média entre os produtos do tipo. Dois produtos de `camiseta`, um com variantes de `10.00` e `20.00` e outro com uma de `40.00`, dão `27.50`, e não `23.33`.
- Produtos sem variantes ficam fora da média e de `productCount`. Um tipo sem nenhum produto com variante não aparece.
- `averagePrice` é arredondado para 2 casas só no fim, com empates indo para o par mais próximo.
- Tipos que diferem só em maiúsculas ou minúsculas são o mesmo (`camiseta`, `Camiseta` e `CAMISETA`, ou `água` e `ÁGUA`), e o `type` volta capitalizado: `Camiseta`. O agrupamento usa a collation `pt` com força secundária, então acentos continuam diferenciando (`agua` e `água` são tipos diferentes). O valor gravado no produto não muda.
- A lista vem em ordem alfabética do tipo.

### Vendas por produto

`GET /api/v1/reports/sales-by-product` devolve uma entrada por produto que aparece em pelo menos um pedido: `productId`, `productName`, `unitsSold`, `revenue` e `orderCount`.

- `unitsSold` soma a `quantity` de todos os itens do produto, de todas as variantes. `revenue` soma os `subtotal`, sem perder centavos. `orderCount` conta pedidos distintos: um pedido com duas variantes do mesmo produto conta uma vez.
- O relatório lê só a coleção `orders` (o snapshot). Um produto com preço ou nome alterado, ou apagado, continua aparecendo com o que foi pago na época.
- `productName` é o nome gravado no pedido mais recente que contém o produto.
- A lista vem do produto com mais unidades vendidas para o com menos e, em empate, por `productId` crescente.

## Documentação auxiliar

- [Experimento: o efeito do índice de atributos no `explain()`](docs/attribute-index-explain.md)
