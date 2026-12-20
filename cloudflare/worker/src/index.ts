export interface Env {
  FIREBASE_PROJECT_ID: string;
  FIREBASE_WEB_API_KEY?: string;
  ALLOWED_ORIGIN?: string;
}

const DEPARTMENTS = ["Research", "Strategy", "Creative", "Copywriting", "Social", "Engagement", "Analytics", "Optimization", "Operations"];

function headers(origin: string, extra: Record<string, string> = {}): Headers {
  return new Headers({
    "access-control-allow-origin": origin,
    "access-control-allow-methods": "GET,OPTIONS",
    "access-control-allow-headers": "content-type,authorization",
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
    if (request.method !== "GET" && request.method !== "HEAD") {
      return new Response(JSON.stringify({ error: "Method not allowed" }), {
        status: 405,
        headers: headers(origin, { "content-type": "application/json; charset=utf-8", allow: "GET,HEAD,OPTIONS" }),
      });
    }
    const { pathname } = new URL(request.url);
    switch (pathname) {
      case "/health":
        return json({ service: "RMD API", status: "ok", timestamp: new Date().toISOString() }, 200, origin);
      case "/v1/config":
        return json({ firebaseProjectId: env.FIREBASE_PROJECT_ID, product: "RMD", mode: "mobile" }, 200, origin);
      case "/v1/agents":
        return json({ departments: DEPARTMENTS, totalAgents: 36, execution: "not_configured" }, 200, origin);
      default:
        return json({ error: "Not found" }, 404, origin);
    }
  },
};
