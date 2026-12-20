import { NextRequest, NextResponse } from "next/server";
const allowed = new Set(["campaign-launch","content-production","research-brief"]);
export async function POST(request: NextRequest) {
 try {
  const body = await request.json();
  const workflow = typeof body.workflow === "string" ? body.workflow : "";
  const objective = typeof body.objective === "string" ? body.objective.trim().slice(0,500) : "";
  if (!allowed.has(workflow)) return NextResponse.json({ error: "Unknown workflow." }, { status: 400 });
  if (!objective) return NextResponse.json({ error: "A clear objective is required." }, { status: 400 });
  return NextResponse.json({ ok: true, runId: crypto.randomUUID(), workflow, status: "queued_for_review", mode: "simulation", message: "Workflow prepared in workspace mode. Connect an AI provider and data sources to enable live agent execution.", stages: ["research","strategy","creation","quality_review","human_approval","distribution","measurement"], requiresHumanApproval: true, createdAt: new Date().toISOString() }, { status: 202 });
 } catch { return NextResponse.json({ error: "Invalid JSON request." }, { status: 400 }); }
}
