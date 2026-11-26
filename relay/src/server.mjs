import http from "node:http";
import fs from "node:fs";
import path from "node:path";
import { createProviders } from "./providers.mjs";

function loadEnv() {
  const values = { ...process.env };
  const file = path.resolve(import.meta.dirname, "../../.env");
  if (fs.existsSync(file)) {
    for (const line of fs.readFileSync(file, "utf8").split(/\r?\n/)) {
      const match = line.trim().match(/^([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.*)$/);
      if (match && !values[match[1]]) values[match[1]] = match[2].replace(/^['"]|['"]$/g, "");
    }
  }
  return values;
}

const env = loadEnv();
let serviceKey = env.DATA_GO_KR_SERVICE_KEY?.trim();
if (!serviceKey) throw new Error("DATA_GO_KR_SERVICE_KEY is required");
try { if (/%[0-9a-f]{2}/i.test(serviceKey)) serviceKey = decodeURIComponent(serviceKey); } catch { /* keep original */ }

const host = env.HOST || "127.0.0.1";
const port = Number(env.PORT || 8787);
const accessToken = env.ACHACHA_RELAY_TOKEN?.trim();
if (!accessToken && !["127.0.0.1", "localhost", "::1"].includes(host) && env.ALLOW_INSECURE_NO_TOKEN !== "true") {
  throw new Error("ACHACHA_RELAY_TOKEN is required for non-loopback binding");
}

const providers = createProviders(serviceKey);
const cache = new Map();
const rate = new Map();

function json(response, status, body) {
  response.writeHead(status, { "content-type": "application/json; charset=utf-8", "cache-control": "no-store", "x-content-type-options": "nosniff" });
  response.end(JSON.stringify(body));
}

function value(url, name, max = 100) {
  return (url.searchParams.get(name) || "").trim().slice(0, max);
}

async function cached(key, task) {
  const previous = cache.get(key);
  if (previous && Date.now() - previous.at < 15_000) return previous.value;
  const result = await task();
  cache.set(key, { at: Date.now(), value: result });
  return result;
}

const server = http.createServer(async (request, response) => {
  try {
    if (request.method !== "GET") return json(response, 405, { error: "METHOD_NOT_ALLOWED" });
    if (accessToken && request.headers.authorization !== `Bearer ${accessToken}`) return json(response, 401, { error: "UNAUTHORIZED" });
    const ip = request.socket.remoteAddress || "unknown";
    const current = rate.get(ip) || { minute: Math.floor(Date.now() / 60_000), count: 0 };
    const minute = Math.floor(Date.now() / 60_000);
    if (current.minute !== minute) { current.minute = minute; current.count = 0; }
    if (++current.count > 60) return json(response, 429, { error: "RATE_LIMITED" });
    rate.set(ip, current);

    const url = new URL(request.url, `http://${host}:${port}`);
    if (url.pathname === "/health") return json(response, 200, { status: "ok" });
    const region = value(url, "region", 10).toUpperCase();
    if (!["SEOUL", "GYEONGGI"].includes(region)) return json(response, 400, { error: "INVALID_REGION" });

    let result;
    if (url.pathname === "/v1/stops") {
      const query = value(url, "query", 50);
      if (query.length < 2) return json(response, 400, { error: "QUERY_TOO_SHORT" });
      result = await cached(`stops:${region}:${query}`, () => providers.searchStops(region, query));
    } else if (url.pathname === "/v1/routes") {
      const stopId = value(url, "stopId", 30);
      const publicNumber = value(url, "publicNumber", 20);
      if (!stopId || (region === "SEOUL" && !publicNumber)) return json(response, 400, { error: "MISSING_STOP" });
      result = await cached(`routes:${region}:${stopId}:${publicNumber}`, () => providers.routes(region, stopId, publicNumber));
    } else if (url.pathname === "/v1/arrivals") {
      const stopId = value(url, "stopId", 30);
      const routeId = value(url, "routeId", 30);
      const stopOrder = value(url, "stopOrder", 10);
      if (!stopId || !routeId || !stopOrder) return json(response, 400, { error: "MISSING_ROUTE" });
      result = await cached(`arrivals:${region}:${stopId}:${routeId}:${stopOrder}`, () => providers.arrivals(region, stopId, routeId, stopOrder));
    } else {
      return json(response, 404, { error: "NOT_FOUND" });
    }
    json(response, 200, { data: result });
  } catch (error) {
    const code = String(error?.message || "INTERNAL_ERROR").startsWith("UPSTREAM_") ? "UPSTREAM_ERROR" : "INTERNAL_ERROR";
    json(response, 502, { error: code });
  }
});

server.listen(port, host, () => {
  console.log(`Achacha relay listening on ${host}:${port}`);
  console.log("Credentials and request URLs are never logged.");
});
