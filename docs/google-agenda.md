# Conectar o Google Agenda

Cada login do Studio, inclusive com perfil USER, gerencia sua própria conexão em **Agenda → Conectar com o Google**. O Google guarda os eventos. O Studio consulta uma semana de cada vez e atualiza a tela aberta a cada minuto. Eventos com horário podem ser criados, editados e excluídos. Em séries recorrentes, a alteração afeta apenas a ocorrência selecionada. Eventos de dia inteiro aparecem para consulta.

## Configuração única do servidor

1. No [Google Cloud](https://console.cloud.google.com/apis/library/calendar-json.googleapis.com), escolha ou crie o projeto Meu Studio e ative a Google Calendar API.
2. No [Google Auth Platform](https://console.cloud.google.com/auth/overview), configure a marca, o contato de suporte e o público externo em teste. Em **Público**, inclua o e-mail pessoal como usuário de teste. Nos acessos a dados, inclua `https://www.googleapis.com/auth/calendar.calendarlist.readonly` e `https://www.googleapis.com/auth/calendar.events`. A segunda permissão permite editar eventos nas agendas acessíveis à conta. O Studio restringe as operações à agenda secundária escolhida.
3. Em [Clientes](https://console.cloud.google.com/auth/clients), crie um **Aplicativo da Web**. Para o JAR no Debian, cadastre exatamente `https://localhost:8082/agenda/google/callback` como URI de redirecionamento. Para o Vite local, cadastre também `http://localhost:5173/agenda/google/callback`.
4. Baixe o JSON do cliente Web. Guarde-o fora do projeto. No Debian, a instalação pelo SSH a partir da pasta do download é feita com:

```bash
ssh servidor 'umask 077; mkdir -p ~/.config/meu-studio; cat > ~/.config/meu-studio/google-client.json; chmod 600 ~/.config/meu-studio/google-client.json' < google-client.json
```

Para o desenvolvimento local, instale o mesmo arquivo em `~/.config/meu-studio/google-client.json` na máquina de desenvolvimento e rode `STUDIO_GOOGLE_REDIRECT=http://localhost:5173/agenda/google/callback ./dev.sh`. O diretório é configurável por `STUDIO_GOOGLE_DIRECTORY`. Ele precisa ser privado, persistente e gravável pelo processo. O servidor salva o token de renovação em arquivo com permissão 0600 por UUID do usuário. Restrinja o acesso aos backups.

## Validação com a conta pessoal

- Crie uma agenda secundária “Meu Studio • Teste” na conta Google. A agenda principal fica fora da seleção.
- Se o JAR atualizado estiver no Debian, abra o túnel na máquina onde usará o navegador e mantenha o terminal aberto. Substitua IP_DO_DEBIAN pelo endereço de rede em que o serviço escuta:

```bash
ssh -N -o ExitOnForwardFailure=yes -L 127.0.0.1:8082:IP_DO_DEBIAN:8082 servidor
```

- Abra [o Studio pelo túnel](https://localhost:8082/app/agenda) e entre com o seu usuário do Studio. Verifique o certificado local do servidor. No Vite, use [localhost:5173](http://localhost:5173/app/agenda).
- Clique em **Conectar com o Google**, escolha sua conta e autorize. Selecione a agenda de teste em até dez minutos. Crie um evento no Studio e altere o horário no Google. Atualize a semana no Studio para conferir. Exclua apenas o evento de teste.
- Depois da seleção, a conexão permanece disponível pelo endereço normal do Studio. Para um domínio HTTPS, cadastre o novo retorno no Google e defina `STUDIO_GOOGLE_REDIRECT` com a mesma URL completa. Sempre inicie o login nessa origem.
- **Desconectar** remove a autorização armazenada no Studio sem apagar eventos. Para revogar o acesso no próprio Google, use [Conexões da conta](https://myaccount.google.com/connections). Aplicativos em teste podem exigir nova autorização periódica.
