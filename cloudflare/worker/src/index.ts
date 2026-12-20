export interface Env {
  FIREBASE_PROJECT_ID: string;
  FIREBASE_WEB_API_KEY?: string;
  ALLOWED_ORIGIN?: string;
}
const json = (data: unknown, status = 200, origin = "*") => new Response(JSON.stringify(data), {
  status, headers: { "content-type": "application/json; charset=utf-8", "access-control-allow-origin": origin,
    "access-control-allow-methods": "GET,POST,OPTIONS", "access-control-allow-headers": "content-type,authorization" }
});
export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const origin = env.ALLOWED_ORIGIN || "*";
    if (request.method === "OPTIONS") return json({}, 204, origin);
    const url = new URL(request.url);
    if (url.pathname === "/health") return json({ service: "RMD API", status: "ok", timestamp: new Date().toISOString() }, 200, origin);
    if (url.pathname === "/v1/config" && request.method === "GET")
      return json({ firebaseProjectId: env.FIREBASE_PROJECT_ID, product: "RMD", mode: "mobile" }, 200, origin);
    if (url.pathname === "/v1/agents" && request.method === "GET")
      return json({ departments: ["Research", "Strategy", "Creative", "Copywriting", "Social", "Engagement", "Analytics", "Optimization", "Operations"], totalAgents: 36, execution: "not_configured" }, 200, origin);
    return json({ error: "Not found" }, 404, origin);
  }
};
