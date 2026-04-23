/**
 * SeedData.kt - Run this once as a one-shot script from a debug build
 * or paste into a Firebase Cloud Function to populate sample data.
 *
 * Invoke from a debug Activity: SeedData.seed(firestore)
 */

package com.ept.tracker.debug

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.util.Calendar

object SeedData {

    suspend fun seed(db: FirebaseFirestore) {
        seedEmployees(db)
        seedTasks(db)
        seedPerformance(db)
    }

    private suspend fun seedEmployees(db: FirebaseFirestore) {
        val employees = listOf(
            mapOf(
                "employeeId" to "EMP001",
                "name" to "Alice Johnson",
                "department" to "ENGINEERING",
                "role" to "Senior Android Developer",
                "joiningDate" to Timestamp(timestampFor(2022, 1, 10)),
                "email" to "alice.johnson@company.com",
                "contact" to "9876543210",
                "isActive" to true,
                "createdAt" to Timestamp.now()
            ),
            mapOf(
                "employeeId" to "EMP002",
                "name" to "Bob Martinez",
                "department" to "PRODUCT",
                "role" to "Product Manager",
                "joiningDate" to Timestamp(timestampFor(2021, 6, 1)),
                "email" to "bob.martinez@company.com",
                "contact" to "9123456789",
                "isActive" to true,
                "createdAt" to Timestamp.now()
            ),
            mapOf(
                "employeeId" to "EMP003",
                "name" to "Carol Smith",
                "department" to "DESIGN",
                "role" to "UI/UX Lead",
                "joiningDate" to Timestamp(timestampFor(2023, 3, 15)),
                "email" to "carol.smith@company.com",
                "contact" to "9001234567",
                "isActive" to true,
                "createdAt" to Timestamp.now()
            ),
            mapOf(
                "employeeId" to "EMP004",
                "name" to "David Lee",
                "department" to "ENGINEERING",
                "role" to "Backend Engineer",
                "joiningDate" to Timestamp(timestampFor(2020, 11, 20)),
                "email" to "david.lee@company.com",
                "contact" to "9988776655",
                "isActive" to true,
                "createdAt" to Timestamp.now()
            ),
            mapOf(
                "employeeId" to "EMP005",
                "name" to "Eve Williams",
                "department" to "MARKETING",
                "role" to "Digital Marketing Specialist",
                "joiningDate" to Timestamp(timestampFor(2023, 7, 5)),
                "email" to "eve.williams@company.com",
                "contact" to "9876012345",
                "isActive" to true,
                "createdAt" to Timestamp.now()
            )
        )
        val empCol = db.collection("employees")
        employees.forEach { emp ->
            empCol.add(emp).await()
        }
        println("Seeded ${employees.size} employees")
    }

    private suspend fun seedTasks(db: FirebaseFirestore) {
        val empDocs = db.collection("employees").get().await()
        val empIds = empDocs.documents.map { it.id }
        if (empIds.isEmpty()) return

        val tasks = listOf(
            mapOf(
                "taskId" to "TASK-001",
                "title" to "Implement login screen",
                "description" to "Build the login screen with Firebase Auth integration following Material 3 guidelines",
                "assignedTo" to empIds[0],
                "assignedToName" to "Alice Johnson",
                "assignedBy" to "admin",
                "deadline" to Timestamp(timestampFor(2025, 8, 30)),
                "assignedDate" to Timestamp.now(),
                "priority" to "HIGH",
                "status" to "IN_PROGRESS"
            ),
            mapOf(
                "taskId" to "TASK-002",
                "title" to "Design onboarding flow",
                "description" to "Create wireframes and prototypes for the new user onboarding experience with 3 steps",
                "assignedTo" to empIds.getOrElse(2) { empIds[0] },
                "assignedToName" to "Carol Smith",
                "assignedBy" to "admin",
                "deadline" to Timestamp(timestampFor(2025, 9, 15)),
                "assignedDate" to Timestamp.now(),
                "priority" to "MEDIUM",
                "status" to "PENDING"
            ),
            mapOf(
                "taskId" to "TASK-003",
                "title" to "API performance optimisation",
                "description" to "Profile and optimise the REST APIs to achieve sub-200ms p95 response times",
                "assignedTo" to empIds.getOrElse(3) { empIds[0] },
                "assignedToName" to "David Lee",
                "assignedBy" to "admin",
                "deadline" to Timestamp(timestampFor(2025, 8, 20)),
                "assignedDate" to Timestamp.now(),
                "priority" to "HIGH",
                "status" to "COMPLETED"
            ),
            mapOf(
                "taskId" to "TASK-004",
                "title" to "Q3 marketing campaign",
                "description" to "Plan and execute the Q3 social media marketing campaign with KPIs and reporting",
                "assignedTo" to empIds.getOrElse(4) { empIds[0] },
                "assignedToName" to "Eve Williams",
                "assignedBy" to "admin",
                "deadline" to Timestamp(timestampFor(2025, 10, 1)),
                "assignedDate" to Timestamp.now(),
                "priority" to "MEDIUM",
                "status" to "IN_PROGRESS"
            )
        )

        val tasksCol = db.collection("tasks")
        tasks.forEach { tasksCol.add(it).await() }
        println("Seeded ${tasks.size} tasks")
    }

    private suspend fun seedPerformance(db: FirebaseFirestore) {
        val empDocs = db.collection("employees").get().await()
        if (empDocs.isEmpty) return

        val evaluations = empDocs.documents.flatMap { doc ->
            val name = doc.getString("name") ?: "Unknown"
            val dept = doc.getString("department") ?: "ENGINEERING"
            listOf(
                mapOf(
                    "employeeId" to doc.id,
                    "employeeName" to name,
                    "department" to dept,
                    "qualityOfWork" to (3..5).random(),
                    "timeliness" to (3..5).random(),
                    "attendance" to (4..5).random(),
                    "communication" to (3..5).random(),
                    "innovation" to (2..5).random(),
                    "overallRating" to 4.0f,
                    "remarks" to "Good work this quarter. Keep up the excellent performance.",
                    "evaluatedBy" to "admin",
                    "evaluatedAt" to Timestamp.now(),
                    "period" to "2024-Q4"
                ),
                mapOf(
                    "employeeId" to doc.id,
                    "employeeName" to name,
                    "department" to dept,
                    "qualityOfWork" to (2..5).random(),
                    "timeliness" to (2..5).random(),
                    "attendance" to (3..5).random(),
                    "communication" to (3..5).random(),
                    "innovation" to (2..4).random(),
                    "overallRating" to 3.5f,
                    "remarks" to "Solid progress. Some areas to improve in Q1.",
                    "evaluatedBy" to "admin",
                    "evaluatedAt" to Timestamp.now(),
                    "period" to "2025-Q1"
                )
            )
        }

        val col = db.collection("performance")
        evaluations.forEach { col.add(it).await() }
        println("Seeded ${evaluations.size} performance evaluations")
    }

    private fun timestampFor(year: Int, month: Int, day: Int): java.util.Date {
        return Calendar.getInstance().apply {
            set(year, month - 1, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.time
    }
}
