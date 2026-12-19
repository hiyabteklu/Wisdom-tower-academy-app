// paid-pdf-upload: lets an ADMIN upload a PDF into Appwrite, one chunk at a time.
// ONE private bucket for everything (Books and Life Savers) since 2026-12-19.
// Whether a PDF is a book or a life saver is decided ONLY by learning_resources.hub, never here.
// The Appwrite API key stays in the function secret and never reaches the app.
// Checks: valid signed-in token -> public.am_i_admin() with the caller's own token -> PDF only -> size caps.
// The function can only write; it cannot read, list or delete anything.
//
// Request (POST, raw bytes of ONE chunk, max 5 MB):
//   Headers: x-file-name, x-total-size, x-chunk-start, x-upload-id (empty on the first chunk),
//            x-target (IGNORED: older app builds still send "books"; they now land in the private bucket)
// Answer: { status: "ok", file_id, done }
//
// 2026-12-19 fix: a file that fits in ONE chunk is sent to Appwrite as a plain upload (no Content-Range),
// exactly like the Appwrite console does. Content-Range is only sent for real multi-chunk uploads.
// Appwrite's error type AND message are now logged (never the key) to make failures diagnosable.

const APPWRITE_ENDPOINT = "https://fra.cloud.appwrite.io/v1";
const APPWRITE_PROJECT = "6aa9363c000f7ad5ebf7";
const PAID_BUCKET = "6ad71e3d00318c09972f";
const MAX_CHUNK = 5 * 1024 * 1024;
// Appwrite Free plan file-size limit.
const MAX_TOTAL = 50 * 1024 * 1024;

const CORS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers":
    "authorization, apikey, content-type, x-client-info, x-file-name, x-total-size, x-chunk-start, x-upload-id, x-target",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

function json(body: unknown, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { ...CORS, "Content-Type": "application/json", "Cache-Control": "no-store" },
  });
}

function cleanName(raw: string): string {
  let n = raw.replace(/[^A-Za-z0-9._-]/g, "_").slice(0, 100);
  if (!n || n.startsWith(".")) n = "file" + n;
  if (!n.toLowerCase().endsWith(".pdf")) n += ".pdf";
  return n;
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response(null, { status: 204, headers: CORS });
  if (req.method !== "POST") return json({ status: "error", message: "POST only" }, 405);

  const authHeader = req.headers.get("Authorization") ?? "";
  if (!authHeader.toLowerCase().startsWith("bearer ")) return json({ status: "not_signed_in" }, 401);

  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const anonKey = Deno.env.get("SUPABASE_ANON_KEY");
  const appwriteKey = Deno.env.get("APPWRITE_PAID_TOKEN_KEY") ?? Deno.env.get("APPWRITE_API_KEY");
  if (!supabaseUrl || !anonKey || !appwriteKey) {
    console.error("paid-pdf-upload: missing configuration", {
      supabaseUrl: !!supabaseUrl, anonKey: !!anonKey, appwriteKey: !!appwriteKey,
    });
    return json({ status: "error", message: "Server not configured" }, 500);
  }

  // 1. Admin check, using the CALLER's own token (never a service key).
  const gate = await fetch(`${supabaseUrl}/rest/v1/rpc/am_i_admin`, {
    method: "POST",
    headers: { apikey: anonKey, Authorization: authHeader, "Content-Type": "application/json" },
    body: "{}",
  });
  if (!gate.ok) {
    console.error("paid-pdf-upload: am_i_admin http", gate.status);
    return json({ status: "error", message: "Could not check access" }, 502);
  }
  if ((await gate.json()) !== true) return json({ status: "forbidden" }, 403);

  // 2. Validate the chunk description. x-target is read by older apps but deliberately ignored.
  const total = Number(req.headers.get("x-total-size") ?? "");
  const start = Number(req.headers.get("x-chunk-start") ?? "");
  const uploadId = (req.headers.get("x-upload-id") ?? "").trim();
  const name = cleanName(req.headers.get("x-file-name") ?? "file.pdf");
  if (!Number.isInteger(total) || total <= 0 || total > MAX_TOTAL) {
    return json({
      status: "error",
      message: `This PDF is bigger than ${MAX_TOTAL / (1024 * 1024)} MB. Please compress the PDF and try again.`,
    }, 400);
  }
  if (!Number.isInteger(start) || start < 0 || start >= total) {
    return json({ status: "error", message: "Bad chunk position" }, 400);
  }
  if (uploadId && !/^[A-Za-z0-9][A-Za-z0-9._-]{0,35}$/.test(uploadId)) {
    return json({ status: "error", message: "Bad upload id" }, 400);
  }
  if (start > 0 && !uploadId) return json({ status: "error", message: "Missing upload id" }, 400);

  const chunk = new Uint8Array(await req.arrayBuffer());
  if (chunk.length === 0 || chunk.length > MAX_CHUNK) {
    return json({ status: "error", message: "Chunk must be 1 byte to 5 MB" }, 400);
  }
  const end = start + chunk.length - 1;
  if (end >= total) return json({ status: "error", message: "Chunk goes past the file size" }, 400);

  // PDFs only: the first bytes of every PDF are "%PDF-".
  if (start === 0) {
    const head = new TextDecoder().decode(chunk.slice(0, 5));
    if (head !== "%PDF-") return json({ status: "error", message: "Only PDF files are allowed" }, 400);
  }

  // 3. Forward the chunk to the ONE private bucket. NEVER add a public (read any) permission.
  const form = new FormData();
  form.append("fileId", uploadId || "unique()");
  form.append("file", new File([chunk], name, { type: "application/pdf" }));

  const headers: Record<string, string> = {
    "X-Appwrite-Project": APPWRITE_PROJECT,
    "X-Appwrite-Key": appwriteKey,
  };
  // Whole file in one chunk: plain upload, like the Appwrite console. Otherwise a real chunked upload.
  const singleChunk = start === 0 && end + 1 === total;
  if (!singleChunk) headers["Content-Range"] = `bytes ${start}-${end}/${total}`;
  if (uploadId) headers["x-appwrite-id"] = uploadId;

  const res = await fetch(`${APPWRITE_ENDPOINT}/storage/buckets/${PAID_BUCKET}/files`, {
    method: "POST",
    headers,
    body: form,
  });
  if (!res.ok) {
    // Log only the status, Appwrite's error type and message (never the key).
    let kind = "";
    let msg = "";
    try {
      const err = await res.json();
      kind = String(err?.type ?? "");
      msg = String(err?.message ?? "").slice(0, 200);
    } catch (_) { /* ignore */ }
    console.error("paid-pdf-upload: appwrite http", res.status, kind, msg, singleChunk ? "single" : "chunked", total);
    return json({ status: "error", message: "Could not store the file" }, 502);
  }
  const out = await res.json();
  const fileId = String(out?.$id ?? "");
  if (!fileId) {
    console.error("paid-pdf-upload: appwrite answer had no id");
    return json({ status: "error", message: "Could not store the file" }, 502);
  }
  return json({ status: "ok", file_id: fileId, done: end + 1 === total });
});
