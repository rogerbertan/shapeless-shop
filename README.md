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

## Documentação auxiliar

- [Experimento: o efeito do índice de atributos no `explain()`](docs/attribute-index-explain.md)
