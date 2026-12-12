// Runs a SQL file against the project through the Supabase Management API.
// Usage: SUPABASE_PAT=sbp_... bun run supabase/apply.js [path-to.sql]
import { readFileSync } from "node:fs";

const projectRef = "dwflxatamlpbrhgznpdt";
const pat = process.env.SUPABASE_PAT;
const file = process.argv[2] ?? "supabase/schema.sql";
if (!pat) {
  console.error("Set SUPABASE_PAT");
  process.exit(1);
}

const sql = readFileSync(file, "utf8");

const res = await fetch(`https://api.supabase.com/v1/projects/${projectRef}/database/query`, {
  method: "POST",
  headers: { Authorization: `Bearer ${pat}`, "Content-Type": "application/json" },
  body: JSON.stringify({ query: sql }),
});

console.log(file, "->", "HTTP", res.status);
const text = await res.text();
console.log(text.length > 4000 ? text.slice(0, 4000) + "\n…" : text);
process.exit(res.ok ? 0 : 1);
