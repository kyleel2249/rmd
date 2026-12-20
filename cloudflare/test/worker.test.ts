import { test } from "node:test";
import assert from "node:assert/strict";
import worker from "../worker/src/index.ts";

const env = { FIREBASE_PROJECT_ID: "jp-rmda" };
const call = (path: string, method = "GET") => worker.fetch(new Request("https://x.test" + path, { method }), env);

test("health is ok", async () => {
  const r = await call("/health");
  assert.equal(r.status, 200);
  assert.equal((await r.json() as any).status, "ok");
});
test("OPTIONS returns bodyless 204", async () => {
  const r = await call("/health", "OPTIONS");
  assert.equal(r.status, 204);
  assert.equal(await r.text(), "");
});
test("agents catalogue", async () => {
  const b = await (await call("/v1/agents")).json() as any;
  assert.equal(b.totalAgents, 36);
  assert.equal(b.departments.length, 9);
});
test("config exposes project id", async () => {
  assert.equal(((await (await call("/v1/config")).json()) as any).firebaseProjectId, "jp-rmda");
});
test("unknown path 404, POST 405", async () => {
  assert.equal((await call("/nope")).status, 404);
  assert.equal((await call("/health", "POST")).status, 405);
  assert.equal((await call("/v1/agents/run")).status, 405);
});

const run = (body: unknown, e: any = {}, headers: Record<string, string> = {}) =>
  worker.fetch(new Request("https://x.test/v1/agents/run", { method: "POST", headers: { "content-type": "application/json", ...headers }, body: JSON.stringify(body) }), { ...env, ...e });

test("run returns 503 without OpenRouter key", async () => {
  assert.equal((await run({ agent: "Quill", task: "hi" })).status, 503);
});
test("run validates input and client key", async () => {
  const e = { OPENROUTER_API_KEY: "k", RMD_CLIENT_KEY: "secret" };
  assert.equal((await run({ agent: "Quill", task: "hi" }, e)).status, 401);
  const h = { "x-rmd-client-key": "secret" };
  assert.equal((await run({ agent: "Nobody", task: "hi" }, e, h)).status, 404);
  assert.equal((await run({ agent: "Quill", task: "  " }, e, h)).status, 400);
  assert.equal((await run({ agent: "Quill", task: "x".repeat(4001) }, e, h)).status, 413);
});
test("run proxies to OpenRouter with server-side key", async () => {
  const orig = globalThis.fetch;
  let seen: any;
  globalThis.fetch = (async (url: string, init: any) => {
    seen = { url, auth: init.headers.authorization, body: JSON.parse(init.body) };
    return new Response(JSON.stringify({ model: "m", choices: [{ message: { content: " Draft " } }] }), { status: 200 });
  }) as any;
  try {
    const r = await run({ agent: "quill", task: "Write a tagline" }, { OPENROUTER_API_KEY: "sk-test" });
    const b = await r.json() as any;
    assert.equal(r.status, 200);
    assert.equal(b.output, "Draft");
    assert.equal(seen.url, "https://openrouter.ai/api/v1/chat/completions");
    assert.equal(seen.auth, "Bearer sk-test");
    assert.equal(seen.body.messages[0].role, "system");
    assert.ok(seen.body.messages[0].content.includes("Quill"));
  } finally { globalThis.fetch = orig; }
});
test("upstream failure maps to 502 without leaking details", async () => {
  const orig = globalThis.fetch;
  globalThis.fetch = (async () => new Response("secret upstream body", { status: 401 })) as any;
  try {
    const r = await run({ agent: "Quill", task: "x" }, { OPENROUTER_API_KEY: "k" });
    assert.equal(r.status, 502);
    assert.ok(!(await r.text()).includes("secret upstream"));
  } finally { globalThis.fetch = orig; }
});
