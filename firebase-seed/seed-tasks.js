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

function normalizePriority(value) {
  const normalized = String(value || "").trim().toUpperCase();
  if (normalized === "HIGH") return "HIGH";
  if (normalized === "LOW") return "LOW";
  return "MEDIUM";
}

function normalizeStatus(value) {
  const normalized = String(value || "").trim().toUpperCase().replace(/\s+/g, "_");
  if (normalized === "IN_PROGRESS") return "IN_PROGRESS";
  if (normalized === "COMPLETED") return "COMPLETED";
  if (normalized === "REVIEWED") return "REVIEWED";
  return "PENDING";
}

function toTimestamp(dateText, timeText) {
  const iso = `${String(dateText).trim()}T${timeText}Z`;
  return admin.firestore.Timestamp.fromDate(new Date(iso));
}

function buildEmployeeDirectory() {
  const employees = readJson("employees.json").employees || [];
  const leaders = readJson("team_leaders.json").team_leaders || [];
  const leaderById = new Map(leaders.map((leader) => [leader.id, leader]));

  return employees.map((employee) => ({
    ...employee,
    department: leaderById.get(employee.leaderId)?.department || "Engineering",
  }));
}

function buildLeaderDirectory() {
  const leaders = readJson("team_leaders.json").team_leaders || [];
  return new Map(leaders.map((leader) => [leader.id, leader]));
}

function chooseAssignee(task, employees) {
  const targetRole = String(task.targetRole || "").trim().toLowerCase();
  const directRoleMatch = employees.find((employee) =>
    employee.leaderId === task.assignedBy &&
    String(employee.role || "").trim().toLowerCase() === targetRole
  );
  if (directRoleMatch) return directRoleMatch;

  const sameLeaderFallback = employees.find((employee) => employee.leaderId === task.assignedBy);
  if (sameLeaderFallback) return sameLeaderFallback;

  const anyRoleMatch = employees.find((employee) =>
    String(employee.role || "").trim().toLowerCase() === targetRole
  );
  return anyRoleMatch || null;
}

function buildDescription(task, assignee) {
  const project = String(task.project || "General project").trim();
  const team = String(task.team || "General").trim();
  const role = String(task.targetRole || assignee?.role || "Employee").trim();
  return `${project}: ${task.title}. Team: ${team}. Target role: ${role}. Delivery window ${task.startDate} to ${task.endDate}.`;
}

function buildTaskDocs() {
  const employees = buildEmployeeDirectory();
  const leaders = buildLeaderDirectory();
  const tasks = readJson("tasks.json").tasks || [];

  return tasks.map((task, index) => {
    const assignee = chooseAssignee(task, employees);
    if (!assignee) {
      throw new Error(`No assignee found for task ${task.id || task.title}`);
    }

    const leader = leaders.get(task.assignedBy) || {};
    const description = buildDescription(task, assignee);
    const startHour = index % 2 === 0 ? "09:30:00" : "10:00:00";
    const endHour = task.status && String(task.status).toLowerCase().includes("completed")
      ? "18:00:00"
      : "17:30:00";

    return {
      docId: String(task.id || `task-${index + 1}`).trim(),
      data: {
        taskId: `TASK-${String(task.id || index + 1).replace(/[^a-z0-9]/gi, "").toUpperCase()}`,
        title: String(task.title || "Untitled Task").trim(),
        description,
        assignedTo: assignee.id,
        assignedToName: assignee.name,
        assignedBy: String(task.assignedBy || leader.id || "").trim(),
        assignedByName: String(task.assignedByName || leader.name || "").trim(),
        priority: normalizePriority(task.priority),
        deadline: toTimestamp(task.endDate, endHour),
        status: normalizeStatus(task.status),
        timestamp: toTimestamp(task.startDate, startHour),
        updatedAt: toTimestamp(task.endDate, endHour),
      },
    };
  });
}

async function commitInChunks(db, docs) {
  const chunkSize = 400;
  for (let index = 0; index < docs.length; index += chunkSize) {
    const batch = db.batch();
    docs.slice(index, index + chunkSize).forEach(({ docId, data }) => {
      batch.set(db.collection("tasks").doc(docId), data, { merge: true });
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

  const docs = buildTaskDocs();
  if (dryRun) {
    console.log(JSON.stringify(docs, null, 2));
    return;
  }

  const db = admin.firestore();
  await commitInChunks(db, docs);
  console.log(`Seeded ${docs.length} task records.`);
}

main().catch((error) => {
  console.error(error);
  process.exit(1);
});
