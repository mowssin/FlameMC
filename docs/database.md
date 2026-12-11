# Banco de dados

A Engine aceita um provedor JDBC por implantação. Não misture provedores entre instâncias da mesma rede. As tabelas e catálogos iniciais são criados automaticamente na primeira operação SQL; consulte `common/src/main/resources/database/V001.sql`. Não há remoção de tabelas na inicialização.

| Tipo | URL de exemplo |
|---|---|
| sqlite | `jdbc:sqlite:/srv/flame/data/flame.db` |
| postgresql | `jdbc:postgresql://127.0.0.1:5432/flame` |
| mysql | `jdbc:mysql://127.0.0.1:3306/flame` |
| mariadb | `jdbc:mariadb://127.0.0.1:3306/flame` |

Crie previamente o banco/usuário e conceda permissões de DDL e DML para inicialização. Configure `database.type`, `database.url`, `database.user` e `FLAME_DB_PASSWORD` (ou `database.password` em desenvolvimento). Crie o diretório SQLite previamente; use WAL e disco local, não NFS. Backups devem ser consistentes com o banco escolhido.

Tabelas: jogadores, ranks, tags, permissões, concessões, preferências, cosméticos, medalhas, skins, estatísticas totais/mensais, clans, punições, denúncias, bloqueios, logs, notificações, partidas e servidores. Ranks e tags são cadastrados sem conceder tags automaticamente. A persistência de perfis e estatísticas está ligada ao runtime. Outras tabelas são preparação estrutural e ainda não têm serviços completos. Não há sistema de autenticação por senha implementado.

As operações de estatísticas são assíncronas e os incrementos totais e mensais são transacionais. O menu usa cache em memória, atualizado a cada cinco segundos. O banco é a fonte de verdade. O esquema usa chaves compostas para impedir duplicatas. Para escala maior, implementar pooling, índices e versionamento de migrations adicionais; a V001 é idempotente. Não foi implementada migração automática do arquivo HG antigo: preserve os backups antes de atualizar.
