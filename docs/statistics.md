# Estatísticas

`/stats` e `/statistics` (Engine), ou Meu Perfil > Estatísticas. Cinco inventários exportados foram reproduzidos com títulos, slots, materiais, data values, nomes e lore. Valores usam `game_statistics` por jogo/modo, KDR e porcentagem calculados; sem dados, zero/Bronze I; durante indisponibilidade, `...`. Os glows sem encantamento visível usam enchant + flag oculta. Rank de competição é independente do cargo de rede.

- Estatísticas: Academy, PvP (Arena/Fps), HardcoreGames, Duels e Voltar.
- Academy: Arena Build, Arenas, Simulator, Digger, Fast Trap.
- Academy Arenas: Anchor, Ninja.
- HardcoreGames: Mix, FlameLeague, Clan x Clan, Eventos.
- Duels: Sword, Gladiator, Sopa, Boxing, Pearl Fight, Sumo, Cristal.

Submenu Arena Build não foi exportado, por isso seu clique informa que está em desenvolvimento. Não há submenu PvP no export. Os totais HG combinam Mix e League; a categoria Arenas soma Anchor e Ninja. Divisões de rank e streaks são colunas preparadas, não há regra de progressão automática até receber as regras de jogo. `StatisticsService.recordGame(...)` grava incrementos e `/hgstats` serve para testar HG. O histórico antigo em arquivo não é importado automaticamente.
