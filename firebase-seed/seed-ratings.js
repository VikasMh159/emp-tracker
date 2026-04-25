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

function scoreSet(index) {
  const presets = [
    [5, 5, 4, 5, 5],
    [5, 4, 5, 4, 5],
    [4, 5, 4, 4, 5],
    [4, 4, 5, 4, 4],
    [4, 4, 4, 5, 4],
    [3, 4, 4, 4, 4],
  ];
  return presets[index % presets.length];
}

function uniqueRating(index) {
  const ratings = [
    4.95, 4.88, 4.81, 4.74, 4.67,
    4.59, 4.52, 4.45, 4.38, 4.31,
    4.24, 4.17, 4.10, 4.03, 3.96,
    3.89, 3.82, 3.75, 3.68, 3.61,
    3.54, 3.47, 3.40, 3.33, 3.26,
  ];
  return ratings[index % ratings.length];
}

function buildProfiles() {
  const admins = readJson("admins.json").admins || [];
  const managers = readJson("managers.json").managers || [];
  const teamLeaders = readJson("team_leaders.json").team_leaders || [];
  const employees = readJson("employees.json").employees || [];
  const leaderById = new Map(teamLeaders.map((leader) => [leader.id, leader]));

  return [
    ...admins,
    ...managers,
    ...teamLeaders,
    ...employees.map((employee) => {
      const leader = leaderById.get(employee.leaderId);
      return {
        ...employee,
        department: leader?.department || employee.department || "Engineering",
      };
    }),
  ];
}

function buildEvaluations() {
  return buildProfiles().map((profile, index) => {
    const [qualityOfWork, timeliness, attendance, communication, innovation] = scoreSet(index);
    const overallRating = uniqueRating(index);
    return {
      docId: `seed-rating-${profile.id}`,
      data: {
        employeeId: profile.id,
        employeeName: profile.name,
        department: departmentToEnum(profile.department),
        qualityOfWork,
        timeliness,
        attendance,
        communication,
        innovation,
        overallRating,
        remarks: `Seed rating for ${profile.role || "Staff"}.`,
        evaluatedBy: "system-seed",
        evaluatedAt: admin.firestore.Timestamp.now(),
        period: "April 2026",
      },
    };
  });
}

async function main() {
  if (!fs.existsSync(serviceAccountPath)) {
    console.error(`Missing service account key: ${serviceAccountPath}`);
    process.exit(1);
  }

  admin.initializeApp({
    credential: admin.credential.cert(require(serviceAccountPath)),
  });

  const evaluations = buildEvaluations();
  if (dryRun) {
    console.log(JSON.stringify(evaluations, null, 2));
    return;
  }

  const db = admin.firestore();
  const batch = db.batch();
  evaluations.forEach(({ docId, data }) => {
    batch.set(db.collection("performance").doc(docId), data, { merge: true });
  });
  await batch.commit();
  console.log(`Seeded ${evaluations.length} performance ratings.`);
}

main().catch((error) => {
  console.error(error);
  process.exit(1);
});
