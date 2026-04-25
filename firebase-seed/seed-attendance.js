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

function employeeCode(prefix, id) {
  return `${prefix}${String(id || "").replace(/[^a-z0-9]/gi, "").toUpperCase()}`;
}

function buildProfileDirectory() {
  const admins = readJson("admins.json").admins || [];
  const managers = readJson("managers.json").managers || [];
  const teamLeaders = readJson("team_leaders.json").team_leaders || [];
  const employees = readJson("employees.json").employees || [];
  const leaderById = new Map(teamLeaders.map((leader) => [leader.id, leader]));

  const directory = new Map();

  admins.forEach((item) => {
    directory.set(item.id, {
      name: item.name,
      role: item.role || "Admin",
      department: departmentToEnum(item.department),
      employeeCode: employeeCode("ADM-", item.id),
    });
  });

  managers.forEach((item) => {
    directory.set(item.id, {
      name: item.name,
      role: item.role || "Manager",
      department: departmentToEnum(item.department),
      employeeCode: employeeCode("MGR-", item.id),
    });
  });

  teamLeaders.forEach((item) => {
    directory.set(item.id, {
      name: item.name,
      role: item.role || "Team Leader",
      department: departmentToEnum(item.department),
      employeeCode: employeeCode("TL-", item.id),
    });
  });

  employees.forEach((item) => {
    const leader = leaderById.get(item.leaderId);
    directory.set(item.id, {
      name: item.name,
      role: item.role || "Employee",
      department: departmentToEnum(leader?.department || item.department),
      employeeCode: employeeCode("EMP-", item.id),
    });
  });

  return directory;
}

function normalizeStatus(status, isHalfDay) {
  const normalized = String(status || "").trim().toLowerCase();
  if (normalized === "late") return "late";
  if (normalized === "absent") return "absent";
  if (normalized === "half day" || normalized === "half_day" || normalized === "halfday" || isHalfDay) {
    return "half day";
  }
  return "present";
}

function buildAttendanceDocs() {
  const directory = buildProfileDirectory();
  const attendance = readJson("attendance.json").attendance || [];

  return attendance.map((item) => {
    const profile = directory.get(item.employeeId) || {};
    const docId = String(item.id || `${item.date}_${item.employeeId}`).trim();

    return {
      docId,
      data: {
        employeeId: String(item.employeeId || "").trim(),
        employeeCode: profile.employeeCode || "",
        employeeName: item.name || profile.name || String(item.employeeId || "").trim(),
        department: profile.department || null,
        roleName: profile.role || "",
        date: String(item.date || "").trim(),
        status: normalizeStatus(item.status, Boolean(item.halfDay)),
        checkIn: item.checkIn || null,
        checkOut: item.checkOut || null,
        halfDay: Boolean(item.halfDay),
        markedBy: "seed-attendance",
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
      },
    };
  });
}

async function commitInChunks(db, docs) {
  const chunkSize = 450;
  for (let index = 0; index < docs.length; index += chunkSize) {
    const batch = db.batch();
    docs.slice(index, index + chunkSize).forEach(({ docId, data }) => {
      batch.set(db.collection("attendance").doc(docId), data, { merge: true });
    });
    await batch.commit();
  }
}

async function main() {
  if (!fs.existsSync(serviceAccountPath)) {
    console.error(`Missing service account key: ${serviceAccountPath}`);
    process.exit(1);
  }

  admin.initializeApp({
    credential: admin.credential.cert(require(serviceAccountPath)),
  });

  const docs = buildAttendanceDocs();
  if (dryRun) {
    console.log(JSON.stringify(docs.slice(0, 10), null, 2));
    console.log(`Total docs: ${docs.length}`);
    return;
  }

  const db = admin.firestore();
  await commitInChunks(db, docs);
  console.log(`Seeded ${docs.length} attendance records.`);
}

main().catch((error) => {
  console.error(error);
  process.exit(1);
});
