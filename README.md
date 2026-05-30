# Polystore: Multi-Model Data Engine

A backend Java system demonstrating why real-world data platforms are
polyglot. Built as a DDIA Chapter 3 project. No ORM or framework, Raw JDBC
throughout.

---

## Why multimodel? (3 models exactly)

A single data model cannot serve all query patterns efficiently. PolyStore
proves this by assigning each query pattern to the model it is naturally
suited for:

- Structured filtering ----> Relational
- Variable attributes ----> Document (JSONB)
- Relationship traversal ----> Graph (Adjacency List)

---

## Relational Layer

- Stores core product metadata: name, category, price, SKU, stock, merchant
- Category table holds required schema definitions as JSONB - schemas are
  data, not code. Adding a new category requires no deployment, only a DB
  insert.
- Foreign key from products ---> categories enforces referential integrity
- Filter query: `findByCategoryAndMaxPrice()` uses a JOIN across two
  tables - one query returns filtered, structured results cleanly
- Why relational wins here: structured data, aggregate queries, consistency
  guarantees. A document model would make price filtering and category
  joins painful.

---

## Document Layer

- Stores product attributes in JSONB - each product type has different
  fields. A laptop has ram_gb. A book has isbn. A food item has
  expiry_days. No fixed schema can represent all of them without nullable
  column hell.
- Category-driven validation enforced in Java before any write. Required
  fields per category are checked at the application layer - the DB stores
  whatever Java approves.
- Sellers can add extra fields freely on top of required ones - stored
  without validation. This mirrors how real ecommerce catalogues work (
  Amazon category templates + custom fields).
- Product variants modelled as JSONB too - each variant holds its own
  flexible attribute set, price, and stock. Solved the variant problem
  cleanly without a rigid schema.
- Why document wins here: schema heterogeneity. Forcing variable product
  attributes into relational columns means either 50 nullable columns or a
  messy Entity-Attribute-Value (EAV) pattern.

---

## Graph Layer

- Product relationships stored as a directed adjacency list in PostgreSQL
- Relationship types: SIMILAR_TO, BOUGHT_TOGETHER, ACCESSORY_OF
- BFS traversal implemented in Java with configurable hop depth
- Each hop issues one DB query to fetch immediate neighbours (intentional
  N+1 - makes the cost visible)

**Benchmark (200 products, sparse graph):**

    - Depth 1: 2 products found, 24ms query time
    - Depth 2: 4 products found, 20ms query time
    - Depth 3: 4 products found, 19ms query time

- Known bottleneck:
    - in the method `findRelatedProducts()` I had this
      line `products.add(productRepository.findById(productId));` called
      per
      result. I researched to know I could batch with a single `WHERE id IN 
    (...)` query.
    - `getNeighbours()` called per node inside BFS loop - at depth 3 with
      branching factor 5 this becomes ~125 DB calls
- At scale: adjacency list breaks down beyond depth 3 on a dense graph,
  hence I would replace with Neo4j or a dedicated graph database at
  that point.

---

## Known Limitations & What I'd Change At Scale

- Graph traversal N+1: I would replace `getNeighbours()` with batched
  queries or move to a dedicated graph DB
- Result hydration N+1: 1 would replace `findById()` loop with `WHERE id IN 
  (...)`
- Cross-store consistency: compensating transactions have failure windows -
  production fix is outbox pattern or saga
- 10M products: partition products table by category, move document layer
  to MongoDB, move graph layer to Neo4j