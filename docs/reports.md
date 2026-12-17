# Relatórios

Os dois relatórios são somente leitura, calculados por uma aggregation no MongoDB a cada requisição. Não têm filtro nem paginação, e respondem `200` com lista vazia quando não há dados.

## Preço médio por tipo

`GET /api/v1/reports/average-price-by-type` devolve uma entrada por tipo de produto: `type`, `averagePrice` e `productCount`.

- Cada produto pesa igual: primeiro calcula-se a média de preço das variantes do produto (com ou sem estoque), depois a média entre os produtos do tipo. Dois produtos de `camiseta`, um com variantes de `10.00` e `20.00` e outro com uma de `40.00`, dão `27.50`, e não `23.33`.
- Produtos sem variantes ficam fora da média e de `productCount`. Um tipo sem nenhum produto com variante não aparece.
- `averagePrice` é arredondado para 2 casas só no fim, com empates indo para o par mais próximo.
- Tipos que diferem só em maiúsculas ou minúsculas são o mesmo (`camiseta`, `Camiseta` e `CAMISETA`, ou `água` e `ÁGUA`), e o `type` volta capitalizado: `Camiseta`. O agrupamento usa a collation `pt` com força secundária, então acentos continuam diferenciando (`agua` e `água` são tipos diferentes). O valor gravado no produto não muda.
- A lista vem em ordem alfabética do tipo.

## Vendas por produto

`GET /api/v1/reports/sales-by-product` devolve uma entrada por produto que aparece em pelo menos um pedido: `productId`, `productName`, `unitsSold`, `revenue` e `orderCount`.

- `unitsSold` soma a `quantity` de todos os itens do produto, de todas as variantes. `revenue` soma os `subtotal`, sem perder centavos. `orderCount` conta pedidos distintos: um pedido com duas variantes do mesmo produto conta uma vez.
- O relatório lê só a coleção `orders` (o snapshot). Um produto com preço ou nome alterado, ou apagado, continua aparecendo com o que foi pago na época.
- `productName` é o nome gravado no pedido mais recente que contém o produto.
- A lista vem do produto com mais unidades vendidas para o com menos e, em empate, por `productId` crescente.
