# Firebase Role Seed Guide

Current app ke liye primary collection `users` hai, `employees` nahi.

Sabse important rule:
- Firebase Authentication me user create karo.
- Firestore me `users/{uid}` document banao.
- `uid` exactly us Auth user ka same UID hona chahiye.

Agar `users` doc ID Auth UID se match nahi karega to login ke baad Firestore rules fail karenge.

## Supported Roles

| Access Role | Display |
|---|---|
| `admin` | Admin |
| `manager` | Manager |
| `teamleader` | Team Leader |
| `hr` | HR Manager |
| `employee` | Employee |

## Login Logic

App login me user:
- email ya employee ID enter kar sakta hai
- password enter karta hai
- role select karta hai

App pehle `users` collection me matching active user dhoondhta hai, phir uske email se Firebase Auth login karta hai.

Isliye har user ke liye 2 jagah data chahiye:
- Firebase Authentication
- Firestore `users` collection

## Step 1: Firebase Auth Users

Authentication -> Users me ye users create karo:

| Role | Email | Password | Employee ID |
|---|---|---|---|
| Admin | `mvvikas159@gmail.com` | Firebase Auth password | `ADM001` |
| Manager | `superferbvikas5968@gmail.com` | Firebase Auth password | `MGR001` |
| Team Leader | `231263131008seticse@gmail.com` | Firebase Auth password | `TL001` |
| HR | `ghostcodex32@gmail.com` | Firebase Auth password | `HR001` |
| Employee | `ghostcodex30@gmail.com` | Firebase Auth password | `EMP001` |

Current UID mapping:

| Role | Example UID Placeholder |
|---|---|
| Admin | `SVLc11Fu1fftu0NeJpPvVzF3a6A2` |
| Manager | `iEKVpmJDuyeneg16Otr1gY9MYtE2` |
| Team Leader | `efVVSRh48kMVmYITd5RKIlxyIUP2` |
| HR | `eqRjHFQwmtemqSBeBDTp7wvwjWC3` |
| Employee | `Fmtb54dpNvWFjiwk2ujwcpS3n843` |

## Step 2: Firestore `users` Collection

Collection name:

```text
users
```

Document IDs:

```text
SVLc11Fu1fftu0NeJpPvVzF3a6A2
iEKVpmJDuyeneg16Otr1gY9MYtE2
efVVSRh48kMVmYITd5RKIlxyIUP2
eqRjHFQwmtemqSBeBDTp7wvwjWC3
Fmtb54dpNvWFjiwk2ujwcpS3n843
```

### `users/SVLc11Fu1fftu0NeJpPvVzF3a6A2`

```json
{
  "employeeId": "ADM001",
  "name": "System Admin",
  "department": "OPERATIONS",
  "role": "Administrator",
  "accessRole": "admin",
  "managerId": null,
  "joiningDate": "2024-01-01T00:00:00Z",
  "email": "mvvikas159@gmail.com",
  "contact": "9999999991",
  "profileImageUrl": null,
  "isActive": true,
  "createdAt": "2026-04-21T00:00:00Z",
  "updatedAt": "2026-04-21T00:00:00Z"
}
```

### `users/iEKVpmJDuyeneg16Otr1gY9MYtE2`

```json
{
  "employeeId": "MGR001",
  "name": "Raj Manager",
  "department": "ENGINEERING",
  "role": "Engineering Manager",
  "accessRole": "manager",
  "managerId": null,
  "joiningDate": "2024-01-10T00:00:00Z",
  "email": "superferbvikas5968@gmail.com",
  "contact": "9999999992",
  "profileImageUrl": null,
  "isActive": true,
  "createdAt": "2026-04-21T00:00:00Z",
  "updatedAt": "2026-04-21T00:00:00Z"
}
```

### `users/efVVSRh48kMVmYITd5RKIlxyIUP2`

```json
{
  "employeeId": "TL001",
  "name": "Neha Teamlead",
  "department": "ENGINEERING",
  "role": "Android Team Lead",
  "accessRole": "teamleader",
  "managerId": null,
  "joiningDate": "2024-02-01T00:00:00Z",
  "email": "231263131008seticse@gmail.com",
  "contact": "9999999993",
  "profileImageUrl": null,
  "isActive": true,
  "createdAt": "2026-04-21T00:00:00Z",
  "updatedAt": "2026-04-21T00:00:00Z"
}
```

### `users/eqRjHFQwmtemqSBeBDTp7wvwjWC3`

```json
{
  "employeeId": "HR001",
  "name": "Pooja HR",
  "department": "HR",
  "role": "HR Manager",
  "accessRole": "hr",
  "managerId": null,
  "joiningDate": "2024-01-15T00:00:00Z",
  "email": "ghostcodex32@gmail.com",
  "contact": "9999999994",
  "profileImageUrl": null,
  "isActive": true,
  "createdAt": "2026-04-21T00:00:00Z",
  "updatedAt": "2026-04-21T00:00:00Z"
}
```

### `users/Fmtb54dpNvWFjiwk2ujwcpS3n843`

```json
{
  "employeeId": "EMP001",
  "name": "Amit Employee",
  "department": "ENGINEERING",
  "role": "Android Developer",
  "accessRole": "employee",
  "managerId": "iEKVpmJDuyeneg16Otr1gY9MYtE2",
  "joiningDate": "2024-03-01T00:00:00Z",
  "email": "ghostcodex30@gmail.com",
  "contact": "9999999995",
  "profileImageUrl": null,
  "isActive": true,
  "createdAt": "2026-04-21T00:00:00Z",
  "updatedAt": "2026-04-21T00:00:00Z"
}
```

## Step 3: Optional Extra Employees Under Manager

Agar manager/teamleader ke dashboard me employees dikhane hain to extra employee docs add karo.

### `users/UID_EMPLOYEE_2`

```json
{
  "employeeId": "EMP002",
  "name": "Sana QA",
  "department": "ENGINEERING",
  "role": "QA Engineer",
  "accessRole": "employee",
  "managerId": "iEKVpmJDuyeneg16Otr1gY9MYtE2",
  "joiningDate": "2024-03-10T00:00:00Z",
  "email": "sana@company.com",
  "contact": "9999999996",
  "profileImageUrl": null,
  "isActive": true,
  "createdAt": "2026-04-21T00:00:00Z",
  "updatedAt": "2026-04-21T00:00:00Z"
}
```

### `users/UID_EMPLOYEE_3`

```json
{
  "employeeId": "EMP003",
  "name": "Vikram Backend",
  "department": "ENGINEERING",
  "role": "Backend Developer",
  "accessRole": "employee",
  "managerId": "efVVSRh48kMVmYITd5RKIlxyIUP2",
  "joiningDate": "2024-03-15T00:00:00Z",
  "email": "vikram@company.com",
  "contact": "9999999997",
  "profileImageUrl": null,
  "isActive": true,
  "createdAt": "2026-04-21T00:00:00Z",
  "updatedAt": "2026-04-21T00:00:00Z"
}
```

## Step 4: `tasks` Collection Sample Data

Collection name:

```text
tasks
```

`assignedTo` aur `assignedBy` me Firestore `users` document IDs use honge.

### Sample Task 1

```json
{
  "taskId": "TASK-001",
  "title": "Implement login validation",
  "description": "Validate login with selected role and Firebase Auth mapping.",
  "assignedTo": "Fmtb54dpNvWFjiwk2ujwcpS3n843",
  "assignedToName": "Amit Employee",
  "assignedBy": "iEKVpmJDuyeneg16Otr1gY9MYtE2",
  "assignedByName": "Raj Manager",
  "priority": "HIGH",
  "deadline": "2026-04-30T18:00:00Z",
  "status": "PENDING",
  "timestamp": "2026-04-21T10:00:00Z",
  "updatedAt": "2026-04-21T10:00:00Z"
}
```

### Sample Task 2

```json
{
  "taskId": "TASK-002",
  "title": "Prepare employee report",
  "description": "Generate monthly performance summary for engineering team.",
  "assignedTo": "UID_EMPLOYEE_2",
  "assignedToName": "Sana QA",
  "assignedBy": "iEKVpmJDuyeneg16Otr1gY9MYtE2",
  "assignedByName": "Raj Manager",
  "priority": "MEDIUM",
  "deadline": "2026-05-05T18:00:00Z",
  "status": "IN_PROGRESS",
  "timestamp": "2026-04-21T11:00:00Z",
  "updatedAt": "2026-04-21T11:00:00Z"
}
```

## Step 5: `performance` Collection Sample Data

Collection name:

```text
performance
```

`employeeId` me employee ka Firestore document ID use hota hai.

### Sample Evaluation 1

```json
{
  "employeeId": "Fmtb54dpNvWFjiwk2ujwcpS3n843",
  "employeeName": "Amit Employee",
  "department": "ENGINEERING",
  "qualityOfWork": 4,
  "timeliness": 5,
  "attendance": 5,
  "communication": 4,
  "innovation": 4,
  "overallRating": 4.4,
  "remarks": "Consistent delivery and good ownership.",
  "evaluatedBy": "iEKVpmJDuyeneg16Otr1gY9MYtE2",
  "evaluatedAt": "2026-04-21T12:00:00Z",
  "period": "2026-Q2"
}
```

### Sample Evaluation 2

```json
{
  "employeeId": "UID_EMPLOYEE_2",
  "employeeName": "Sana QA",
  "department": "ENGINEERING",
  "qualityOfWork": 4,
  "timeliness": 4,
  "attendance": 5,
  "communication": 4,
  "innovation": 3,
  "overallRating": 4.0,
  "remarks": "Reliable execution with strong testing coverage.",
  "evaluatedBy": "iEKVpmJDuyeneg16Otr1gY9MYtE2",
  "evaluatedAt": "2026-04-21T12:15:00Z",
  "period": "2026-Q2"
}
```

## Console Entry Notes

Firebase Console me date fields add karte waqt:
- `joiningDate`
- `createdAt`
- `updatedAt`
- `deadline`
- `timestamp`
- `evaluatedAt`

in sab ko `Timestamp` type me add karo, plain string mat rakho.

## Minimum Data Needed For Login Only

Agar abhi sirf login test karna hai to bas ye enough hai:
- Firebase Auth me 1 user create karo
- `users/{same_auth_uid}` document banao
- fields required:
  - `employeeId`
  - `name`
  - `department`
  - `role`
  - `accessRole`
  - `email`
  - `isActive`

Recommended full set:
- `managerId`
- `joiningDate`
- `contact`
- `profileImageUrl`
- `createdAt`
- `updatedAt`

## Best Test Combinations

| Login Input | Password | Selected Role |
|---|---|---|
| `mvvikas159@gmail.com` | Firebase Auth password | `admin` |
| `ADM001` | Firebase Auth password | `admin` |
| `superferbvikas5968@gmail.com` | Firebase Auth password | `manager` |
| `MGR001` | Firebase Auth password | `manager` |
| `231263131008seticse@gmail.com` | Firebase Auth password | `teamleader` |
| `ghostcodex32@gmail.com` | Firebase Auth password | `hr` |
| `ghostcodex30@gmail.com` | Firebase Auth password | `employee` |
| `EMP001` | Firebase Auth password | `employee` |

## Important Mismatch In Repo

Current codebase:
- collection name `users` expect karti hai
- Firestore rules bhi `users/{uid}` expect karti hain

Older README/debug seed:
- `employees` collection mention karta hai

Testing ke liye `users` hi use karo.
