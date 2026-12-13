# SkillSwap – Student Skill Exchange Platform

**Tagline:** *Learn by sharing, grow by exchanging.*

---

## 1. Project Introduction

**SkillSwap** is a menu-driven Core Java console application built for college students to exchange knowledge without money. A student who teaches **Java** can partner with a student who teaches **Video Editing** or **UI/UX Design**, schedule an exchange session, complete the mentorship, and submit ratings and reviews.

The project is structured as a modular, faculty-evaluation-ready Java application demonstrating Object-Oriented Programming, Collections, Multidimensional Arrays & Strings, Custom Exception Handling, Generics, Lambda Expressions & Stream API, File Handling, Multithreading & Concurrency, and MySQL JDBC persistence.

---

## 2. Problem Statement

University students often possess diverse technical and creative skills (programming, design, media production, music, marketing) while simultaneously wanting to learn complementary skills from peers. Paid courses are costly and lack peer-level collaboration, while informal campus requests lack structured matching, scheduling, status tracking, and accountability.

---

## 3. Objectives

1. Connect students with complementary **teach** and **learn** skills through a mutual (reciprocal), partial, and alternative skill-matching engine.
2. Provide full lifecycle management for student accounts, skills, exchange requests, scheduled sessions, and peer feedback.
3. Demonstrate Core Java syllabus concepts in practical, non-artificial domain workflows suitable for live code walkthroughs.
4. Support persistent storage via **MySQL JDBC** (with clean fallback warnings when MySQL is unconfigured) and **CSV / Byte-Stream / Tokenized file I/O**.

---

## 4. Functional Requirements

- **A. Student Management (`StudentService`, `Main`)**
  - Register new students with optional or auto-generated unique Student ID (`2510990501+`).
  - Login via Student ID (or Email) + password; separate Admin authentication.
  - View, update, and delete student profiles.
  - Manage skills a student can **TEACH** and wants to **LEARN**.
- **B. Skill Management (`SkillService`)**
  - Add new skills, remove catalogue skills, browse alphabetically (`TreeSet`) or in insertion order (`LinkedHashSet`).
  - Search skills using a functional interface (`SkillFilter`), group skills by category, and list students offering a skill.
- **C. Skill Matching System (`MatchingService`)**
  - Prioritize mutual **RECIPROCAL** (2-way barter) matches, followed by **PARTIAL** and **ALTERNATIVE** (related skill) recommendations.
  - Compute compatibility scores (0–100) and prevent self-exchanges (`ExchangeNotAllowedException`).
- **D. Exchange Request Management (`ExchangeService`)**
  - Send requests, view incoming/sent requests, accept, reject, cancel pending requests, and track history (`PENDING`, `ACCEPTED`, `REJECTED`, `CANCELLED`, `COMPLETED`).
- **E. Exchange Session Management (`ExchangeService`, `ExchangeSession`)**
  - Automatically create a session upon accepting a request; edit topic, time, duration, mode, and notes; update status (`SCHEDULED`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`).
- **F. Feedback & Rating System (`FeedbackService`)**
  - Submit teaching and overall ratings (1–5) plus comments after completion, automatically recalculating average mentor ratings.

---

## 5. Technology Used

- **Language:** Core Java (JDK 25)
- **Database:** MySQL 8.3 via JDBC (`mysql-connector-j-8.3.0.jar`, `java.sql.*`)
- **Concurrency:** `java.lang.Thread`, `Runnable`, `synchronized`, `wait()` / `notifyAll()`, daemon threads
- **Data Structures:** Java Collections Framework (`ArrayList`, `LinkedList`, `HashSet`, `LinkedHashSet`, `TreeSet`, `HashMap`, `LinkedHashMap`, `TreeMap`, `Queue`, `Deque`, `PriorityQueue`)
- **Functional & Reporting:** Java Lambda Expressions, Stream API, `StringBuilder`, `StringBuffer`
- **File I/O:** `FileReader`, `FileWriter`, `FileInputStream`, `FileOutputStream`, `StreamTokenizer`

---

## 6. Class Diagram

```text
                    +------------------------+
                    |   <<interface>>        |
                    |     Identifiable       |
                    +------------------------+
                                ^
                                |
                    +------------------------+
                    |   <<abstract>> User    |
                    |------------------------|
                    | - id, studentId, name  |
                    | - email, password      |
                    | - department, semester |
                    | + getRole()*           |
                    | + getDashboardSummary()*|
                    +------------------------+
                       ^                  ^
                       |                  |
        +--------------+---+          +---+--------------+
        |     Student      |          |      Admin       |
        |------------------|          |------------------|
        | - avgRating      |          | - accessLevel    |
        | - reviewCount    |          | + getRole()      |
        | - teachSkills    |          +------------------+
        | - learnSkills    |
        | implements       |
        | Comparable,      |
        | Rateable,        |
        | Matchable        |
        +------------------+
           | 1         | *
           |           v
           |    +--------------+        +---------------------+
           |    |    Skill     |        |   ExchangeRequest   |
           |    +--------------+        |---------------------|
           |                            | - sender, receiver  |
           +--------------------------->| - offered, requested|
                                        | - status (enum)     |
                                        | - priorityLevel     |
                                        +---------------------+
                                                   | 1
                                     +-------------+-------------+
                                     v                           v
                          +--------------------+      +--------------------+
                          |  ExchangeSession   |      |      Feedback      |
                          |--------------------|      |--------------------|
                          | - mentor, learner  |      | - reviewer         |
                          | - topic, time      |      | - reviewedStudent  |
                          | - status (enum)    |      | - teachingRating   |
                          +--------------------+      | - overallRating    |
                                                      +--------------------+
```

---

## 7. Package Structure

```text
skill swap/
├── config/
│   └── db.properties.example                  # Configurable MySQL JDBC template (no hardcoded password)
├── data/
│   ├── sample_students.csv                    # Sample CSV file for import testing
│   └── skills_tokens.txt                      # Sample token file for StreamTokenizer
├── lib/
│   └── mysql-connector-j-8.3.0.jar            # MySQL JDBC Driver
├── sql/
│   └── schema.sql                             # MySQL 6-table relational schema
├── src/com/skillswap/
│   ├── Main.java                              # 13-option menu-driven console UI
│   ├── database/
│   │   └── DBConnection.java                  # DriverManager, Properties/Env configuration
│   ├── enums/
│   │   ├── RequestStatus.java                 # PENDING, ACCEPTED, REJECTED, CANCELLED, COMPLETED
│   │   └── SessionStatus.java                 # SCHEDULED, IN_PROGRESS, COMPLETED, CANCELLED
│   ├── exception/
│   │   ├── DatabaseException.java             # Checked JDBC exception
│   │   ├── DuplicateStudentException.java     # Checked duplicate registration exception
│   │   ├── ExchangeNotAllowedException.java   # Checked self/incompatible exchange exception
│   │   ├── InvalidInputException.java         # Unchecked validation exception
│   │   ├── InvalidRequestException.java       # Checked request lifecycle exception
│   │   ├── InvalidSkillException.java         # Checked skill validation exception
│   │   └── StudentNotFoundException.java      # Checked lookup exception
│   ├── interfaces/
│   │   ├── CrudRepository.java                # Generic CRUD contract
│   │   ├── Identifiable.java                  # Primary ID contract
│   │   ├── Matchable.java                     # Teaching/learning match capability
│   │   ├── Rateable.java                      # Average rating update contract
│   │   └── SkillFilter.java                   # @FunctionalInterface for Lambda filtering
│   ├── model/
│   │   ├── Admin.java
│   │   ├── ExchangeRequest.java
│   │   ├── ExchangeSession.java
│   │   ├── Feedback.java
│   │   ├── MatchResult.java
│   │   ├── Skill.java
│   │   ├── Student.java
│   │   └── User.java
│   ├── repository/
│   │   ├── ExchangeRepository.java            # JDBC CRUD for requests, sessions, feedback
│   │   ├── SkillRepository.java               # JDBC CRUD for skills
│   │   └── StudentRepository.java             # JDBC CRUD for students & student_skills
│   ├── service/
│   │   ├── ExchangeService.java               # Queue, Deque, PriorityQueue, LinkedList, Sessions
│   │   ├── FeedbackService.java               # Rating calculation & review history
│   │   ├── MatchingService.java               # Matching algorithm & 2D matrices
│   │   ├── SkillService.java                  # HashSet, LinkedHashSet, TreeSet, frequency
│   │   ├── SkillSwapManager.java              # Coordinator connecting services & JDBC repositories
│   │   └── StudentService.java                # ArrayList, HashMap, LinkedHashMap, TreeMap, Streams
│   ├── threads/
│   │   ├── NotificationThread.java            # Daemon Thread with sleep/interrupt
│   │   ├── RequestProcessor.java              # Runnable consumer worker
│   │   ├── RequestQueueBuffer.java            # Synchronized Producer-Consumer wait/notifyAll buffer
│   │   └── SessionReminderTask.java           # Runnable session reminder check
│   └── util/
│       ├── FileManager.java                   # CSV FileReader/Writer, Byte streams, StreamTokenizer
│       ├── GenericUtils.java                  # Generic classes, bounded type params, wildcards
│       ├── InputValidator.java                # Wrapper classes & validation rules
│       └── ReportGenerator.java               # StringBuilder, StringBuffer, Streams, 2D matrix output
└── test/com/skillswap/
    └── SkillSwapTestSuite.java                # 12 automated module & edge-case tests
```

---

## 8. Database Schema and Relationships

Defined in [sql/schema.sql](file:///Users/angadbector/Desktop/skill%20swap/sql/schema.sql):

1. **`students`**: Primary student profile table (`id` PK, `student_id` UNIQUE, `email` UNIQUE, `semester` CHECK 1–8, `avg_rating` CHECK 0.0–5.0).
2. **`skills`**: Skill catalogue (`id` PK, `skill_name` UNIQUE, `category`).
3. **`student_skills`**: Many-to-many join table linking `students(id)` and `skills(id)` with `skill_type ENUM('TEACH','LEARN')` (`ON DELETE CASCADE`).
4. **`exchange_requests`**: References `sender_id`, `receiver_id`, `offered_skill_id`, `requested_skill_id`, `status ENUM(...)`, `priority_level`, with `CHECK (sender_id <> receiver_id)`.
5. **`exchange_sessions`**: 1-to-1 with accepted `exchange_requests(id)` (`UNIQUE`), storing `mentor_id`, `learner_id`, `skill_id`, `topic`, `scheduled_time`, `duration_minutes`, `meeting_mode`, `status ENUM(...)`.
6. **`feedback`**: Linked to `exchange_requests(id)` with `UNIQUE (exchange_request_id, reviewer_id)` so a participant can rate each completed exchange once.

---

## 9. Application Workflow

1. **Startup:** `SkillSwapManager` checks `DBConnection.isConfigured()`. If configured, it connects to MySQL and loads/seeds persistent tables; if unconfigured, it displays clear MySQL setup instructions and runs in **In-Memory Demo Mode** (never pretending changes saved to MySQL). A daemon `NotificationThread` starts in the background.
2. **Registration / Login:** Students register (receiving an auto-generated Student ID if left blank) or log in using Student ID (Demo: `2510990033` / `password123`).
3. **Skill Setup:** Students add skills they can **TEACH** and want to **LEARN** (Option 5).
4. **Skill Matching & Requests:** Option 6 finds `RECIPROCAL`, `PARTIAL`, and `ALTERNATIVE` matches sorted by compatibility score and rating, allowing one-step request sending.
5. **Session & Completion:** Receiver accepts a request (Option 8), automatically creating an `ExchangeSession` (`SCHEDULED`). Both participants update session details/status (Option 9) until `COMPLETED`.
6. **Feedback & Analytics:** After completion, participants submit 1–5 ratings (Option 10), updating rankings (Option 11), 2D matrices/reports (Option 12), and CSV exports (Option 13).

---

## 10. Explanation of Important Java Concepts Used

Detailed topic-by-topic mappings with exact class and method names are provided in [JAVA_SYLLABUS_MAPPING.md](file:///Users/angadbector/Desktop/skill%20swap/JAVA_SYLLABUS_MAPPING.md). Highlights:
- **OOP:** Abstract `User` extended by `Student` and `Admin`; interfaces `Identifiable`, `Rateable`, `Matchable`, `CrudRepository<T, ID>`, `SkillFilter`.
- **Collections:** Distinct purpose per collection (`HashMap` for $O(1)$ ID login, `LinkedHashMap` for registration order, `TreeMap` for sorted Student IDs, `HashSet`/`LinkedHashSet`/`TreeSet` for skills, `Queue`/`Deque`/`PriorityQueue`/`LinkedList` for requests).
- **Concurrency:** Producer-Consumer using `synchronized`, `wait()`, `notifyAll()`, intrinsic lock object, `Thread.State` inspection, `join()`, and daemon `NotificationThread`.
- **JDBC:** `PreparedStatement` parameter binding and `try-with-resources` across all CRUD repositories.

---

## 11. Instructions to Run the Application

### Prerequisites
- JDK 25 (`javac` and `java`)
- Optional for persistent DB mode: MySQL Server 8.x

### Step 1: Configure MySQL JDBC (Optional — App Runs in Demo Mode Without It)
```bash
mysql -u root -p < sql/schema.sql
cp config/db.properties.example config/db.properties
# Edit config/db.properties and add your MySQL password
```
*(Or set environment variables `SKILLSWAP_DB_URL`, `SKILLSWAP_DB_USER`, `SKILLSWAP_DB_PASSWORD`.)*

### Step 2: Compile Application and Tests
```bash
cd "/Users/angadbector/Desktop/skill swap"
mkdir -p bin
/Library/Java/JavaVirtualMachines/jdk-25.jdk/Contents/Home/bin/javac -cp "lib/*" -d bin $(find src test -name "*.java")
```
*(If `javac` is already on your `PATH`, you can use `javac -cp "lib/*" -d bin $(find src test -name "*.java")`.)*

### Step 3: Run the Automated Test Suite
```bash
/Library/Java/JavaVirtualMachines/jdk-25.jdk/Contents/Home/bin/java -cp "bin:lib/*" com.skillswap.SkillSwapTestSuite
```

### Step 4: Run the Interactive Console Application
```bash
/Library/Java/JavaVirtualMachines/jdk-25.jdk/Contents/Home/bin/java -cp "bin:lib/*" com.skillswap.Main
```

---

## 12. Sample Inputs and Outputs

### Startup (Unconfigured MySQL Notice) & Demo Login
```text
[DB SETUP NOTICE] Running in In-Memory Demo Mode (changes are NOT persisted to MySQL).
MySQL JDBC is not configured yet.
To enable persistent MySQL storage:
  1. Create the database and tables:
       mysql -u root -p < sql/schema.sql
...
Enter your choice (1-13): 2
Enter Student ID (or Email): 2510990033
Enter Password: password123
[SUCCESS] Welcome back, Angad Bector!
```

### Skill Matching (Option 6)
```text
[1] [RECIPROCAL | Score: 95%]
    Partner        : Diya Verma (ID: 2510990102 | Animation & Design, Sem 3 | Rating: 4.80/5.0)
    You Teach      : Python
    Partner Teaches: Video Editing
    Detail         : Mutual 2-way exchange: You teach Python, they teach Video Editing
```

### 2D Compatibility Matrix (Option 12 -> 2)
```text
--- 2D STUDENT-TO-STUDENT COMPATIBILITY MATRIX (int[][], Score 0-100) ---
Student       Angad    Diya     Kabir    Sarah    Rohan    Aryan    Neha     Priya    
--------------------------------------------------------------------------------------
Angad         0        95       90       85       60       55       0        45       
Diya          95       0        0        0        0        0        0        0        
```

### Concurrency Demonstration (`SkillSwapTestSuite` / `threads/`)
```text
2. Producer-Consumer Concurrent Request Processing:
   Before start() -> Producer State: NEW
   After start()  -> Producer State: RUNNABLE
   After join()   -> Producer State: TERMINATED, Consumer1 State: TERMINATED
   Total Requests Processed Concurrently: 5

3. Synchronization vs Race Condition (2 threads x 500 increments, expected 1000):
   Unsynchronized counter : 746 (race condition risk)
   Synchronized counter   : 1000 (guaranteed 1000)
```

---

## 13. Test Cases

All 12 test cases are automated in [SkillSwapTestSuite.java](file:///Users/angadbector/Desktop/skill%20swap/test/com/skillswap/SkillSwapTestSuite.java) and verified passing:

| # | Test Case | Scenario Verified | Expected Outcome | Status |
|---|---|---|---|---|
| 1 | Student Management & Polymorphism | Auto-generated Student ID, login by Student ID, profile update, account delete, `Student`/`Admin` `getRole()` | CRUD succeeds; deleted lookup throws `StudentNotFoundException` | PASS |
| 2 | Auth & Input Validation | Duplicate Student ID, wrong password, semester outside 1–8 | Throws `DuplicateStudentException`, `InvalidInputException`; invalid login returns `null` | PASS |
| 3 | Skill Management & Collections | Blank/duplicate skill, `TreeSet` alphabetical sort, `Collections.frequency()`, add/remove skill | Throws `InvalidSkillException`; collections stay synchronized | PASS |
| 4 | Matching & Incompatibility | Reciprocal ranking, self-exchange attempt, requesting skill partner does not teach | Self-exchange & incompatible request throw `ExchangeNotAllowedException` | PASS |
| 5 | Requests & Exchange Sessions | Cancel pending request, accept -> auto-create `ExchangeSession`, `IN_PROGRESS` -> `COMPLETED`, `ListIterator`/`Iterator` | Statuses transition cleanly; cancelled history purged | PASS |
| 6 | Feedback & Rating Recalculation | Rating before `COMPLETED` vs after `COMPLETED` | Premature feedback throws `ExchangeNotAllowedException`; rating recalculated | PASS |
| 7 | Rankings & Stream API | `Collections.sort()`, `Collections.reverse()`, `max()`, `min()`, `skip()`+`limit()`, popular skills | Ordered lists & paginated results match expectations | PASS |
| 8 | 2D Arrays, Strings & Generics | `int[][]` compatibility matrix, `double[][]` matrix, String Pool diagnostics, `RepositoryBox<T>`, wildcards | Diagonal/zero-overlap scores = `0`; wildcard methods compile & run | PASS |
| 9 | File Handling | CSV export (`FileWriter`), byte backup (`FileInputStream`/`FileOutputStream`), CSV import (`FileReader`), `StreamTokenizer`, missing file | Imports 2 sample students, parses 4 tokens, throws `FileNotFoundException` | PASS |
| 10 | Multithreading & Concurrency | Producer-Consumer `wait()`/`notifyAll()`, daemon `NotificationThread`, `join()`, `synchronized` lock counter | All requests processed; synchronized counter reaches exact expected sum | PASS |
| 11 | JDBC Config & Failure Handling | Unconfigured `DBConnection` & unreachable host/port connection attempt | Throws `DatabaseException` with clear setup instructions | PASS |
| 12 | Empty Collections & Boundaries | `StudentService` empty min/max, `MatchingService` with 0 teach skills, `GenericUtils.findMax` empty list | Returns `Optional.empty()` / empty list safely without NPE | PASS |
| 13 | Credential Validation | Login with spaces around password, malformed emails (`a b@x.com`, `a@@b.com`, `user@domain`), weak passwords (`abcdefgh`, `12345678`) | Login matches registration; bad emails and weak passwords throw `InvalidInputException` | PASS |

---

## 14. Limitations and Future Scope

- **Limitations:** Passwords in demo mode are stored in plain text for beginner readability (in production, hash passwords with BCrypt/Argon2). Without `config/db.properties`, data resets when the JVM exits unless exported to CSV.
- **Future Scope:** REST API backend (Spring Boot / Jakarta EE), password hashing, real-time WebSocket chat between matched students, and automated email/calendar reminders for `ExchangeSession` schedules.

---

## 15. Contributors

| Name | GitHub | Role |
|---|---|---|
| Angad Bector | [@AngadBector](https://github.com/AngadBector) | Original author: design and implementation |
| Manish | [@Manish1542545211](https://github.com/Manish1542545211) | Contributor: login fix, email and password validation, code cleanup |
