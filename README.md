# FlameMC

Rede de servidores Minecraft independente, em desenvolvimento, com foco em minigames competitivos e arquitetura modular.

**Repositório:** [mowssin/FlameMC](https://github.com/mowssin/FlameMC) · **Autor dos plugins:** mowssi

## Arquitetura

```text
api/                 Contratos e modelos
common/              Redis, JDBC, persistência e utilitários
engine/bukkit/       Serviços compartilhados nos backends (Java 8)
engine/velocity/     Proxy, MOTD, favicon e contagem global (Java 17+)
lobby/               Um plugin reutilizável em cada servidor físico
hg/                  Hardcore Games (estrutura inicial)
duels/               Duels (estrutura inicial)
pvp/                 PvP (estrutura inicial)
academy/             Academy (estrutura inicial)
clan/                Clan x Clan (estrutura inicial)
```

Packages `com.minecraft.<modulo>`, sem prefixo nos módulos. Lobby Main, HG, Duels, PvP, Academy e CxC são processos Spigot distintos. Cada backend se registra no Redis com `server-id`, heartbeat e TTL; Velocity descobre, registra e remove servidores sozinho, sem lista estática no `velocity.toml`. Redis também fornece contagens e disponibilidade, e Velocity executa a transferência. SQL mantém dados duráveis. Não é necessário hospedar seis plugins de lobby diferentes.

## Compilação

JDK 21 + Maven 3.9+, Spigot 1.8.8 (clientes 1.8.8/1.8.9), Velocity 3.4. Execute:

```sh
mvn clean verify
sh scripts/check.sh
```

- `engine/bukkit/target/bukkit-0.3.0-SNAPSHOT.jar` em cada backend.
- `lobby/target/lobby-0.3.0-SNAPSHOT.jar` apenas nos lobbies.
- `engine/velocity/target/velocity-0.3.0-SNAPSHOT.jar` no proxy.

Consulte [implantação](docs/deploy.md), [bancos](docs/database.md), [menus e estatísticas](docs/statistics.md), [ranks e tags](docs/ranks.md), [HG](docs/homes-hg.md) e [comandos](docs/commands.md).

## Ambiente local (Windows)

`servers/` contém uma rede de desenvolvimento com seis lobbies e Velocity. Ele é ignorado pelo Git: não versione JARs, mundos, logs, `forwarding.secret` nem `servers/data/flame.db`.

1. Cada lobby usa PandaSpigot 1.8.8 em `servers/lobby-*/server.jar`; o proxy usa Velocity 4.3.0 em `servers/velocity/velocity.jar` (Java 25).
2. Compile e instale os plugins com `scripts\build-and-deploy.bat` (JDK 21 + Maven).
3. Inicie com `scripts\start-servers.bat`; o menu aceita vários números, por exemplo `3,4,2`. Backends rodam em Java 8 e o Velocity em Java 25.
4. O Redis local exige senha: o script lê `requirepass` de `C:\Program Files\Redis\redis.windows-service.conf` e a exporta apenas para os processos. O SQLite compartilhado fica em `servers/data/flame.db`.
5. Este ambiente usa `online-mode=false` e forwarding legacy para testes. Não o exponha à internet; em produção use `online-mode=true`, backends privados e firewall. Novos lobbies usam mundo FLAT até receberem mapas.

## Estado

Base de lobby, hotbar, menus, scoreboard Main/HG, TAB, anúncios, Redis e SQL. Descoberta dinâmica de servidores: cada backend se registra via `server-id` e o Velocity o registra/remove automaticamente. Cinco menus de estatísticas ligados a cache SQL; /stats e /statistics. Leaderboards HG por modo e mês. Modos de jogo ainda não implementam partidas reais. Atribuição de cargos ainda depende de permissões externas; tabelas de sistemas futuros não representam funcionalidades completas.

## Contribuições

Leia [CONTRIBUTING.md](CONTRIBUTING.md). Não inclua credenciais, dados de jogadores, JARs de terceiros ou mundos no Git. Confirme os direitos sobre o nome, ícone e demais assets antes de publicação. A licença do código ainda deve ser definida pelo mantenedor; repositório público não implica autorização para reutilização.

## Git

O ZIP completo inclui um repositório local inicializado (`main`, `origin=https://github.com/mowssin/FlameMC.git`), sem credenciais e sem commits ou push. `git remote -v` confere a configuração. Caso o remoto já tenha histórico, clone-o e copie os arquivos sobre o clone, revise as mudanças e faça commit normalmente; não force push.
