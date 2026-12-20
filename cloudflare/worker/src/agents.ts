export interface Agent { name: string; role: string; team: string }

export const AGENTS: Agent[] = [
  { name: "Atlas", role: "Audience intelligence", team: "Research" }, { name: "Scout", role: "Competitor research", team: "Research" },
  { name: "Pulse", role: "Trend discovery", team: "Research" }, { name: "Signal", role: "Customer insights", team: "Research" },
  { name: "Vega", role: "Go-to-market planning", team: "Strategy" }, { name: "Northstar", role: "Brand positioning", team: "Strategy" },
  { name: "Vector", role: "Channel strategy", team: "Strategy" }, { name: "Sage", role: "Campaign planning", team: "Strategy" },
  { name: "Nova", role: "Visual concepts", team: "Creative" }, { name: "Pixel", role: "Design direction", team: "Creative" },
  { name: "Frame", role: "Video concepts", team: "Creative" }, { name: "Muse", role: "UGC concepts", team: "Creative" },
  { name: "Quill", role: "Long-form copy", team: "Copywriting" }, { name: "Echo", role: "Social captions", team: "Copywriting" },
  { name: "Hook", role: "Hooks and headlines", team: "Copywriting" }, { name: "Script", role: "Video scripts", team: "Copywriting" },
  { name: "Orbit", role: "Publishing plans", team: "Social" }, { name: "Relay", role: "Content calendar", team: "Social" },
  { name: "Trend", role: "Platform trends", team: "Social" }, { name: "Channel", role: "Channel coordination", team: "Social" },
  { name: "Reply", role: "Comment response drafts", team: "Engagement" }, { name: "Care", role: "Community support", team: "Engagement" },
  { name: "Voice", role: "Brand voice consistency", team: "Engagement" }, { name: "Watch", role: "Conversation monitoring", team: "Engagement" },
  { name: "Metric", role: "Performance reporting", team: "Analytics" }, { name: "Trace", role: "Attribution analysis", team: "Analytics" },
  { name: "Scope", role: "Audience performance", team: "Analytics" }, { name: "Ledger", role: "KPI tracking", team: "Analytics" },
  { name: "Apex", role: "Creative testing", team: "Optimization" }, { name: "Lift", role: "Conversion optimization", team: "Optimization" },
  { name: "Tuner", role: "Budget insights", team: "Optimization" }, { name: "Refine", role: "Iteration recommendations", team: "Optimization" },
  { name: "Pilot", role: "Workflow coordination", team: "Operations" }, { name: "Queue", role: "Task orchestration", team: "Operations" },
  { name: "Guard", role: "Quality review", team: "Operations" }, { name: "Archive", role: "Asset records", team: "Operations" },
];

export const DEPARTMENTS = [...new Set(AGENTS.map((a) => a.team))];

export function findAgent(name: string): Agent | undefined {
  const n = name.trim().toLowerCase();
  return AGENTS.find((a) => a.name.toLowerCase() === n);
}

export function systemPrompt(a: Agent): string {
  return [
    `You are ${a.name}, the ${a.role} specialist in the ${a.team} department of RMD, an AI marketing workforce.`,
    "Give practical, specific, ready-to-use marketing output for the task provided.",
    "Do not invent statistics, customer results, testimonials or claims about the business; if key facts are missing, state your assumptions or list what you need.",
    "You only produce drafts and recommendations. You cannot publish, post, spend budget or access accounts, and you must not claim to have done so.",
    "Keep the answer concise and well structured.",
  ].join(" ");
}
