// تشغله على جهازك: ADMIN_PASS='كلمة جديدة' node server_setAdmin.js <UID>
const admin = require("firebase-admin");
const crypto = require("crypto");
admin.initializeApp();
const salt = crypto.randomBytes(16).toString("hex");
const hash = crypto.scryptSync(process.env.ADMIN_PASS, salt, 32).toString("hex");
admin.firestore().doc(`adminSecrets/${process.argv[2]}`).set({ salt, hash, attempts: 0 })
  .then(() => console.log("تم"));
