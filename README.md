# Meu Studio

O Spring Boot serve a API e a interface React em um único JAR. O frontend fica em `frontend/`. Consulte [os contratos da API](API.md).

## Desenvolvimento

Use JDK 21, Bash e PostgreSQL. Exporte `PGHOST`, `PGPORT`, `PGDATABASE`, `PGUSER` e `PGPASSWORD` para um banco de desenvolvimento. Ao iniciar, o Flyway aplica as migrações pendentes. Deixe `PORT` em 9000.

```bash
./dev.sh
```

Abra [Meu Studio](http://localhost:5173). O Vite encaminha as chamadas da API para a porta 9000. Ctrl+C encerra os dois processos. O Maven baixa o Node local para `target/node`, com o npm da distribuição. O primeiro uso precisa de acesso à internet.

Em um banco novo, defina `BOOTSTRAP_ADMIN_ENABLED=true` e informe as variáveis `BOOTSTRAP_ADMIN_USERNAME`, `BOOTSTRAP_ADMIN_PASSWORD`, `BOOTSTRAP_ADMIN_EMAIL` e `BOOTSTRAP_ADMIN_TELEFONE` somente na primeira inicialização. Desative o bootstrap e remova as credenciais do ambiente antes de reiniciar. Cadastre um procedimento ativo antes do primeiro faturamento.

## Testes e distribuição

Use um PostgreSQL exclusivo de testes e exporte `TEST_DATABASE_URL` (URL JDBC), `TEST_DATABASE_USER` e `TEST_DATABASE_PASSWORD`. Os testes de integração escrevem no banco. Com o servidor de desenvolvimento parado, execute na raiz:

```bash
./mvnw clean package
java -jar target/MeuStudio-0.0.1-SNAPSHOT.jar
```

Abra [a aplicação empacotada](http://localhost:9000). O servidor final precisa apenas do Java e do PostgreSQL. Em produção, use HTTPS e configure `SESSION_COOKIE_SECURE=true` e `CORS_ALLOWED_ORIGIN` com a origem pública exata.

Para rodar o Playwright, inicie a aplicação com um banco descartável e um usuário de testes. Os cenários criam registros reais nesse ambiente. Exporte `STUDIO_TEST_URL` (por exemplo, `http://localhost:9000`, sem barra final), `STUDIO_TEST_USER` e `STUDIO_TEST_PASSWORD`. Sem essas variáveis os cenários são ignorados.

```bash
export PATH="$PWD/target/node:$PATH"
cd frontend
npx playwright install chromium --only-shell
npm test
```

## Agenda individual

Consulte a [configuração do login Google](docs/google-agenda.md).
