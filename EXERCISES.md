# Spring Boot Rehabilitation Exercises

> **Stack**: Spring Boot 3.5.3 · Java 25 · Gradle 9.4.0
> **Run tests**: `sdk use java 25.0.3-tem && gradle test`
> **Run app**: `sdk use java 25.0.3-tem && gradle bootRun`
> **Coverage**: `gradle jacocoTestReport && open build/reports/jacoco/test/html/index.html`

---

## How to use this file

Each exercise has:
- **Think-flow** — what to think BEFORE touching code
- **Task** — what to implement
- **File** — where to work
- **Verify** — how to confirm it works
- **Trap** — the common mistake to avoid

Work in order. Each exercise builds on the previous one.

---

## Phase 1 — Java Fluency (warm up the basics)

### Exercise 1 — Stream + filter

**Think-flow first:**
1. What is the input? What is the output?
2. Do I need a new list or modify the existing one? (immutability rule)
3. Which Stream operation fits: `filter`, `map`, `flatMap`, `reduce`?

**Task:**
Add a method `findByName(String keyword)` to `ItemServiceService` that returns all items
whose `name` contains the keyword (case-insensitive).

**File:** `src/main/java/.../core/service/ItemServiceService.java`

```java
// Add this method:
public List<ItemDto> findByName(String keyword) {
    // TODO: use itemPort.findAll() + stream filter
}
```

**Add endpoint in controller:**
```java
// GET /api/items?name=foo
@GetMapping
public List<ItemDto> getAll(@RequestParam(required = false) String name) {
    // TODO: if name is null → return all, else → findByName
}
```

**Write the test first (RED → GREEN):**
```java
// In ItemServiceServiceTest.java
@Test
void findByName_returnsMatchingItems() {
    // given
    // when
    // then
}
```

**Verify:** `gradle test` passes, then `curl "localhost:8080/api/items?name=test"` returns filtered results.

**Trap:** Don't use `stream().filter().collect()` and then reassign the original list.
Return a **new** list. `List.copyOf()` or `toList()` are your friends.

---

### Exercise 2 — Optional chain (no `.get()` allowed)

**Think-flow first:**
1. What can be absent? (the item)
2. What should happen when it's absent? (404 response)
3. Which Optional method maps present → one thing, absent → another?

**Task:**
Rewrite `getItem(Long id)` in the controller to use a full Optional chain.
**You are not allowed to call `.isPresent()`, `.get()`, or an `if` statement.**

**File:** `src/main/java/.../adapter/http/api/ItemServiceController.java`

```java
// Current (uses .orElse — acceptable but not optimal):
return service.getItem(id)
        .map(ResponseEntity::ok)
        .orElse(ResponseEntity.notFound().build());

// Target: same result, using orElseGet (lazy — only builds the 404 when needed):
return service.getItem(id)
        .map(ResponseEntity::ok)
        .orElseGet(() -> ResponseEntity.notFound().build());
```

**Bonus:** Also rewrite `ItemServiceService.getItem()` to throw a meaningful exception
when not found, instead of returning `Optional.empty()`. Create a custom exception:

```java
// Create: src/main/java/.../core/model/ItemNotFoundException.java
public class ItemNotFoundException extends RuntimeException {
    public ItemNotFoundException(Long id) {
        super("Item not found: " + id);
    }
}
```

Then add a `@ControllerAdvice` that maps it to 404.

**Write the test first:**
```java
// In ItemServiceControllerTest.java
@Test
void getOne_whenNotFound_returns404WithBody() {
    // given: service throws ItemNotFoundException
    // then: response is 404 with meaningful body
}
```

**Trap:** `Optional.get()` throws `NoSuchElementException` with a useless message.
Always use `orElseThrow(() -> new ItemNotFoundException(id))` instead.

---

### Exercise 3 — Record + pattern matching (Java 21+)

**Think-flow first:**
1. What data does `ItemDto` carry? Can any field have constraints?
2. When should validation happen — at construction or at the API boundary?
3. Records are immutable — how do you "update" a record?

**Task A:** Add validation to `ItemDto` using `@NotBlank` and `@Min`:
```java
public record ItemDto(
        Long id,
        @NotBlank(message = "name must not be blank") String name,
        String description
) {}
```

Enable validation in the controller with `@Valid`:
```java
public ResponseEntity<ItemDto> create(@Valid @RequestBody ItemDto item) { ... }
```

**Write the test first:**
```java
@Test
void create_blankName_returns400() throws Exception {
    // POST with {"name": "", "description": "x"} → expect 400
}
```

**Task B:** Add a `withName(String newName)` helper to the record
(records can't be mutated — you return a new copy):
```java
public record ItemDto(Long id, String name, String description) {
    public ItemDto withName(String newName) {
        return new ItemDto(this.id, newName, this.description);
    }
}
```

**Trap:** `@Valid` on the controller method only works if `spring-boot-starter-validation`
is in `build.gradle`. It already is — but if you ever create a new project, remember to add it.

---

## Phase 2 — Spring Internals

### Exercise 4 — Bean lifecycle: @PostConstruct vs constructor

**Think-flow first:**
1. When is a Spring bean's constructor called? (at context startup)
2. When is `@PostConstruct` called? (after injection, before the bean is used)
3. What can you NOT do in a constructor that you CAN do in `@PostConstruct`?

**Task:**
Add a `@PostConstruct` to `InMemoryItemAdapter` that seeds 3 sample items at startup:

**File:** `src/main/java/.../adapter/http/api/InMemoryItemAdapter.java`

```java
@PostConstruct
void seedData() {
    store.add(new ItemDto(idSequence.getAndIncrement(), "Spring Boot Basics", "Learn @Component, @Service, @Repository"));
    store.add(new ItemDto(idSequence.getAndIncrement(), "Java Streams", "filter, map, collect, reduce"));
    store.add(new ItemDto(idSequence.getAndIncrement(), "Test Slices", "@WebMvcTest, @DataJpaTest, @JsonTest"));
}
```

**Verify:** `gradle bootRun`, then `curl localhost:8080/api/items` returns 3 items immediately.

**Think question to answer before writing code:**
> Why can't you just add items in the constructor instead?

Answer: you *can* here because `InMemoryItemAdapter` has no injected dependencies.
But if it had a dependency (e.g., a `Clock` to timestamp items), that dependency isn't
injected yet when the constructor runs — only after the constructor completes.
`@PostConstruct` guarantees all fields are injected first.

**Trap:** Never call `@Autowired` methods or use injected fields inside a constructor.
The fields are `null` at that point.

---

### Exercise 5 — @Configuration and conditional beans

**Think-flow first:**
1. What is the difference between `@Component` and `@Configuration`?
2. What does `@Bean` do inside a `@Configuration` class?
3. When would you use `@ConditionalOnProperty`?

**Task:**
Create a config class that registers an `ItemPort` bean — but only when a property is set.

**File:** Create `src/main/java/.../configurations/ItemPortConfig.java`

```java
@Configuration
public class ItemPortConfig {

    // This @Bean method controls WHICH implementation of ItemPort Spring uses.
    // Right now InMemoryItemAdapter is @Component so it's auto-registered.
    // This exercise: add a SECOND adapter and switch between them via config.

    @Bean
    @ConditionalOnProperty(name = "item.storage", havingValue = "logging", matchIfMissing = false)
    public ItemPort loggingItemPort() {
        // Return an ItemPort that logs every call (for debugging)
        return new ItemPort() {
            @Override
            public List<ItemDto> findAll() {
                System.out.println("[LoggingItemPort] findAll called");
                return List.of();
            }
            @Override
            public Optional<ItemDto> findById(Long id) {
                System.out.println("[LoggingItemPort] findById: " + id);
                return Optional.empty();
            }
            @Override
            public ItemDto save(ItemDto item) {
                System.out.println("[LoggingItemPort] save: " + item.name());
                return item;
            }
        };
    }
}
```

**Test it:**
```bash
# Default: InMemoryItemAdapter active
gradle bootRun

# With logging adapter:
gradle bootRun --args='--item.storage=logging'
```

**Think question:**
> What happens if BOTH `InMemoryItemAdapter` (@Component) and `loggingItemPort` (@Bean)
> are active at the same time? What error does Spring throw?

Try it. Then fix it by adding `@ConditionalOnMissingBean(ItemPort.class)` to `InMemoryItemAdapter`.

**Trap:** `@Configuration` classes are proxied by Spring (CGLIB). Calling one `@Bean` method
from another inside the same `@Configuration` returns the **same singleton** — not a new instance.
This only works inside `@Configuration`, not `@Component`.

---

### Exercise 6 — Constructor injection vs field injection

**Think-flow first:**
1. What is wrong with `@Autowired` field injection?
2. How does constructor injection make testing easier?
3. When would you use `@Qualifier`?

**Task:**
Look at your existing code — it already uses constructor injection everywhere. Good.

Now intentionally break it to understand the difference. Create a temporary class:

```java
// DO NOT ship this — it's just to understand the difference
@Service
class BadService {
    @Autowired  // ❌ field injection
    private ItemPort port;

    // Problem 1: you can't write a unit test for this without starting Spring
    // Problem 2: the field is null if you call new BadService() directly
    // Problem 3: the class has hidden dependencies — not visible in the constructor
}

@Service
class GoodService {
    private final ItemPort port;  // ✅ final = immutable after construction

    GoodService(ItemPort port) {  // ✅ constructor injection — visible dependency
        this.port = port;
    }

    // Unit test: new GoodService(mockPort) — no Spring needed
}
```

**Write a test that proves constructor injection is easier:**
```java
// ✅ Works without Spring context — pure unit test
@Test
void constructorInjection_allowsPureUnitTest() {
    ItemPort mockPort = Mockito.mock(ItemPort.class);
    GoodService service = new GoodService(mockPort); // no Spring needed
    // ... assert behaviour
}
```

**Trap:** `@Autowired` on a constructor is optional since Spring 4.3 — if there's only ONE
constructor, Spring injects it automatically. That's why your generated code has no `@Autowired`.

---

## Phase 3 — Test Writing

### Exercise 7 — @WebMvcTest slice (controller only)

**Think-flow first:**
1. What does `@WebMvcTest` load? (web layer only — no service, no repo)
2. What do you do with the service dependency? (`@MockitoBean`)
3. What does MockMvc simulate? (HTTP requests without a real server)

**Task:**
Add the missing test case in `ItemServiceControllerTest`:

```java
@Test
void create_blankName_returns400() throws Exception {
    var input = new ItemDto(null, "", "desc");  // blank name

    mockMvc.perform(post("/api/items")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(input)))
            .andExpect(status().isBadRequest());
}
```

Also add a test for `findByName` (from Exercise 1):
```java
@Test
void getAll_withNameFilter_returnsFilteredResults() throws Exception {
    given(service.findByName("spring")).willReturn(
            List.of(new ItemDto(1L, "Spring Boot", "desc")));

    mockMvc.perform(get("/api/items?name=spring"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].name").value("Spring Boot"));
}
```

**Verify:** `gradle test` → all tests green.

**Trap:** `@WebMvcTest` does NOT load `@Component`, `@Service`, or `@Repository` beans.
If your controller depends on anything other than the tested controller, you MUST mock it
with `@MockitoBean`. Forgetting this gives an `UnsatisfiedDependencyException` at test startup.

---

### Exercise 8 — Pure unit test with @ExtendWith(MockitoExtension)

**Think-flow first:**
1. When do I use `@ExtendWith(MockitoExtension)` vs `@SpringBootTest`?
2. What is the difference between `given/when/then` and `verify`?
3. What does `@InjectMocks` actually do under the hood?

**Task:**
Add the missing test in `ItemServiceServiceTest`:

```java
@Test
void createItem_delegatesToPort() {
    var input = new ItemDto(null, "New", "desc");
    var saved = new ItemDto(1L, "New", "desc");
    given(itemPort.save(input)).willReturn(saved);

    ItemDto result = service.createItem(input);

    assertThat(result.id()).isEqualTo(1L);
    // Also verify the port was called exactly once with the right argument:
    verify(itemPort, times(1)).save(input);
}

@Test
void findByName_filtersCorrectly() {
    given(itemPort.findAll()).willReturn(List.of(
            new ItemDto(1L, "Spring Boot", "desc"),
            new ItemDto(2L, "Kafka Guide", "desc")
    ));

    List<ItemDto> result = service.findByName("spring");

    assertThat(result).hasSize(1);
    assertThat(result.get(0).name()).isEqualTo("Spring Boot");
}
```

**Think question:**
> What is the difference between `given(mock.method()).willReturn(x)` (stubbing)
> and `verify(mock).method()` (verification)?

- **Stubbing** = define what the mock returns when called
- **Verification** = assert that the mock WAS called (and how many times)
- You don't always need both. For a query (findAll), stubbing is enough.
  For a command (save), verification matters.

**Trap:** `@InjectMocks` creates the object and injects `@Mock` fields by type.
If two mocks have the same type, Mockito injects by field name — this can silently
inject the wrong mock. In that case, use the constructor directly: `new MyService(mock1, mock2)`.

---

### Exercise 9 — @SpringBootTest (full context)

**Think-flow first:**
1. When do I use `@SpringBootTest` instead of `@WebMvcTest`?
2. What is the cost of `@SpringBootTest`? (starts full ApplicationContext — slow)
3. What is `RANDOM_PORT` for?

**Task:**
Create an integration test that starts the full app and hits the real HTTP endpoint:

**File:** Create `src/test/java/.../ItemServiceIntegrationTest.java`

```java
package de.practice.item.service;

import de.practice.item.service.core.model.ItemDto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

// RANDOM_PORT: starts a real embedded Tomcat on a random available port
// Use this when testing the full HTTP stack — security filters, serialization, etc.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ItemServiceIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void createAndRetrieveItem() {
        var input = new ItemDto(null, "Integration Test Item", "created via HTTP");

        // POST → create
        ResponseEntity<ItemDto> createResponse = restTemplate.postForEntity(
                "http://localhost:" + port + "/api/items", input, ItemDto.class);

        assertThat(createResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(createResponse.getBody()).isNotNull();
        Long id = createResponse.getBody().id();

        // GET → retrieve
        ResponseEntity<ItemDto> getResponse = restTemplate.getForEntity(
                "http://localhost:" + port + "/api/items/" + id, ItemDto.class);

        assertThat(getResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(getResponse.getBody().name()).isEqualTo("Integration Test Item");
    }
}
```

**Verify:** `gradle test` — this test will be noticeably slower than unit tests (full context startup).

**Trap:** `@SpringBootTest` loads the ENTIRE ApplicationContext. If a bean requires external
infrastructure (database, Kafka) that isn't running, the test fails at startup.
For a pure HTTP integration test, use a mock server or `InMemoryItemAdapter` (which you already have).

---

## Phase 4 — Think-Flow Drill

### Exercise 10 — Full feature from scratch

This is the final boss. No scaffolding — just a requirement.

**Requirement:**
> Add a "tag" feature. Items can have zero or more tags (e.g. "java", "spring", "kafka").
> - `GET /api/items?tag=java` returns only items tagged "java"
> - `POST /api/items` accepts an optional `tags` field
> - Tags are stored in memory alongside the item

**Follow this think-flow BEFORE writing any code:**

```
Step 1 — Domain model
  What data does this feature add?
  → ItemDto needs a tags field. Record or list?
  → What type? List<String>? Set<String>? (Set = no duplicates)

Step 2 — Port interface
  What new operation does the port need?
  → findByTag(String tag)? Or filter in the service?
  → Rule: filtering by an in-memory list → service is fine.
         Filtering by DB query → port is the right place.

Step 3 — Tests first (TDD)
  Write ItemServiceServiceTest.findByTag_returnsMatchingItems() first.
  Run it → RED.

Step 4 — Minimal implementation
  Implement ItemServiceService.findByTag().
  Run test → GREEN.

Step 5 — Controller
  Write ItemServiceControllerTest.getAll_withTagFilter first.
  Run → RED.
  Add @RequestParam tag to the controller.
  Run → GREEN.

Step 6 — Integration
  Write one @SpringBootTest that creates items with tags and filters by tag.
```

Write your think-flow notes here before coding:

```
My think-flow:
1.
2.
3.
4.
5.
6.
```

**Trap:** The most common vibe-coding mistake is jumping to Step 4 (implementation) without
doing Step 1–3. You end up changing the model halfway through and breaking existing tests.
The think-flow makes this impossible.

---

## Progress Tracker

Mark exercises as you complete them:

- [ ] Exercise 1 — Stream + filter (`findByName`)
- [ ] Exercise 2 — Optional chain (no `.get()`)
- [ ] Exercise 3 — Record validation + `withName()`
- [ ] Exercise 4 — `@PostConstruct` seed data
- [ ] Exercise 5 — `@Configuration` + conditional beans
- [ ] Exercise 6 — Constructor vs field injection (understand the difference)
- [ ] Exercise 7 — `@WebMvcTest` slice (missing test cases)
- [ ] Exercise 8 — Pure unit test (`createItem` + `findByName`)
- [ ] Exercise 9 — `@SpringBootTest` integration test
- [ ] Exercise 10 — Full feature from scratch (tag system)

---

## Quick Reference

### Spring annotations — when to use which

| Annotation | Meaning | Where |
|-----------|---------|-------|
| `@SpringBootApplication` | Enable auto-config + component scan | Main class only |
| `@RestController` | HTTP controller, all methods return JSON | Adapter layer |
| `@Service` | Business logic bean | Core service layer |
| `@Component` | Generic Spring bean | Adapters, helpers |
| `@Repository` | Data access bean + exception translation | DB adapters |
| `@Configuration` | Declares `@Bean` methods | Config classes |
| `@Bean` | Register a bean manually | Inside `@Configuration` |
| `@PostConstruct` | Run after all dependencies injected | Any Spring bean |
| `@ConditionalOnProperty` | Register bean only if property matches | `@Configuration` |

### Test annotations — which one and why

| Annotation | Loads | Use for |
|-----------|-------|---------|
| `@ExtendWith(MockitoExtension)` | Nothing (pure JVM) | Service unit tests |
| `@WebMvcTest` | Web layer only | Controller tests |
| `@DataJpaTest` | JPA layer only | Repository tests |
| `@SpringBootTest` | Full context | End-to-end integration |

### Optional — methods you must know

```java
Optional<T> opt = ...;

opt.isPresent()              // ❌ avoid — leads to if/get anti-pattern
opt.get()                    // ❌ never — throws if empty
opt.orElse(default)          // ✅ default is always evaluated (eager)
opt.orElseGet(() -> default) // ✅ default is lazy (only evaluated if empty)
opt.orElseThrow(() -> ex)    // ✅ throw meaningful exception if empty
opt.map(fn)                  // ✅ transform value if present
opt.filter(predicate)        // ✅ keep value only if predicate matches
opt.ifPresent(consumer)      // ✅ run side effect if present
```
