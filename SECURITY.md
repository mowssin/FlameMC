# Segurança

## Implantação

- Mantenha `online-mode=true` no Velocity em produção. Os backends Spigot ficam com `online-mode=false` somente atrás do proxy.
- O projeto usa legacy forwarding para compatibilidade com Spigot 1.8.8. Esse modo não autentica a origem do encaminhamento: isole os backends por firewall/rede privada e aceite conexões somente do proxy.
- `forwarding-secret-file` é usado pelo forwarding moderno; não protege a configuração legacy deste projeto.
- Não exponha Redis nem SQL à internet. A conexão Redis implementada aqui não usa TLS; use rede privada ou túnel protegido, senha forte e regras de firewall.
- Use credenciais de produção fora do repositório, com permissões mínimas. Não compartilhe a mesma senha entre Redis e banco de dados.
- A pasta local `/servers/` contém runtime, mundos, dados de jogadores e configurações. Ela é ignorada pelo Git; mantenha os modelos versionáveis em `deploy/`.

## Segredos já compartilhados

Se `forwarding.secret`, senha de banco/Redis ou qualquer credencial real já tiver sido enviada a terceiros ou publicada, considere-a comprometida. Gere uma nova credencial e atualize todos os serviços dependentes antes de voltar a aceitar conexões. Apagar o arquivo ou adicioná-lo ao `.gitignore` não invalida cópias já compartilhadas.

## Relato de vulnerabilidades

Não abra uma issue pública com credenciais, dados de jogadores ou detalhes que permitam explorar uma instalação ativa. Envie o relato diretamente ao mantenedor do repositório, incluindo versão afetada, impacto e passos mínimos para reproduzir.
