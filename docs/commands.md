# Catálogo de comandos

O namespace dos comandos globais será `engine:`, e dos comandos de lobby `lobby:`. O catálogo é baseado nas capturas fornecidas; não são comandos registrados apenas para imitar autocomplete.

Implementados nesta base: `/stats`, `/statistics` (Engine, menu no lobby), `/lobby`, `/hub`, `/games`, `/perfil`, `/cosmeticos`, `/home`, `/sethome`, `/hgholo`, `/hgstats`, `/hg`, `/spawn`, `/ping`, `/tps`, `/acc`, `/account` e `/tag`. `/acc` mostra a propria conta; consultar outro jogador exige `flame.account.view.others` ou rank Admin. Os subcomandos `rankset<rank>` e `rankremove<rank>` sao exclusivos do Admin e do console. O tempo de `rankset` aceita `s`, `m`, `h`, `d` ou `w` (por exemplo, `7d`); sem tempo, o rank e vitalicio. `/tag` lista tags decorativas; tags nao concedem permissao. O rank funcional e resolvido separadamente.

Os demais comandos abaixo sao referencia para desenvolvimento futuro (aliases e permissoes ainda precisam de especificacao):

```text
/about /accountmigration /acs /acs lock /addr /address /answer
/atlas /atlas locations /automessage /automessage add /bc /block /broadcast
/cban /cc /cevent /changepassword /clan /clan cc /clan sair /clanchat
/clanedit /clanedit apagar /clantag /cmute /ct /cxc /cxcpv /discord /duel
/event /evento /eventos /fila /fl /flameleague /fly /hg /jogar /l /league
/level /liga /logar /login /maintenance /maintenance list /manutencao
/manutencao list /matchresult /medal /medalha /medalhas /medals /motd
/mudarsenha /networkroom /networkroom entrar /networkroom go /networkroom join
/nick /nick # /nick remove /nick reset /nivel /os /p /pardon /party /party chat
/party close /party fechar /pc /permission /pf /ping /pl /play /playagain
/playerfinder /plugins /pref /preferences /prefs /punish /queue /r /rank
/ranking /ranklist /ranks /rawbc /rawbroadcast /recoverypassword /recuperarsenha
/refreshfavicon /refreshnickname /register /registrar /rejoin /reloadconfigsb
/report /reportar /rescue /resgatar /retornar /rp /rplock /s /sc /send /server
/settings /skin /sl /snapshotinv /spawn /st /staff /staffchat /stream
/tell /torneio /tournament /tps /trocarsenha /unpunish /ver /version /voar /w /whisper
```

Comandos de plataforma (`bukkit:*`, `/spark:tps`, `/bungee`) não são implementados pela Engine. Comandos de mods do cliente nas capturas não pertencem ao servidor. Evite expor comandos administrativos e aliases a jogadores sem autorização.
