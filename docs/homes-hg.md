# Hardcore Games e lobbies

Cada home representa um servidor físico: `lobby-main`, `lobby-hg`, `lobby-duels`, `lobby-pvp`, `lobby-academy`, `lobby-cxc`. A configuração `home: hardcore-games` habilita o HG. A bússola muda de servidor via Velocity; `/home main` volta ao Main. `/sethome hardcore-games` define spawn somente no próprio servidor.

No HG, a sidebar usa Mix e League (vitórias, kills, moedas e contagem dos servidores de jogo). `/hgholo set wins|ranking|kills|mode` posiciona os hologramas; clique na base para avançar página ou alternar modo. TOP 100 wins e kills mensais, TOP 200 experiência. As páginas são individuais. O banco preserva meses históricos e totais de carreira.

`/hgstats add <player> <mix|league> <wins> <kills> <exp> <coins>` é administrativo e destinado a testes; mecânica de partidas e divisões de experiência ainda não implementadas. Os hologramas/TAB dependem de NMS legado e exigem teste in-game.
