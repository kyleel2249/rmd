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
});
