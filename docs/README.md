# Chama o Dev: Documentação

Tudo o que define o projeto. O [README da raiz](../README.md) traz a visão geral.

## Documentos

| # | Documento | Conteúdo |
| --- | --- | --- |
| 01 | [Visão e Escopo](01-visao-e-escopo.md) | Propósito, público, o que entra e não entra no MVP, decisões D-01 a D-15 |
| 02 | [Padrão de Chamado](02-padrao-de-chamado.md) | Anatomia de um repositório de chamado, stack, CI, níveis, tags |
| 03 | [Regras de Negócio](03-regras-de-negocio.md) | RN-01 a RN-41 |
| 04 | [Modelo de Domínio](04-modelo-de-dominio.md) | Entidades, estados, invariantes, glossário português/inglês |
| 05 | [Arquitetura](05-arquitetura.md) | Módulos, endpoints, JWT e refresh token, integração com o GitHub |
| 06 | [Identidade Visual](06-identidade-visual.md) | Logo, paleta e tipografia |
| 07 | [Design Padrão](07-design-padrao.md) | Regras visuais, componentes e telas aprovadas |

## Pastas

| Pasta | Conteúdo |
| --- | --- |
| [`telas/`](telas/) | As 15 telas aprovadas (PNG) |
| [`identidade/`](identidade/) | Logo (SVG) e banner |

## Como ler

1. Comece pelo 01 para entender o escopo.
2. Use o 03 e o 04 como fonte da verdade do comportamento.
3. Use o 05 para decisões técnicas e o 02 para criar chamados.
4. Use o 06 e o 07 para qualquer decisão visual.

## Convenções

- Documentos em português; código em inglês (tabela de equivalência no 04, seção 2).
- Mudanças relevantes entram na seção Histórico de cada documento.
- Itens em aberto ficam na seção "Em aberto" de cada documento.
