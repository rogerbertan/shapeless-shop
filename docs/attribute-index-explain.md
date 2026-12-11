# Experimento: o efeito do índice de atributos no `explain()`

A aplicação cria, ao subir, o índice `attrs_name_value` em `attrs.name` + `attrs.value`, com uma collation que ignora maiúsculas (`{ locale: "pt", strength: 2 }`). A busca por atributo (`GET /api/v1/products?attr=...&op=...&value=...`) usa a mesma collation; sem ela, o MongoDB não consegue usar o índice.

No perfil `dev`, com a coleção vazia, o seed grava os 3 produtos de exemplo e mais 50.000 produtos gerados (celulares e notebooks com `ram` entre 1 e 64, livros e camisetas sem `ram`).

## Como reproduzir

1. Com a coleção `products` vazia, suba a aplicação: `./gradlew bootRun`.
2. No Compass, abra `mydatabase.products`, aba **Explain Plan**, e use:
   - Filter: `{ attrs: { $elemMatch: { name: "ram", value: { $gte: 8 } } } }`
   - Collation (em *Options*): `{ locale: "pt", strength: 2 }`
3. Rode o explain e anote os números (cenário **com índice**).
4. Na aba **Indexes**, apague o índice `attrs_name_value` e rode o explain de novo (cenário **sem índice**).
5. Reinicie a aplicação: o índice é criado outra vez.

## Resultado

Coleção com 50.003 produtos, MongoDB local (Docker):

| Busca | Cenário | Estratégia | Documentos lidos | Documentos devolvidos | Tempo |
|---|---|---|---|---|---|
| `ram >= 8` | sem índice | `COLLSCAN` | 50.003 | 26.690 | 9 ms |
| `ram >= 8` | com índice | `IXSCAN` → `FETCH` | 26.690 | 26.690 | 14 ms |
| `ram >= 60` | sem índice | `COLLSCAN` | 50.003 | 2.386 | 10 ms |
| `ram >= 60` | com índice | `IXSCAN` → `FETCH` | 2.386 | 2.386 | 1 ms |

## O que os números mostram

- Sem índice, o MongoDB lê a coleção inteira (`COLLSCAN`), não importa quantos produtos a busca devolve.
- Com índice, ele lê só os documentos que atendem ao filtro: documentos lidos = documentos devolvidos.
- O índice não é sempre mais rápido. `ram >= 8` devolve 53% da coleção, e pular de entrada em entrada do índice para buscar cada documento custa mais que ler tudo em sequência. Em `ram >= 60` (menos de 5% da coleção) o índice é 10 vezes mais rápido. O ganho depende de quão seletiva é a busca.
