# PolyStore: Multi-Model Data Engine

I built this because I kept hearing "just use Postgres" and "just use
MongoDB" as if
picking a database is a personality trait. The real answer is more
interesting than that.
Different data has different shapes. Different queries have different
needs. PolyStore
is my attempt to prove that with actual code, not just a Medium article.

Built while reading DDIA (2nd edition). No ORM. No Spring Data. No
`@Transactional`
saving me from myself. Just raw JDBC, a lot of `ResultSet` mapping, and a
few moments
of genuine suffering that turned into genuine understanding.

---

## The Problem I Was Actually Solving

Imagine you're building a product catalogue for an ecommerce platform. You
need to:

- **Filter all laptops under ₦500,000** - classic structured query, needs
  indexes,
  needs joins, needs consistency
- **Fetch the full spec sheet for one laptop** - a laptop has `ram_gb`, a
  book has
  `isbn`, a food item has `expiry_days`. No fixed schema handles all of
  them cleanly
- **Find products related to this one** - "customers also bought", "
  accessories for
  this product" - that's a graph, not a table

The naive approach is to force all three into one database model and watch
it get
increasingly painful. PolyStore takes the opposite position: give each
query pattern
the model it actually deserves.

---

## Architecture

Three storage backends. One Java application. All on a single PostgreSQL
instance -
the separation is logical, not infrastructural. I didn't want to manage
three different
database processes just to prove a point.

```
                     ┌─────────────────────────┐
                     │       QueryRouter       │
                     │  (you declare intent,   │
                     │   router picks the path)│
                     └────┬──────────┬─────────┘
                          │          │         │
               ┌──────────▼─┐  ┌────▼──────┐  ┌▼──────────────┐
               │ Relational │  │ Document  │  │    Graph      │
               │  Layer     │  │  Layer    │  │   Layer       │
               └──────┬─────┘  └─────┬─────┘  └──────┬────────┘
                      │              │                │
               └──────▼──────────────▼────────────────▼──────┘
                                 PostgreSQL
```

Every product write goes through the **TransactionCoordinator** - which
tries to keep
all three layers in sync, fails in interesting ways, and taught me more
about
distributed consistency than any tutorial ever did.

---

## The Three Layers (and Why Each One Earns Its Place)

### Relational Layer

The foundation. Stores the structured stuff that every product has
regardless of type:
name, category, price, SKU, stock, merchant, timestamps.

The interesting decision here was making category schemas **data, not code
**. Each
category stores its required attribute fields as JSONB. Want to add a
GAMING_CHAIR
category with its own required fields? That's a single database insert. No
deployment.
No code change. No engineer woken up at 2am.

The filter query - `findByCategoryAndMaxPrice()` - is where relational
shines. One
JOIN across two tables, indexed, returns exactly what you asked for. Try
doing that
efficiently on a JSONB price field and you'll understand why this layer
exists.

### Document Layer (JSONB)

This is where it gets interesting. A laptop and a book have nothing in
common
structurally. If you try to store them in the same relational schema you
end up with
one of two nightmares: 50+ nullable columns, or the Entity-Attribute-Value
pattern
(which sounds reasonable until you try to query it).

JSONB sidesteps this entirely. Each product gets a flexible attribute
document.
The system validates required fields per category in Java before anything
touches
the database - so a LAPTOP without a `processor` field never makes it to
disk.

```
Category LAPTOP requires: brand, ram_gb, storage_gb, processor

Incoming: {brand: "Dell", ram_gb: 16, storage_gb: 512}
→ SchemaMismatchException: Missing required field for LAPTOP: processor

Incoming: {brand: "Dell", ram_gb: 16, storage_gb: 512, processor: "i7", gpu: "RTX 4060"}
→ Valid. Extra field (gpu) stored freely - sellers can add whatever they want on top.
```

This also solved a real problem I'd seen before: **product variants**.
Instead of
creating a separate product record per variant (a ₦50,000 phone with 128GB
storage
and a ₦65,000 version with 256GB shouldn't be two separate products), each
product
holds N variants as JSONB documents with their own price and stock. Clean.

### Graph Layer (Adjacency List + BFS)

"Frequently bought together" and "accessories for this product" are
relationship
problems. You can model them in relational with self-joins but at depth 3
it becomes
exponentially ugly. The graph layer handles this properly.

Relationships are stored as a directed adjacency list. Traversal is BFS
implemented
in Java with configurable depth. The first version I wrote made one
database call per
node - at depth 3 with a branching factor of 5 that's ~125 queries. Not
ideal.

The optimized version processes entire BFS levels at once. One query per
depth level
instead of one per node. Depth 3 went from ~125 queries to exactly 3.

---

## Benchmarks

*10,000 products seeded. Local Docker PostgreSQL. Post JVM warmup.*

| Scenario                                           | Run 1 | Run 2 | Run 3 | Steady State |
|----------------------------------------------------|-------|-------|-------|--------------|
| Relational - category + price filter (991 results) | 44ms  | 49ms  | 33ms  | ~42ms        |
| Document - single product attribute fetch          | 5ms   | 3ms   | 2ms   | ~3ms         |
| Graph traversal - depth 1                          | 9ms   | -     | -     | 9ms          |
| Graph traversal - depth 2                          | 3ms   | -     | -     | 3ms          |
| Graph traversal - depth 3                          | 4ms   | -     | -     | 4ms          |

The graph numbers look counterintuitive - depth 3 faster than depth 1.
That's because
the test graph is sparse and exhausts reachable nodes quickly at depth 2.
In a dense
graph with millions of products, the depth 3 cost would compound
significantly even
with batch fetching. That's when you stop reaching for an adjacency list
and start
looking at Neo4j.

---

## The TransactionCoordinator (and What It Taught Me)

This is the component I'm most honest about in the README.

When you create a product, three writes need to happen: relational insert,
document
insert, graph registration. If the second one fails after the first one
succeeds,
you have a product that exists in one layer but not the others. That's an
inconsistent
state and it's genuinely bad.

My solution was compensating transactions - if step 2 fails, delete what
step 1 wrote.
If step 3 fails, delete what steps 1 and 2 wrote. It works. It also has
failure windows
that keep me humble: the compensating delete can itself fail. The
application can crash
between the original write and the compensation.

Before I built this manually, `@Transactional` felt like magic. After
building this,
I understand exactly what it does: it wraps writes to a **single database**
in a real
transaction that rolls back atomically on failure. The moment you span
multiple stores
or multiple services, you lose that guarantee. You need sagas, outbox
patterns, or
two-phase commit to get anything resembling atomicity back.

That's a lesson worth the suffering.

---

## What I'd Do Differently at Scale

**On the graph layer:** The adjacency list approach works well for sparse
graphs and
shallow traversals. Beyond depth 3 on a dense graph, it breaks down. The
production
move is Neo4j or Amazon Neptune - graph traversal as a first-class
operation rather
than reconstructed from row lookups.

**On cross-store consistency:** Compensating transactions are the minimum
viable
solution. The production pattern is the **outbox** - write events to a
table
atomically with your state change, then publish to consumers via a
background process.
No lost events, no failure windows.

**On schema validation:** Right now validation lives in the application
layer of
PolyStore. At scale with multiple services all writing products, you'd want
a
centralized schema registry that every service validates against.

**On 10M products:** Partition the products table by category. Move the
document
layer to MongoDB (native document store, better JSONB query support). Move
the graph
layer to Neo4j. Add Redis in front of relational reads. The architecture
PolyStore
demonstrates is exactly the architecture you'd implement with dedicated
infrastructure
at that scale.

---

## Key Learnings

**Raw JDBC forces honesty.** When you write `PGobject` casts by hand, when
you close
every `ResultSet` manually, when you watch `DriverManager.getConnection()`
take 80ms
versus HikariCP's pool taking 1ms - you understand what ORMs are actually
doing for
you. You stop treating them as black boxes and start treating them as tools
with known
costs and tradeoffs.

**Connection pooling is not a nice-to-have.** Opening a fresh connection
per query
is expensive. HikariCP keeps connections warm and lends them out. When your
try-with-resources calls `connection.close()`, it's not closing anything -
it's
returning the connection to the pool. That detail matters when you're
debugging
unexpected latency.

**The variant problem is a document model problem.** The instinct to create
a separate
product record per variant is wrong at scale. JSONB variants with their own
price and
stock solve it cleanly. This is an observation I arrived at by building,
not by reading.

**Schemas as data, not code, is underused.** Storing category schemas in
the database
and validating against them dynamically at runtime means the system is
extensible
without deployments. That's a small architectural choice with significant
operational
impact.

---

## Running Locally

**Prerequisites:** Java 21, Docker, Maven

```bash
# Start the database
docker compose up -d

# Build
mvn compile

# Run (seeds data and runs benchmarks)
mvn exec:java -Dexec.mainClass="com.App"
```

Schema is initialized from `init.sql` on first container start. No manual
setup.

---

*Built by Oluwatimilehin Awoniyi while reading DDIA (2nd edition) and
trying to
understand why real systems are designed the way they are.*