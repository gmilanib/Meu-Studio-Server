import { test, expect } from "@playwright/test";
const base = process.env.STUDIO_TEST_URL;
test.skip(
  !base || !process.env.STUDIO_TEST_USER || !process.env.STUDIO_TEST_PASSWORD,
  "Requer ambiente descartável configurado",
);
test("sessão, cadastros, caixa e relatório", async ({ page }) => {
  test.setTimeout(90000);
  page.setDefaultTimeout(7000);
  page.on("pageerror", (e) => console.error(e.message));
  const id = Date.now();
  const client = "Cliente " + id,
    proc = "Serviço " + id,
    expense = "Material " + id;
  const click = (name: string) =>
    page.getByRole("button", { name, exact: true }).click();
  const nav = (name: string) =>
    page.getByRole("link", { name, exact: true }).click();
  const field = (name: string) => page.getByLabel(name).first();
  const save = async () => {
    await click("Salvar");
    await expect(page.getByRole("dialog")).toBeHidden();
  };
  await page.goto(base + "/app/dashboard");
  await field("Usuário").fill(process.env.STUDIO_TEST_USER!);
  await field("Senha").fill(process.env.STUDIO_TEST_PASSWORD!);
  await click("Entrar");
  await expect(page.getByText("Saldo", { exact: true })).toBeVisible({
    timeout: 30000,
  });
  await page.reload();
  await nav("Clientes");
  await click("Novo cliente");
  await field("Nome").fill(client);
  await field("Telefone").fill("11912345678");
  await expect(field("Telefone")).toHaveValue("(11) 91234-5678");
  await save();
  await expect(page.getByText(client)).toBeVisible();
  await nav("Procedimentos");
  await click("Novo procedimento");
  await field("Nome").fill(proc);
  await field("Preço").fill("120");
  await field("Duração").fill("40");
  await save();
  await nav("Faturamentos");
  await click("Novo faturamento");
  await click("Selecionar cliente cadastrado");
  await page.getByRole("searchbox", { name: "Buscar cliente" }).fill(client);
  await page.getByRole("button", { name: new RegExp(client) }).click();
  await click("Selecionar procedimento");
  await page.getByRole("searchbox", { name: "Buscar procedimento" }).fill(proc);
  await page.getByRole("button", { name: new RegExp(proc) }).click();
  await expect(field("Valor")).toHaveValue("120");
  await save();
  await expect(page.getByText(proc)).toBeVisible();
  await nav("Despesas");
  await click("Nova despesa");
  await field("Descrição").fill(expense);
  await field("Categoria").fill("Geral");
  await field("Valor previsto").fill("20");
  await field("Vencimento").fill(
    await page.evaluate(() => new Date().toLocaleDateString("sv-SE")),
  );
  await save();
  const row = page.getByRole("row").filter({ hasText: expense });
  await row.getByText("Pagar", { exact: true }).click();
  await save();
  await expect(row.getByText("Paga", { exact: true })).toBeVisible();
  const result = page.waitForResponse((r) =>
    r.url().includes("/financeiro/relatorio/resultado"),
  );
  await nav("Resultados");
  const report = await (await result).json();
  await expect(page.locator(".cards strong").last()).toHaveText(
    Number(report.saldo).toLocaleString("pt-BR", {
      style: "currency",
      currency: "BRL",
    }),
  );
  await expect(page.locator("tbody tr").first()).toBeVisible();
  await nav("Despesas");
  await row.getByText("Desfazer pagamento").click();
  await click("Confirmar");
  await row.getByText("Cancelar", { exact: true }).click();
  await click("Confirmar");
  await row.getByText("Restaurar").click();
  await click("Confirmar");
  await expect(row.getByText("Pagar", { exact: true })).toBeVisible();
  await page.setViewportSize({ width: 375, height: 760 });
  await expect
    .poll(() => page.evaluate(() => document.documentElement.scrollWidth))
    .toBeLessThanOrEqual(375);
  await click("Menu");
  await click("Sair");
  await expect(page.getByText("Entrar")).toBeVisible();
  await page.reload();
  await expect(page.getByText("Entrar")).toBeVisible();
});

test("formulário de login e acesso sem sessão no celular", async ({ page }) => {
  await page.setViewportSize({ width: 360, height: 740 });
  await page.goto(base + "/app/clientes");
  await expect(page).toHaveURL(base + "/app/login");
  const password = page.getByLabel("Senha", { exact: true });
  await expect(password).toHaveAttribute("type", "password");
  await page.getByRole("button", { name: "Mostrar senha" }).click();
  await expect(password).toHaveAttribute("type", "text");
  await page.getByRole("button", { name: "Entrar" }).click();
  await expect(page.getByLabel("Usuário")).toBeFocused();
  await expect
    .poll(() => page.evaluate(() => document.documentElement.scrollWidth))
    .toBe(360);
  const response = await page.request.get(base + "/auth/me");
  expect(response.status()).toBe(403);
  expect((await page.request.post(base + "/auth/logout")).status()).toBe(403);
});

test("login Google individual e retorno cancelado em localhost", async ({
  page,
}) => {
  test.skip(
    !process.env.STUDIO_TEST_OAUTH || !base?.startsWith("http://localhost:"),
    "Requer OAuth fictício local",
  );
  test.setTimeout(60000);
  await page.goto(base + "/app/agenda");
  await page.getByLabel("Usuário").fill(process.env.STUDIO_TEST_USER!);
  await page
    .getByLabel("Senha", { exact: true })
    .fill(process.env.STUDIO_TEST_PASSWORD!);
  await page.getByRole("button", { name: "Entrar" }).click();
  await page.getByRole("link", { name: "Agenda", exact: true }).click();
  const btn = page.getByRole("button", { name: "Conectar com o Google" });
  await expect(btn).toBeVisible();
  await page.route("https://accounts.google.com/**", (route) =>
    route.fulfill({ body: "Autorização simulada" }),
  );
  await btn.click();
  await page.waitForURL("https://accounts.google.com/**", { timeout: 6000 });
  const url = new URL(page.url());
  expect(url.searchParams.get("redirect_uri")).toEqual(
    base + "/agenda/google/callback",
  );
  expect(url.searchParams.get("client_id")).toEqual("studio-local-test");
  expect(url.searchParams.has("client_secret")).toBe(false);
  expect(url.searchParams.get("state")).toBeTruthy();
  await page.goto(
    base +
      "/agenda/google/callback?error=access_denied&state=" +
      url.searchParams.get("state"),
  );
  await expect(page.getByRole("alert")).toContainText("Login cancelado");
});
