# Ranks e tags

Ranks representam cargos funcionais da conta. Tags representam somente a aparência do nome e não concedem permissões. Cada rank tem uma tag decorativa correspondente; `/tag` lista as tags do jogador, incluindo as tags dos ranks atribuídos e as tags decorativas adicionais. As tags Admin, Moderador+, Moderador, Trial e Helper são exclusivas de ranks do tipo `STAFF`. `Player` é apenas um exemplo de nick, nunca parte do prefixo armazenado.

| Nome do rank | Peso | ID | Tipo | Tag (exemplo) |
|---|---:|---|---|---|
| `&4Admin` | 100 | `admin` | `staff` | `&4&lADMIN &4Player` |
| `&5Moderador+` | 99 | `modplus` | `staff` | `&5&lMOD+ &5Player` |
| `&5Moderador` | 98 | `mod` | `staff` | `&5&lMOD &5Player` |
| `&5Trial` | 97 | `trial` | `staff` | `&5&lTRIAL &5Player` |
| `&9Helper` | 96 | `helper` | `staff` | `&9&lHELPER &9Player` |
| `&3Creator+` | 95 | `creatorplus` | `special` | `&3&lCREATOR+ &3Player` |
| `&3Creator` | 94 | `creator` | `special` | `&b&lCREATOR &bPlayer` |
| `&dStudio` | 93 | `studio` | `special` | `&d&lSTUDIO &dPlayer` |
| `&1Beta` | 92 | `beta` | `vip` | `&1&lBETA &1Player` |
| `&cNatal` | 91 | `natal` | `vip` | `&c&lNATAL &cPlayer` |
| `&5Halloween` | 90 | `halloween` | `vip` | `&5&lHALLOWEEN &5Player` |
| `&aFérias` | 89 | `ferias-verde` | `vip` | `&a&lFÉRIAS &aPlayer` |
| `&6Flame` | 88 | `flame` | `vip` | `&6&lFLAME &6Player` |
| `&7Membro` | 0 | `membro` | `default` | `&7Player` |

## Integração atual

- `api/rank/Rank.java` e `RankType.java`: modelo de cargos, lookup por ID e ordenação decrescente.
- `api/tag/Tag.java`: catálogo visual; as tags não controlam acesso nem são aplicadas automaticamente ao chat/tablist.
- `common/rank/RankResolver.java`: seleciona o rank concedido de maior peso, com fallback `MEMBRO`.
- `engine/bukkit/rank/RankService.java`: lê permissões `flame.rank.<id>`; todos os ranks acima de Membro têm permissão Bukkit com `default: false`.
- Scoreboard e Meu Perfil exibem o nome do rank funcional. `/acc [nick]` mostra os dados da conta; consultar outro jogador exige `flame.account.view.others` ou rank Admin. `/acc <nick> rankset<rank> [tempo]` e `rankremove<rank>` são exclusivos do Admin e do console.
- `RankHierarchy` compara o peso do ator com o peso do alvo; um rank inferior não pode agir sobre um rank superior. O TAB ordena os jogadores por peso decrescente.
- No lobby, ranks VIP, SPECIAL e STAFF recebem mensagem de entrada com a tag correspondente; Membro não gera mensagem. Todos recebem o título de boas-vindas e o som `LEVEL_UP`.

O catálogo está disponível também no classpath do Engine Velocity via `common`. As atribuições feitas por `/acc` ficam no SQL; ranks vindos de permissões continuam sendo resolvidos pelo provedor Bukkit. Tags decorativas adicionais ficam em `player_tags`, e a relação rank/tag fica em `rank_tags`. A configuração antiga `rank-order`/`ranks`/`default-rank` não é mais utilizada, pois os IDs e pesos agora vêm da API.

Exemplo: conceder `flame.rank.flame` e `flame.rank.creator` resulta em Creator (peso 94). O acesso vem do rank; a tag Creator é apenas visual. O rank Creator tem nome `&3Creator`, enquanto sua tag usa `&b`, conforme especificado.
