const fs = require("fs");
const path = require("path");

let admin;
try {
  admin = require("firebase-admin");
} catch (error) {
  console.error("Missing dependency: firebase-admin");
  console.error("Run: npm install firebase-admin --save-dev");
  process.exit(1);
}

const seedDir = __dirname;
const serviceAccountPath = path.join(seedDir, "serviceAccountKey.json");
const dryRun = process.argv.includes("--dry-run");

function readJson(fileName) {
  return JSON.parse(fs.readFileSync(path.join(seedDir, fileName), "utf8"));
}

function departmentToEnum(value) {
  const normalized = String(value || "").trim().toUpperCase().replace(/\s+/g, "_");
  const supported = new Set([
    "ENGINEERING",
    "PRODUCT",
    "DESIGN",
    "MARKETING",
    "SALES",
    "OPERATIONS",
    "HR",
    "FINANCE",
    "LEGAL",
    "CUSTOMER_SUCCESS",
  ]);
  if (supported.has(normalized)) return normalized;
  if (normalized === "GLOBAL") return "OPERATIONS";
  return "ENGINEERING";
}

function emailFor(id, name) {
  const slug = String(name || id)
    .trim()
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, ".")
    .replace(/(^\.|\.$)/g, "");
  return `${slug || id}@demo.local`;
}

function baseUser(item, accessRole, employeeIdPrefix, extra = {}) {
  const id = String(item.id || "").trim();
  if (!id) throw new Error(`Missing id for ${item.name || accessRole}`);

  return {
    docId: id,
    data: {
      employeeId: `${employeeIdPrefix}${id.replace(/[^a-z0-9]/gi, "").toUpperCase()}`,
      name: item.name || id,
      department: departmentToEnum(item.department),
      role: item.role || accessRole,
      accessRole,
      managerId: extra.managerId || null,
      leaderId: extra.leaderId || "",
      isTeamLeader: extra.isTeamLeader || accessRole === "teamleader",
      joiningDate: admin.firestore.Timestamp.now(),
      email: item.email || emailFor(id, item.name),
      contact: item.contact || "0000000000",
      gender: item.gender || "Other",
      avatar: `https://api.dicebear.com/7.x/initials/png?seed=${encodeURIComponent(item.name || id)}`,
      rbacRole: accessRole === "admin" ? "admin" : "employee",
      isActive: true,
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    },
  };
}

function buildUsers() {
  const admins = readJson("admins.json").admins || [];
  const managers = readJson("managers.json").managers || [];
  const teamLeaders = readJson("team_leaders.json").team_leaders || [];
  const employees = readJson("employees.json").employees || [];

  const managerById = new Map(managers.map((manager) => [manager.id, manager]));
  const leaderById = new Map(teamLeaders.map((leader) => [leader.id, leader]));

  const docs = [
    ...admins.map((item) => baseUser(item, "admin", "ADM-")),
    ...managers.map((item) => baseUser(item, item.role && item.role.toLowerCase().includes("hr") ? "hr" : "manager", "MGR-")),
    ...teamLeaders.map((item) => {
      const manager = managerById.get(item.managerId);
      return baseUser(item, "teamleader", "TL-", {
        managerId: item.managerId || null,
        leaderId: item.managerId || "",
        isTeamLeader: true,
        department: manager?.department,
      });
    }),
    ...employees.map((item) => {
      const leader = leaderById.get(item.leaderId);
      return baseUser(
        {
          ...item,
          department: leader?.department || item.department,
        },
        "employee",
        "EMP-",
        {
          managerId: item.leaderId || null,
          leaderId: item.leaderId || "",
          isTeamLeader: false,
        }
      );
    }),
  ];

  const ids = new Set();
  docs.forEach(({ docId }) => {
    if (ids.has(docId)) throw new Error(`Duplicate id: ${docId}`);
    ids.add(docId);
  });
  return docs;
}

async function main() {
  const docs = buildUsers();

  if (dryRun) {
    console.log(JSON.stringify(docs, null, 2));
    return;
  }

  if (!fs.existsSync(serviceAccountPath)) {
    console.error(`Missing service account key: ${serviceAccountPath}`);
    console.error("Download it from Firebase Console > Project settings > Service accounts.");
    process.exit(1);
  }

  admin.initializeApp({
    credential: admin.credential.cert(require(serviceAccountPath)),
  });

  const db = admin.firestore();
  const batch = db.batch();
  docs.forEach(({ docId, data }) => {
    batch.set(db.collection("users").doc(docId), data, { merge: true });
  });
  await batch.commit();
  console.log(`Imported ${docs.length} documents into users collection.`);
}

main().catch((error) => {
  console.error(error);
  process.exit(1);
});
