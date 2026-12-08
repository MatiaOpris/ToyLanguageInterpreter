# Toy Language Interpreter

A Java interpreter for a custom imperative toy language featuring static typechecking, heap memory management with garbage collection, file I/O, multi-threaded execution (`fork`), and both a JavaFX desktop GUI and a console menu interface.

## Features

- **Static Typechecking:** Validates programs via `typecheck` against a type environment before execution.
- **Types & Values:** `int`, `bool`, `string`, and `Ref<T>` reference types (`IntType`, `BooleanType`, `StringType`, `RefType`).
- **Expressions:** Value, variable, arithmetic (`+`, `-`, `*`, `/`), logical (`&&`, `||`), relational (`<`, `<=`, `==`, `!=`, `>`, `>=`), and heap-read (`rH`) expressions.
- **Statements:** Variable declaration, assignment, compound statements, conditionals (`if`/`else`), loops (`while`), print, file operations (`openRFile`, `readFile`, `closeRFile`), heap allocation (`new`) & writing (`wH`), and thread creation (`fork`).
- **Concurrency & Garbage Collection:** Multi-threaded step execution backed by `Executors.newFixedThreadPool(5)`, thread-safe `ConcurrentHashMap` heap/file tables, and a reachable-address garbage collector in `Controller`.
- **Execution Logging:** Logs each `ProgramState` step to `log<N>.txt` via `Repository`.
- **JavaFX Editorial UI:** Two-screen desktop interface (`gui.GuiApplication`) with a categorized program archive, `ProgramState` ID thread switcher, live Execution Stack / Symbol Table / Heap Table / Output / File Table views, and `ONE STEP`, `RUN ALL`, and `RESET` controls.

## Project Structure

```text
├── build.gradle
├── settings.gradle
├── gradlew / gradlew.bat
├── resources/
│   └── gui/
│       └── editorial.css        # JavaFX editorial monochrome theme
└── src/
    ├── Main.java                # Console CLI entrypoint
    ├── controller/              # IController, Controller (execution + GC)
    ├── gui/                     # Launcher, GuiApplication (JavaFX UI)
    ├── model/
    │   ├── ProgramCatalog.java  # Shared hardcoded example programs (EX 01–11)
    │   ├── exception/           # Domain-specific runtime/typecheck exceptions
    │   ├── expression/          # Expression AST nodes & evaluators
    │   ├── state/               # ProgramState, stack, symbol/heap/file tables
    │   ├── statement/           # Statement AST nodes & executors
    │   ├── type/                # Type system definitions
    │   └── value/               # Runtime value wrappers
    ├── repository/              # IRepository, Repository (program states & file logging)
    └── view/                    # TextMenu & console commands
```

## Prerequisites

- **JDK 25** (configured/tested with Temurin 25)
- **Gradle Wrapper** (`./gradlew`, included in the repo — automatically downloads JavaFX 23.0.2)

## Running the Project

### Build
```bash
./gradlew build
```

### Run the JavaFX GUI
```bash
./gradlew run
```

### Run the Console Menu
Run `Main` (`src/Main.java`) from your IDE or with `java` using the compiled classes in `build/classes/java/main`.
