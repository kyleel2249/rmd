import type { Metadata } from "next";
import "./globals.css";
export const metadata: Metadata = { title: "RMD — Autonomous Marketing Intelligence", description: "One command center. Thirty-six specialist AI agents. Your autonomous marketing operation." };
export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
 return <html lang="en"><body>{children}</body></html>;
}
