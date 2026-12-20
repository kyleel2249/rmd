import { AGENTS, DEPARTMENTS, findAgent, systemPrompt } from "./agents.ts";

export interface Env {
  FIREBASE_PROJECT_ID: string;
  FIREBASE_WEB_API_KEY?: string;
  ALLOWED_ORIGIN?: string;
  /** Secret: `wrangler secret put OPENROUTER_API_KEY`. Never ship this in the app. */
  OPENROUTER_API_KEY?: string;
  /** Model slug or "openrouter/auto". */
  OPENROUTER_MODEL?: string;
  /** Optional secret: when set, clients must send it as x-rmd-client-key. */
  RMD_CLIENT_KEY?: string;
  APP_URL?: string;
}

const MAX_TASK_CHARS = 4000;
const MAX_OUTPUT_TOKENS = 900;
const OPENROUTER_URL = "https://openrouter.ai/api/v1/chat/completions";

function safeEqual(a: string, b: string): boolean {
  if (a.length !== b.length) return false;
  let d = 0;
  for (let i = 0; i < a.length; i++) d |= a.charCodeAt(i) ^ b.charCodeAt(i);
  return d === 0;
}

async function runAgent(request: Request, env: Env, origin: string): Promise<Response> {
  if (!env.OPENROUTER_API_KEY) return json({ error: "AI provider not configured" }, 503, origin);
  if (env.RMD_CLIENT_KEY && !safeEqual(request.headers.get("x-rmd-client-key") ?? "", env.RMD_CLIENT_KEY))
    return json({ error: "Unauthorized" }, 401, origin);
  let body: { agent?: unknown; task?: unknown };
  try { body = await request.json(); } catch { return json({ error: "Invalid JSON body" }, 400, origin); }
  if (typeof body.agent !== "string" || typeof body.task !== "string") return json({ error: "agent and task are required strings" }, 400, origin);
  const agent = findAgent(body.agent);
  if (!agent) return json({ error: "Unknown agent" }, 404, origin);
  const task = body.task.trim();
  if (!task) return json({ error: "task must not be empty" }, 400, origin);
  if (task.length > MAX_TASK_CHARS) return json({ error: `task exceeds ${MAX_TASK_CHARS} characters` }, 413, origin);

  let upstream: Response;
  try {
    upstream = await fetch(OPENROUTER_URL, {
      method: "POST",
      headers: {
        authorization: `Bearer ${env.OPENROUTER_API_KEY}`,
        "content-type": "application/json",
        "http-referer": env.APP_URL || "https://rmd.app",
        "x-title": "RMD",
      },
      body: JSON.stringify({
        model: env.OPENROUTER_MODEL || "openrouter/auto",
        max_tokens: MAX_OUTPUT_TOKENS,
        messages: [{ role: "system", content: systemPrompt(agent) }, { role: "user", content: task }],
      }),
      signal: AbortSignal.timeout(30000),
    });
  } catch {
    return json({ error: "AI provider unreachable" }, 502, origin);
  }
  if (!upstream.ok) {
    console.error("openrouter_error", upstream.status);
    return json({ error: `AI provider error (${upstream.status})` }, 502, origin);
  }
  const data = (await upstream.json().catch(() => null)) as
    | { model?: string; choices?: { message?: { content?: string } }[]; usage?: unknown }
    | null;
  const output = data?.choices?.[0]?.message?.content?.trim();
  if (!output) return json({ error: "AI provider returned no content" }, 502, origin);
  return json({ agent: agent.name, team: agent.team, output, model: data?.model, usage: data?.usage }, 200, origin);
}

function headers(origin: string, extra: Record<string, string> = {}): Headers {
  return new Headers({
    "access-control-allow-origin": origin,
    "access-control-allow-methods": "GET,POST,OPTIONS",
    "access-control-allow-headers": "content-type,x-rmd-client-key",
    "access-control-max-age": "86400",
    "vary": "origin",
    "x-content-type-options": "nosniff",
    "referrer-policy": "no-referrer",
    ...extra,
  });
}

function json(data: unknown, status: number, origin: string): Response {
  return new Response(JSON.stringify(data), {
    status,
    headers: headers(origin, { "content-type": "application/json; charset=utf-8", "cache-control": "no-store" }),
  });
}

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const origin = env.ALLOWED_ORIGIN || "*";
    // 204 responses must not have a body.
    if (request.method === "OPTIONS") return new Response(null, { status: 204, headers: headers(origin) });
    const { pathname } = new URL(request.url);
    if (pathname === "/v1/agents/run") {
      if (request.method !== "POST") return json({ error: "Method not allowed" }, 405, origin);
      return runAgent(request, env, origin);
    }
    if (request.method !== "GET" && request.method !== "HEAD") {
      return new Response(JSON.stringify({ error: "Method not allowed" }), {
        status: 405,
        headers: headers(origin, { "content-type": "application/json; charset=utf-8", allow: "GET,HEAD,OPTIONS" }),
      });
    }
    switch (pathname) {
      case "/health":
        return json({ service: "RMD API", status: "ok", ai: Boolean(env.OPENROUTER_API_KEY), timestamp: new Date().toISOString() }, 200, origin);
      case "/v1/config":
        return json({ firebaseProjectId: env.FIREBASE_PROJECT_ID, product: "RMD", mode: "mobile" }, 200, origin);
      case "/v1/agents":
        return json({ departments: DEPARTMENTS, totalAgents: AGENTS.length, agents: AGENTS, execution: env.OPENROUTER_API_KEY ? "openrouter" : "not_configured" }, 200, origin);
      default:
        return json({ error: "Not found" }, 404, origin);
    }
  },
};
