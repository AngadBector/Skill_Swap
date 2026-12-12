# Java Evaluation Syllabus Mapping – SkillSwap

This guide maps **every topic** in the Core Java evaluation syllabus to its exact file, class, and method in the **SkillSwap** codebase for live faculty walkthroughs.

---

## 1. Object-Oriented Programming (OOP)

| Syllabus Concept | File / Class | Exact Method / Member | How It Works |
|---|---|---|---|
| **Classes & Objects** | `model/Student.java`, `model/Skill.java`, `model/ExchangeSession.java`, `Main.java` | Domain entity classes & object instantiation | Models real-world entities (`Student`, `Skill`, `ExchangeRequest`, `ExchangeSession`, `Feedback`) with state and behavior. |
| **Constructors & Overloading** | `model/Student.java`, `model/Skill.java`, `model/User.java`, `model/ExchangeRequest.java`, `model/ExchangeSession.java` | `Student()`, `Student(6 args)`, `Student(10 args)`; `Skill()`, `Skill(1 arg)`, `Skill(2 args)`, `Skill(3 args)` | Multiple constructors initialize objects with minimal or complete details using constructor chaining. |
| **`this` Keyword** | `model/User.java`, `model/Student.java`, `model/Skill.java` | `this(...)` chaining in `Student(6 args)` -> `Student(10 args)`; `this.avgRating = avgRating` | Disambiguates instance fields from constructor/method parameters and chains overloaded constructors cleanly. |
| **`static` Variables & Methods** | `model/User.java`, `model/Student.java` | `User.PLATFORM_NAME`, `User.totalUsersCreated`, `User.getTotalUsersCreated()`, `Student.generateUniqueStudentId()` | Tracks platform-wide user count and generates unique sequential Student IDs (`2510990501+`) shared across instances. |
| **Encapsulation** | All classes in `model/` | `private` fields + validated public getters/setters & defensive collections | Protects internal state (e.g., `Skill.setSkillName`, `Student.setTeachSkills`) from direct external corruption. |
| **Inheritance** | `model/Student.java`, `model/Admin.java` | `public class Student extends User`, `public class Admin extends User` | Both inherit common attributes (`id`, `studentId`, `name`, `email`, `department`, `semester`) from `User` using `super(...)`. |
| **Abstract Classes** | `model/User.java` | `public abstract class User`, `abstract String getRole()`, `abstract String getDashboardSummary()` | Prevents direct instantiation of generic `User` while enforcing polymorphic behavior in subclasses. |
| **Interfaces** | `interfaces/Identifiable.java`, `Rateable.java`, `Matchable.java`, `CrudRepository.java`, `SkillFilter.java` | `Student implements Comparable<Student>, Rateable, Matchable`; `SkillRepository implements CrudRepository<Skill, Long>` | Separates contracts from implementation; allows `Student` to support rating updates, skill matching, and natural sorting. |
| **Method Overloading (Compile-Time Polymorphism)** | `service/StudentService.java`, `database/DBConnection.java` | `searchStudents(String)`, `searchStudents(String, int)`, `searchStudents(double)`; `getConnection()` vs `getConnection(url, user, pass)` | Same method name performs keyword, department+semester, or rating-threshold searches based on parameter types. |
| **Method Overriding & Runtime Polymorphism** | `model/Student.java`, `model/Admin.java`, `util/GenericUtils.java` | `@Override getRole()`, `@Override getDashboardSummary()`, `GenericUtils.collectUserSummaries(List<? extends User>)` | Calling `u.getDashboardSummary()` on a `List<User>` containing both `Student` and `Admin` resolves to the actual runtime subclass method. |
| **Object Modelling & Composition** | `model/ExchangeRequest.java`, `model/ExchangeSession.java`, `model/Feedback.java` | `ExchangeRequest` composes `Student` (`sender`, `receiver`) and `Skill` (`offeredSkill`, `requestedSkill`) | Connects domain entities through typed object references rather than raw primitive IDs alone. |

---

## 2. Multidimensional Arrays and Strings

| Syllabus Concept | File / Class | Exact Method / Member | How It Works |
|---|---|---|---|
| **Multidimensional Arrays (`int[][]`, `double[][]`)** | `service/MatchingService.java`, `util/ReportGenerator.java` | `buildCompatibilityMatrix(List<Student>)` (`int[][]`), `buildSkillRatingMatrix(List<Student>)` (`double[][]`), `generateMatrixReport(...)` | Computes an $N \times N$ student compatibility matrix (0–100, diagonal 0) and an $N \times 3$ skill/rating matrix displayed in Option 12. |
| **String Immutability** | `util/ReportGenerator.java` | `demonstrateStringAndWrapperConcepts()` | Shows `original.concat(" Platform")` leaves `original` unchanged and creates a new `String` instance. |
| **StringBuilder** | `util/ReportGenerator.java`, `util/FileManager.java` | `generateFullPlatformReport(...)`, `generateMatrixReport(...)`, `parseCsvLine(...)` | Efficiently builds multi-section analytics reports, 2D matrix tables, and CSV tokens without intermediate `String` copies. |
| **StringBuffer (Thread-Safe Mutable Strings)** | `threads/RequestQueueBuffer.java`, `threads/NotificationThread.java`, `threads/SessionReminderTask.java`, `util/ReportGenerator.java` | `concurrencyLog`, `activityBuffer`, `reminderReport`, `buildThreadSafeAuditLog(...)` | Synchronized mutable character buffer safely appended by concurrent Producer/Consumer/Daemon threads. |
| **String Comparison & String Pool** | `util/ReportGenerator.java`, `model/Skill.java`, `service/StudentService.java` | `demonstrateStringAndWrapperConcepts()` (`==`, `.equals()`, `.intern()`, `compareToIgnoreCase`), `equalsIgnoreCase` | Distinguishes reference equality in the String Pool vs value equality on heap strings and case-insensitive comparisons. |
| **Wrapper Classes** | `util/InputValidator.java`, `util/ReportGenerator.java` | `Integer.valueOf(...)`, `Long.valueOf(...)`, `Double.valueOf(...)`, autoboxing/unboxing in `parseBoundedInt` & `parseRatingThreshold` | Parses and validates console/CSV string inputs into `Integer`, `Long`, and `Double` wrapper objects. |

---

## 3. Exception Handling

| Syllabus Concept | File / Class | Exact Method / Member | How It Works |
|---|---|---|---|
| **`try-catch-finally`** | `util/FileManager.java`, `Main.java` | `backupFileUsingByteStreams(...)` (`finally` closes `FileInputStream`/`FileOutputStream`), `Main.main(...)` (`finally` shuts down daemon thread & closes `Scanner`) | Guarantees stream/thread cleanup even when `IOException` or runtime errors occur. |
| **Multiple `catch` Blocks** | `util/FileManager.java`, `Main.java` | `backupFileUsingByteStreams` catches `FileNotFoundException` then `IOException`; `DBConnection.getConnection` catches `ClassNotFoundException` then `SQLException` | Handles specific failure types separately with targeted error messages. |
| **Multi-catch (`A \| B`)** | `util/FileManager.java`, `Main.java` | `importStudentsFromCsv` (`catch (InvalidInputException \| InvalidSkillException e)`), `Main` menu handlers (`catch (InvalidRequestException \| ExchangeNotAllowedException \| InvalidInputException e)`) | Consolidates shared error reporting for distinct exception types cleanly. |
| **`throw` and `throws`** | `service/StudentService.java`, `service/ExchangeService.java`, `service/MatchingService.java` | `registerStudent(...) throws DuplicateStudentException`, `validateExchangeEligibility(...) throws ExchangeNotAllowedException` | Enforces domain invariants in services and propagates typed exceptions up to `Main`. |
| **Checked Custom Exceptions** | `exception/StudentNotFoundException.java`, `DuplicateStudentException.java`, `InvalidSkillException.java`, `InvalidRequestException.java`, `ExchangeNotAllowedException.java`, `DatabaseException.java` | All extend `java.lang.Exception` | Compile-time enforced error handling for domain failures and JDBC errors. |
| **Unchecked Custom Exception** | `exception/InvalidInputException.java`, `util/InputValidator.java` | `InvalidInputException extends RuntimeException` thrown in `requireNonBlank`, `validateEmail`, `parseBoundedInt` | Validates malformed console/CSV inputs without cluttering every utility signature. |

---

## 4. Java Collections Framework

| Syllabus Concept | File / Class | Exact Field / Method | How It Works |
|---|---|---|---|
| **`ArrayList`** | `service/StudentService.java`, `service/ExchangeService.java` | `studentList` (`ArrayList<Student>`), `sessions` (`ArrayList<ExchangeSession>`) | Stores indexed student profiles and exchange sessions for fast iteration and sorting. |
| **`LinkedList`** | `service/ExchangeService.java` | `requestHistory` (`LinkedList<ExchangeRequest>`) | Maintains chronological exchange request history with efficient tail appends and bidirectional traversal. |
| **`HashSet`** | `service/SkillService.java` | `uniqueSkillSet` (`HashSet<Skill>`) | Guarantees $O(1)$ duplicate detection when adding skills using `Skill.equals`/`hashCode`. |
| **`LinkedHashSet`** | `service/SkillService.java` | `insertionOrderedSkills` (`LinkedHashSet<Skill>`) | Preserves exact insertion order of unique catalogue skills (`getAllSkillsInsertionOrder()`). |
| **`TreeSet`** | `service/SkillService.java` | `alphabeticalSkills` (`TreeSet<Skill>`) | Automatically maintains skills in case-insensitive alphabetical order using `Skill.compareTo`. |
| **`HashMap`** | `service/StudentService.java` | `studentByIdMap` (`HashMap<String, Student>`) | Maps `studentId` -> `Student` for $O(1)$ login and profile lookup. |
| **`LinkedHashMap`** | `service/StudentService.java` | `orderedStudentsMap` (`LinkedHashMap<String, Student>`) | Preserves exact student registration order (`getStudentsInRegistrationOrder()`). |
| **`TreeMap`** | `service/StudentService.java` | `sortedIdStudentsMap` (`TreeMap<String, Student>`) | Displays all students sorted ascending by Student ID (`getStudentsSortedById()`). |
| **`Queue`** | `service/ExchangeService.java` | `pendingQueue` (`Queue<ExchangeRequest>`) | Processes incoming pending requests in FIFO order (`offer`, `poll`). |
| **`Deque`** | `service/ExchangeService.java` | `requestDeque` (`ArrayDeque<ExchangeRequest>`) | Double-ended request queue placing reciprocal priority requests at front (`addFirst`) and standard at back (`addLast`). |
| **`PriorityQueue`** | `service/ExchangeService.java` | `priorityQueue` (`PriorityQueue<ExchangeRequest>`) | Orders pending requests by `ExchangeRequest.compareTo` (priority level, sender rating, timestamp). |
| **`Iterator`** | `service/StudentService.java`, `service/ExchangeService.java` | `removeFromCollections` (`Iterator<Student>`), `purgeCancelledFromHistory()` (`Iterator<ExchangeRequest>`) | Safely removes deleted students and cancelled requests during iteration without `ConcurrentModificationException`. |
| **`ListIterator`** | `service/ExchangeService.java` | `getHistoryNewestFirst()` (`requestHistory.listIterator(size())`) | Traverses request history backwards from newest to oldest using `hasPrevious()` / `previous()`. |
| **`Comparable` & `Comparator`** | `model/Student.java`, `model/Skill.java`, `model/ExchangeRequest.java`, `service/StudentService.java` | `Student.compareTo`, `getStudentsSortedByName()` (`Comparator.comparing(...)`) | Provides natural rating order (`Comparable`) plus custom alphabetical/score sorting (`Comparator`). |
| **`Collections.sort()`, `reverse()`, `frequency()`, `max()`, `min()`** | `service/StudentService.java`, `service/SkillService.java`, `util/GenericUtils.java` | `getRankingsByRatingDesc()`, `getRankingsByRatingAsc()`, `countTeachersForSkill(...)`, `getHighestRatedStudent()`, `getLowestRatedStudent()` | Ranks students, reverses ratings, counts teachers per skill (`frequency`), and finds top/lowest mentors (`max`/`min`). |

---

## 5. Multithreading and Concurrency

| Syllabus Concept | File / Class | Exact Method / Member | How It Works |
|---|---|---|---|
| **`Thread` Subclass & Daemon Threads** | `threads/NotificationThread.java` | `NotificationThread extends Thread`, `setDaemon(true)`, `setPriority(Thread.MIN_PRIORITY)` | Runs low-priority background alert scans without blocking JVM exit. |
| **`Runnable` Interface** | `threads/RequestProcessor.java`, `threads/SessionReminderTask.java` | `RequestProcessor implements Runnable`, `SessionReminderTask implements Runnable` | Separates concurrent execution logic from `Thread` creation. |
| **`start()`, `run()`, `sleep()`, `join()`, `interrupt()`, Lifecycle & Priorities** | `Main.java`, `SkillSwapTestSuite.java`, `threads/NotificationThread.java`, `threads/RequestProcessor.java`, `threads/SessionReminderTask.java` | `notificationThread.start()` / `shutdown()` in `Main`; `testMultithreading()` in `SkillSwapTestSuite` inspects lifecycle, `setPriority()`, `join()`, and handles `InterruptedException` | Demonstrates thread lifecycle, daemon threads, coordinated completion via `join()`, and clean interruption. |
| **Synchronization, Race Conditions, Intrinsic Locks, `wait()`, `notifyAll()`, Producer-Consumer** | `threads/RequestQueueBuffer.java`, `Main.java` | `synchronized produce()`, `synchronized consume()`, `synchronized (counterLock)`, `incrementUnsynchronizedUnsafe()` vs `incrementSynchronizedSafe()` | Producer submits requests into a capacity-2 buffer while 2 Consumer threads drain it via `wait()`/`notifyAll()`, alongside a live race-condition comparison. |

---

## 6. JDBC and Database Programming

| Syllabus Concept | File / Class | Exact Method / Member | How It Works |
|---|---|---|---|
| **Database Schema** | `sql/schema.sql` | `students`, `skills`, `student_skills`, `exchange_requests`, `exchange_sessions`, `feedback` | Normalized MySQL schema with foreign keys, `CHECK` constraints, and `ENUM` columns. |
| **Configurable Connection & `DriverManager`** | `database/DBConnection.java`, `config/db.properties.example` | `loadConfig()`, `getConnection()`, `testConnection()`, `isConfigured()` | Loads URL/user/password from `config/db.properties` or env vars (zero hardcoded passwords) and opens MySQL connections via `DriverManager.getConnection`. |
| **`Statement`, `PreparedStatement`, Parameter Binding, `executeQuery()`, `executeUpdate()`, `ResultSet`, `try-with-resources`** | `repository/StudentRepository.java`, `SkillRepository.java`, `ExchangeRepository.java` | `save(...)`, `findById(...)`, `findByStudentId(...)`, `findAll()`, `update(...)`, `deleteById(...)`, `countStudents()` | Uses `Statement` for static counts/scans and `PreparedStatement` (`?` parameter binding) for all parameterized CRUD operations, auto-closing resources with `try-with-resources`. |
| **Graceful Unconfigured/Failure Handling** | `service/SkillSwapManager.java`, `database/DBConnection.java` | `initializeDatabaseOrFallback()`, `reconnectAndLoadDatabase()`, `getSetupInstructions()` | Explicitly informs the user if MySQL is unconfigured/unreachable and runs in-memory rather than silently pretending data saved to MySQL. |

---

## 7. Lambda Expressions and Stream API

| Syllabus Concept | File / Class | Exact Method / Member | How It Works |
|---|---|---|---|
| **Functional Interfaces & Lambdas** | `interfaces/SkillFilter.java`, `service/SkillService.java` | `@FunctionalInterface SkillFilter`, `searchSkills(String)` passes `skill -> ...` lambda | Filters skills cleanly via a custom functional interface. |
| **Method References** | `service/StudentService.java`, `util/ReportGenerator.java`, `Main.java` | `Student::getName`, `Student::getAvgRating`, `Skill::getSkillName`, `System.out::println` | Replaces verbose lambdas in sorting, mapping, and printing pipelines. |
| **`filter()`, `map()`, `sorted()`, `distinct()`, `limit()`, `skip()`, `forEach()`, `collect()`** | `service/StudentService.java`, `service/SkillService.java`, `util/ReportGenerator.java` | `findStudentsOfferingSkill`, `searchStudents(double)`, `getTopRatedPage` (`skip`+`limit`), `findStudentsWithCommonInterests` (`distinct`), `getMostPopularSkills` (`flatMap`+`groupingBy`), `generateFullPlatformReport` | Powers skill searches, rating thresholds, paginated mentor leaderboards, popular skill analytics, and status summaries. |

---

## 8. Generics

| Syllabus Concept | File / Class | Exact Method / Member | How It Works |
|---|---|---|---|
| **Generic Classes & Diamond Operator** | `util/GenericUtils.java`, `interfaces/CrudRepository.java` | `RepositoryBox<T extends Identifiable>`, `Pair<K, V>`, `PagedResult<T>`, `CrudRepository<T, ID>` | Provides type-safe reusable containers and repository contracts using `<>` diamond inference. |
| **Generic Methods & Bounded Type Parameters** | `util/GenericUtils.java` | `<T extends Comparable<T>> Optional<T> findMax(Collection<T>)`, `findMin(...)`, `<T> List<T> filterList(...)` | Restricts utility methods to comparable domain types safely at compile time. |
| **Wildcards (`? extends`, `? super`)** | `util/GenericUtils.java`, `Main.java` | `collectUserSummaries(List<? extends User>)`, `copyStudentsInto(List<Student>, List<? super Student>)` | Demonstrates PECS (Producer Extends, Consumer Super) across `Student`, `Admin`, and `User` collections. |

---

## 9. File Handling

| Syllabus Concept | File / Class | Exact Method / Member | How It Works |
|---|---|---|---|
| **Character Streams (`FileReader`, `FileWriter`)** | `util/FileManager.java` | `exportStudentsToCsv(...)`, `importStudentsFromCsv(...)`, `saveReportToFile(...)` | Exports and imports student records in CSV format and persists analytics reports. |
| **Byte Streams (`FileInputStream`, `FileOutputStream`)** | `util/FileManager.java` | `backupFileUsingByteStreams(String src, String dest)` | Performs buffered byte-level file backup copying with explicit `finally` stream cleanup. |
| **`StreamTokenizer`** | `util/FileManager.java` | `parseSkillsWithStreamTokenizer(String filePath)` | Tokenizes quoted skill names and categories from `data/skills_tokens.txt` while skipping `#` comments. |
| **File Validation & Error Handling** | `util/FileManager.java` | `validateInputFile(...)`, `validateOutputPath(...)` | Validates file existence, readability, and `.csv` extension, throwing `FileNotFoundException` / `InvalidInputException`. |

