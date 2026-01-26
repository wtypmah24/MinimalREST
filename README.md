Mini Java REST Server (Educational Project)

This is a learning project in pure Java where I built a lightweight REST server from scratch to understand how backend systems work under the hood.

The goal was to avoid heavy frameworks and implement core backend concepts manually.

**Features
Minimal REST server built without Spring or similar frameworks
Authentication & Authorization
Password hashing
JWT-based authentication
Middleware for JWT validation
Custom HTTP request parser
Simple and extensible routing system (easy to add new endpoints)
Basic Dependency Injection (DI) container
Custom annotations for routing and components
Manual PostgreSQL integration
No ORM
No high-level DB libraries
Raw connection handling
Prepared statements for safe queries
Custom connection pooling
Built using BlockingQueue<PostgresClient>
Reusable database connections
Thread-safe access to the pool
Thread pool for request handling
Based on Java ExecutorService

**What This Project Demonstrates
How web servers process HTTP requests
How authentication works internally
How JWT is generated and validated
How dependency injection can be implemented from scratch
How database drivers and query execution work at a low level
How connection pooling works internally
How middleware pipelines are structured

**Tech Stack
Java
PostgreSQL
JWT (manual implementation)
Java Concurrency (Executors, BlockingQueue)

**Planned Improvements
Caching layer (Redis or Redis-like implementation)
Better error handling and logging
Role-based authorization
Request validation
Performance optimizations
Metrics and monitoring
ORM
Migrations