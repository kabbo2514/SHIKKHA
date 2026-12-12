// Runs one SQL statement against the project through the Supabase Management API.
// Usage: SUPABASE_PAT=sbp_... SUPABASE_SQL="select 1" bun run supabase/query.js
const projectRef = "dwflxatamlpbrhgznpdt";
const pat = process.env.SUPABASE_PAT;
const sql = process.env.SUPABASE_SQL;
if (!pat || !sql) {
  console.error("Set SUPABASE_PAT and SUPABASE_SQL");
  process.exit(1);
}

const res = await fetch(`https://api.supabase.com/v1/projects/${projectRef}/database/query`, {
  method: "POST",
  headers: { Authorization: `Bearer ${pat}`, "Content-Type": "application/json" },
  body: JSON.stringify({ query: sql }),
});

console.log("HTTP", res.status);
console.log(await res.text());
process.exit(res.ok ? 0 : 1);
