// SWAGGA account linking, limited to verified access tokens from the dedicated OAuth client.
const BASE = "https://zibsxuveoekuenppgkah.supabase.co";
const CLIENT = "fdc2399b-30f8-40a2-a34d-76b2fd22a098";
const uuid = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;
function reply(status: number, body: object) {
  return Response.json(body, { status, headers: { "Cache-Control": "no-store", "X-Content-Type-Options": "nosniff" } });
}
function claims(token: string) {
  const parts = token.split(".");
  if (parts.length !== 3) throw Error("jwt");
  const s = parts[1].replace(/-/g,"+").replace(/_/g,"/");
  return JSON.parse(new TextDecoder().decode(Uint8Array.from(atob(s.padEnd(Math.ceil(s.length/4)*4,"=")), c => c.charCodeAt(0))));
}
Deno.serve(async (req: Request) => {
  if(req.method !== "POST") return reply(405,{error:"method_not_allowed"});
  const authorization = req.headers.get("authorization") || "";
  const match = /^Bearer ([A-Za-z0-9_.-]{1,16000})$/.exec(authorization);
  if(!match) return reply(401,{error:"unauthorized"});
  const token = match[1];
  try {
    const anon = Deno.env.get("SUPABASE_ANON_KEY"), service = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
    if(!anon || !service || Deno.env.get("SUPABASE_URL")?.replace(/\/$/,"") !== BASE) return reply(503,{error:"unavailable"});
    // Auth server validates the exact bearer token before its claims are trusted.
    const auth = await fetch(BASE+"/auth/v1/user",{headers:{apikey:anon,Authorization:authorization},redirect:"error",signal:AbortSignal.timeout(10000)});
    if(!auth.ok) return reply(401,{error:"unauthorized"});
    const user = await auth.json(), p = claims(token);
    const now = Math.floor(Date.now()/1000);
    if(p.iss !== BASE+"/auth/v1" || p.aud !== "authenticated" || p.role !== "authenticated" ||
      p.client_id !== CLIENT || !uuid.test(p.sub || "") || p.sub !== user.id ||
      !uuid.test(p.session_id || "") || !Number.isFinite(p.exp) || p.exp <= now ||
      !Number.isFinite(p.iat) || p.iat > now+30 ||
      p.is_anonymous === true || user.is_anonymous === true || !user.email_confirmed_at)
      return reply(403,{error:"swagga_account_required"});
    if(!req.headers.get("content-type")?.toLowerCase().startsWith("application/json")) return reply(415,{error:"json_required"});
    const raw = await req.text();
    if(raw.length > 256) return reply(413,{error:"too_large"});
    let body;
    try{body=JSON.parse(raw);}catch{return reply(400,{error:"invalid_json"});}
    if(!body || Object.keys(body).length !== 1 || !["link","unlink"].includes(body.action)) return reply(400,{error:"invalid_action"});
    const linked = body.action === "link";
    const headers = {apikey:service,Authorization:"Bearer "+service,"Content-Type":"application/json",Prefer:linked?"resolution=ignore-duplicates,return=minimal":"return=minimal"};
    const url = new URL(BASE+"/rest/v1/alphabeat_swagga_memberships");
    if(linked) url.searchParams.set("on_conflict","user_id");
    else url.searchParams.set("user_id","eq."+user.id);
    const db = await fetch(url,{method:linked?"POST":"DELETE",headers,body:linked?JSON.stringify({user_id:user.id}):undefined,redirect:"error",signal:AbortSignal.timeout(10000)});
    if(!db.ok) return reply(503,{error:"registry_unavailable"});
    return reply(200,{ok:true,linked});
  }catch{return reply(503,{error:"unavailable"});}
});
