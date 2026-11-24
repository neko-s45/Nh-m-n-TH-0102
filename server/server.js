// Server mô phỏng cho NgonNow. Chỉ cần Node 18+, không cần cài thêm gói.
//   node server.js
// Biến môi trường:
//   API_KEY=dev-key               khoá app phải gửi trong header X-API-Key (khớp api.key trong local.properties)
//   AUTH_MODE=dev|firebase        dev: chỉ giải mã token (dùng để test); firebase: kiểm tra chữ ký thật
//   FIREBASE_PROJECT_ID=...       bắt buộc khi AUTH_MODE=firebase
const http = require("http");
const fs = require("fs");
const path = require("path");
const crypto = require("crypto");

const PORT = process.env.PORT || 3000;
const API_KEY = process.env.API_KEY || "dev-key";
const AUTH_MODE = process.env.AUTH_MODE || "dev";
const PROJECT_ID = process.env.FIREBASE_PROJECT_ID || "";
const CERTS_URL = "https://www.googleapis.com/robot/v1/metadata/x509/securetoken@system.gserviceaccount.com";

const CATALOG = path.join(__dirname, "catalog.json");
const DB = path.join(__dirname, "data.json");

// ---------- lưu trữ đơn giản bằng file JSON ----------
function readDb() {
  const empty = { orders: [], reviews: [], profiles: {}, addresses: {} };
  try { return { ...empty, ...JSON.parse(fs.readFileSync(DB, "utf8")) }; } catch { return empty; }
}
function writeDb(db) { fs.writeFileSync(DB, JSON.stringify(db, null, 2)); }

// ---------- xác thực Firebase ID token ----------
const b64 = (s) => Buffer.from(s, "base64url");
let certCache = { certs: null, expires: 0 };

async function getCerts() {
  if (process.env.FIREBASE_CERTS_FILE) return JSON.parse(fs.readFileSync(process.env.FIREBASE_CERTS_FILE, "utf8"));
  if (certCache.certs && Date.now() < certCache.expires) return certCache.certs;
  const res = await fetch(CERTS_URL);
  const maxAge = /max-age=(\d+)/.exec(res.headers.get("cache-control") || "");
  certCache = { certs: await res.json(), expires: Date.now() + (maxAge ? +maxAge[1] : 3600) * 1000 };
  return certCache.certs;
}

/** Trả về uid nếu token hợp lệ, ngược lại ném lỗi. */
async function verifyToken(token) {
  const parts = token.split(".");
  if (parts.length !== 3) throw new Error("Token sai định dạng");
  const header = JSON.parse(b64(parts[0]).toString());
  const payload = JSON.parse(b64(parts[1]).toString());
  const now = Math.floor(Date.now() / 1000);
  if (payload.exp && payload.exp < now) throw new Error("Token đã hết hạn");

  if (AUTH_MODE === "firebase") {
    if (!PROJECT_ID) throw new Error("Server chưa đặt FIREBASE_PROJECT_ID");
    if (header.alg !== "RS256") throw new Error("Thuật toán không hợp lệ");
    const cert = (await getCerts())[header.kid];
    if (!cert) throw new Error("Không tìm thấy khoá ký");
    const ok = crypto.createVerify("RSA-SHA256").update(parts[0] + "." + parts[1]).verify(cert, b64(parts[2]));
    if (!ok) throw new Error("Chữ ký không hợp lệ");
    if (payload.aud !== PROJECT_ID) throw new Error("Sai project");
    if (payload.iss !== "https://securetoken.google.com/" + PROJECT_ID) throw new Error("Sai issuer");
  }
  const uid = payload.user_id || payload.sub;
  if (!uid) throw new Error("Token không có uid");
  return { uid, email: payload.email || "" };
}

// ---------- tiện ích HTTP ----------
function send(res, code, body) {
  res.writeHead(code, { "Content-Type": "application/json; charset=utf-8" });
  res.end(JSON.stringify(body));
}
function readBody(req) {
  return new Promise((resolve, reject) => {
    let data = "";
    req.on("data", (c) => (data += c));
    req.on("end", () => { try { resolve(JSON.parse(data || "{}")); } catch (e) { reject(e); } });
  });
}

const server = http.createServer(async (req, res) => {
  const url = new URL(req.url, "http://x");
  const p = url.pathname;
  console.log(new Date().toISOString(), req.method, p);
  try {
    if (req.method === "GET" && p === "/health") return send(res, 200, { ok: true });

    // Mọi endpoint khác cần API key
    if (req.headers["x-api-key"] !== API_KEY) return send(res, 401, { error: "Thiếu hoặc sai API key" });

    // Catalog chỉ cần API key
    if (req.method === "GET" && p === "/catalog")
      return send(res, 200, JSON.parse(fs.readFileSync(CATALOG, "utf8")));

    // Các endpoint còn lại cần đăng nhập
    const auth = /^Bearer (.+)$/.exec(req.headers["authorization"] || "");
    if (!auth) return send(res, 401, { error: "Chưa đăng nhập" });
    let user;
    try { user = await verifyToken(auth[1]); } catch (e) { return send(res, 401, { error: String(e.message || e) }); }
    const uid = user.uid;
    const db = readDb();

    // ===== NGƯỜI 1: hồ sơ và địa chỉ =====
    if (p === "/me" && req.method === "GET") {
      const prof = db.profiles[uid];
      return prof ? send(res, 200, prof) : send(res, 404, { error: "Chưa có hồ sơ" });
    }
    if (p === "/me" && req.method === "PUT") {
      const b = await readBody(req);
      const old = db.profiles[uid];
      if (old && b.updatedAt && b.updatedAt < old.updatedAt) return send(res, 200, old); // last-write-wins
      db.profiles[uid] = {
        uid, name: String(b.name || "").slice(0, 100), phone: String(b.phone || "").slice(0, 20),
        email: b.email || user.email, updatedAt: b.updatedAt || Date.now(),
      };
      writeDb(db);
      return send(res, 200, db.profiles[uid]);
    }
    if (p === "/me/addresses" && req.method === "GET")
      return send(res, 200, db.addresses[uid] || []);

    const am = /^\/me\/addresses\/([\w-]+)$/.exec(p);
    if (am && req.method === "PUT") {
      const b = await readBody(req);
      if (!b.line) return send(res, 400, { error: "Thiếu địa chỉ" });
      const list = db.addresses[uid] || (db.addresses[uid] = []);
      const item = { id: am[1], label: String(b.label || "Nhà"), line: String(b.line), updatedAt: b.updatedAt || Date.now() };
      const i = list.findIndex((x) => x.id === am[1]);
      if (i >= 0) list[i] = item; else list.push(item);
      writeDb(db);
      return send(res, 200, item);
    }
    if (am && req.method === "DELETE") {
      db.addresses[uid] = (db.addresses[uid] || []).filter((x) => x.id !== am[1]);
      writeDb(db);
      return send(res, 200, { ok: true });
    }

    // ===== NGƯỜI 3: đơn hàng (idempotent theo id) =====
    if (req.method === "POST" && p === "/orders") {
      const order = await readBody(req);
      if (!order.id || !Array.isArray(order.items) || order.items.length === 0)
        return send(res, 400, { error: "Đơn hàng không hợp lệ" });
      if (!db.orders.find((o) => o.id === order.id)) {
        db.orders.push({ ...order, userId: uid, status: "CONFIRMED", receivedAt: Date.now() });
        writeDb(db);
      }
      return send(res, 200, { id: order.id, status: "CONFIRMED" });
    }
    if (req.method === "GET" && p === "/orders")
      return send(res, 200, db.orders.filter((o) => o.userId === uid));

    // ===== NGƯỜI 2: đánh giá (idempotent theo id) =====
    if (req.method === "POST" && p === "/reviews") {
      const r = await readBody(req);
      if (!r.id || !r.foodId || !r.text) return send(res, 400, { error: "Đánh giá không hợp lệ" });
      if (!db.reviews.find((x) => x.id === r.id)) { db.reviews.push({ ...r, userId: uid }); writeDb(db); }
      return send(res, 200, { id: r.id });
    }
    if (req.method === "GET" && p.startsWith("/reviews/"))
      return send(res, 200, db.reviews.filter((r) => r.foodId === p.split("/")[2]));

    send(res, 404, { error: "Not found" });
  } catch (e) {
    send(res, 500, { error: String(e) });
  }
});

server.listen(PORT, () =>
  console.log(`NgonNow server: http://localhost:${PORT}  (AUTH_MODE=${AUTH_MODE})`));
