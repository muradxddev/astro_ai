import { createRemoteJWKSet, jwtVerify } from "jose";

interface Env {
  FIREBASE_PROJECT_ID: string;
  ALLOWED_ORIGIN?: string;
  GROQ_API_KEY?: string;
  OPENROUTER_API_KEY?: string;
  CLOUDINARY_CLOUD_NAME?: string;
  CLOUDINARY_API_KEY?: string;
  CLOUDINARY_API_SECRET?: string;
}

const firebaseKeys = createRemoteJWKSet(
  new URL("https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com")
);

const corsHeaders = (env: Env) => ({
  "Access-Control-Allow-Origin": env.ALLOWED_ORIGIN || "*",
  "Access-Control-Allow-Headers": "Authorization, Content-Type",
  "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
  "Vary": "Origin",
});

function json(data: unknown, status = 200, env?: Env) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "Content-Type": "application/json",
      ...(env ? corsHeaders(env) : {}),
    },
  });
}

class HttpError extends Error {
  constructor(public status: number, message: string) {
    super(message);
  }
}

async function requireFirebaseUser(request: Request, env: Env) {
  const bearer = request.headers
    .get("Authorization")
    ?.match(/^Bearer\s+(.+)$/i)?.[1];

  if (!bearer) throw new HttpError(401, "Missing Firebase ID token");

  try {
    const { payload } = await jwtVerify(bearer, firebaseKeys, {
      issuer: `https://securetoken.google.com/${env.FIREBASE_PROJECT_ID}`,
      audience: env.FIREBASE_PROJECT_ID,
    });

    if (!payload.sub || typeof payload.sub !== "string") {
      throw new HttpError(401, "Invalid Firebase user token");
    }

    return payload.sub;
  } catch (error) {
    if (error instanceof HttpError) throw error;
    throw new HttpError(401, "Firebase authentication failed");
  }
}

async function sha1Hex(value: string) {
  const bytes = await crypto.subtle.digest(
    "SHA-1",
    new TextEncoder().encode(value)
  );

  return [...new Uint8Array(bytes)]
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

function safeString(value: unknown, maxLength: number) {
  if (typeof value !== "string") return "";
  return value.trim().slice(0, maxLength);
}

async function providerChat(
  url: string,
  apiKey: string,
  model: string,
  messages: Array<{ role: string; content: string }>,
  extraHeaders: Record<string, string> = {}
) {
  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), 45000);

  try {
    const response = await fetch(url, {
      method: "POST",
      signal: controller.signal,
      headers: {
        Authorization: `Bearer ${apiKey}`,
        "Content-Type": "application/json",
        ...extraHeaders,
      },
      body: JSON.stringify({ model, messages, temperature: 0.7 }),
    });

    const raw = await response.text();

    if (!response.ok) {
      throw new Error(`Provider HTTP ${response.status}: ${raw.slice(0, 300)}`);
    }

    let data: any;

    try {
      data = JSON.parse(raw);
    } catch {
      throw new Error("AI provider returned invalid JSON");
    }

    const reply = data?.choices?.[0]?.message?.content;

    if (typeof reply !== "string" || !reply.trim()) {
      throw new Error("AI provider returned an empty response");
    }

    return {
      provider: model,
      model: data.model || model,
      reply: reply.trim(),
    };
  } finally {
    clearTimeout(timeout);
  }
}

async function chat(request: Request, env: Env) {
  let body: any;

  try {
    body = await request.json();
  } catch {
    return json({ error: "Invalid JSON request body" }, 400, env);
  }

  const message = safeString(body.message, 12000);

  if (!message) {
    return json({ error: "Message required; max 12000 chars." }, 400, env);
  }

  const system = safeString(body.system, 4000) ||
    "You are ASTRO AI, a helpful assistant. Be honest about tools and answer in the user's language.";

  const history = (Array.isArray(body.history) ? body.history : [])
    .slice(-12)
    .map((item: any) => ({
      role: item?.role === "assistant" ? "assistant" : "user",
      content: safeString(item?.content, 6000),
    }))
    .filter((item: any) => item.content.length > 0);

  const messages = [
    { role: "system", content: system },
    ...history,
    { role: "user", content: message },
  ];

  if (env.GROQ_API_KEY) {
    try {
      const result = await providerChat(
        "https://api.groq.com/openai/v1/chat/completions",
        env.GROQ_API_KEY,
        "llama-3.3-70b-versatile",
        messages
      );

      return json({ ...result, provider: "groq" }, 200, env);
    } catch (error) {
      console.warn("Groq request failed:", error);
    }
  }

  if (env.OPENROUTER_API_KEY) {
    try {
      const result = await providerChat(
        "https://openrouter.ai/api/v1/chat/completions",
        env.OPENROUTER_API_KEY,
        "meta-llama/llama-3.3-70b-instruct:free",
        messages,
        {
          "HTTP-Referer": "https://astro-ai.app",
          "X-Title": "ASTRO AI",
        }
      );

      return json({ ...result, provider: "openrouter" }, 200, env);
    } catch (error) {
      console.warn("OpenRouter request failed:", error);
    }
  }

  return json({
    error: "No free AI provider currently available. Check API keys and quotas."
  }, 503, env);
}

async function cloudinarySign(request: Request, env: Env, uid: string) {
  if (!env.CLOUDINARY_CLOUD_NAME || !env.CLOUDINARY_API_KEY || !env.CLOUDINARY_API_SECRET) {
    return json({ error: "Cloudinary secrets not configured." }, 503, env);
  }

  let input: any;

  try {
    input = await request.json();
  } catch {
    return json({ error: "Invalid JSON" }, 400, env);
  }

  const type = input.resource_type === "video" ? "video" : "image";

  const requestedFolder = safeString(input.folder, 100)
    .replace(/[^a-zA-Z0-9/_-]/g, "")
    .replace(/\/+/g, "/")
    .replace(/\.\./g, "");

  const folder = `astro/${uid}/${requestedFolder.replace(/^astro\//, "").replace(/^\/+/, "") || "media"}`;
  const timestamp = Math.floor(Date.now() / 1000).toString();
  const params = `folder=${folder}&timestamp=${timestamp}`;
  const signature = await sha1Hex(`${params}${env.CLOUDINARY_API_SECRET}`);

  return json({
    cloud_name: env.CLOUDINARY_CLOUD_NAME,
    api_key: env.CLOUDINARY_API_KEY,
    timestamp,
    folder,
    resource_type: type,
    signature,
  }, 200, env);
}

async function cloudinaryDelete(request: Request, env: Env, uid: string) {
  if (!env.CLOUDINARY_CLOUD_NAME || !env.CLOUDINARY_API_KEY || !env.CLOUDINARY_API_SECRET) {
    return json({ error: "Cloudinary secrets not configured." }, 503, env);
  }

  let input: any;

  try {
    input = await request.json();
  } catch {
    return json({ error: "Invalid JSON" }, 400, env);
  }

  const publicId = safeString(input.public_id, 300);

  if (!publicId.startsWith(`astro/${uid}/`) || publicId.includes("..") || publicId.includes("\\")) {
    return json({ error: "Asset is not owned by this user." }, 403, env);
  }

  const type = input.resource_type === "video" ? "video" : "image";
  const timestamp = Math.floor(Date.now() / 1000).toString();
  const params = `public_id=${publicId}&timestamp=${timestamp}`;
  const signature = await sha1Hex(`${params}${env.CLOUDINARY_API_SECRET}`);

  const form = new URLSearchParams({
    public_id: publicId,
    timestamp,
    api_key: env.CLOUDINARY_API_KEY,
    signature,
  });

  const result = await fetch(
    `https://api.cloudinary.com/v1_1/${env.CLOUDINARY_CLOUD_NAME}/${type}/destroy`,
    { method: "POST", body: form }
  );

  return json(await result.json(), result.status, env);
}

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: corsHeaders(env) });
    }

    const url = new URL(request.url);

    if (request.method === "GET" && url.pathname === "/health") {
      return json({ service: "ASTRO AI Free Backend", status: "ok" }, 200, env);
    }

    try {
      const uid = await requireFirebaseUser(request, env);

      if (request.method === "POST" && url.pathname === "/v1/chat") {
        return await chat(request, env);
      }

      if (request.method === "POST" && url.pathname === "/v1/cloudinary/sign") {
        return await cloudinarySign(request, env, uid);
      }

      if (request.method === "POST" && url.pathname === "/v1/cloudinary/delete") {
        return await cloudinaryDelete(request, env, uid);
      }

      return json({ error: "Not found" }, 404, env);
    } catch (error) {
      if (error instanceof HttpError) {
        return json({ error: error.message }, error.status, env);
      }

      return json({ error: "Backend internal error" }, 500, env);
    }
  },
};
