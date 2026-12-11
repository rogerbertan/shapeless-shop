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

## Documentação auxiliar

- [Experimento: o efeito do índice de atributos no `explain()`](docs/attribute-index-explain.md)
