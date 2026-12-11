// Firebase Cloud Function: التحقق من كلمة سر الأدمن على السيرفر
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const admin = require("firebase-admin");
const crypto = require("crypto");
admin.initializeApp();

exports.activateAdmin = onCall(async (req) => {
  if (!req.auth) throw new HttpsError("unauthenticated", "سجل الدخول أولاً");
  const ref = admin.firestore().doc(`adminSecrets/${req.auth.uid}`);
  const data = await admin.firestore().runTransaction(async (t) => {
    const d = (await t.get(ref)).data();
    if (!d || d.attempts >= 5) throw new HttpsError("permission-denied", "غير مسموح");
    t.update(ref, { attempts: d.attempts + 1 });
    return d;
  });
  const hash = crypto.scryptSync(String(req.data.password), data.salt, 32);
  if (!crypto.timingSafeEqual(hash, Buffer.from(data.hash, "hex")))
    throw new HttpsError("permission-denied", "غير مسموح");
  await ref.update({ attempts: 0 });
  await admin.auth().setCustomUserClaims(req.auth.uid, { admin: true, pro: true });
  return { ok: true };
});
