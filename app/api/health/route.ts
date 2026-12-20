import { NextResponse } from "next/server";
export const dynamic = "force-dynamic";
export async function GET() {
 return NextResponse.json({ ok: true, service: "rmd", mode: "workspace", version: "1.0.0", timestamp: new Date().toISOString(), integrations: { ai: false, socialPublishing: false, emailDelivery: false, analytics: false } });
}
