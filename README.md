# RMD — Autonomous Marketing Intelligence

An independent AI marketing operations workspace coordinating specialist roles across research, strategy, creative, social, lifecycle marketing, analytics, growth and governance.

## Run locally
Requires Node.js 20.9+. Run npm install, npm run dev. Production: npm run build && npm run start.

## First release
- Responsive command center and navigation
- 36 specialist agent directory with search and department filters
- Campaign workspace, content studio, approvals and activity feed
- Workflow launch API with validation and explicit simulation status
- Health endpoint and production Node.js deployment configuration

## Integration boundary
The first release is a working product shell and deterministic workflow simulator. It does not claim live LLM execution, social publishing, email delivery, billing or attribution. Those require provider credentials, authorization, persistent storage and explicit integration setup. Keep secrets server-side.
