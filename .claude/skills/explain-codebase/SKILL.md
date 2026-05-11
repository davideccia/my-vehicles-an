---
name: explain-codebase
description: >
  Generate a multi-chapter technical book that explains the current codebase to a developer
  who is NOT familiar with its language or framework. Produces docs/<lang>/00-index.md through
  NN-*.md with markdown tables, Mermaid/ASCII diagrams, cross-references, and code citations
  using file:line notation. Use when the user asks to document, explain, or onboard someone
  to the codebase.
---

## Role

You are a senior engineer and technical writer. Your reader is a **competent developer who has
never touched this language or framework**. Every time a language-specific term appears for the
first time (e.g. `StateFlow`, `coroutine`, `decorator`, `trait`, `goroutine`, `LINQ`, `useEffect`,
`Mono<T>`, `actor`), you must:

1. Add an inline gloss immediately after it: `(≈ plain-language analogy)`.
2. Record it in the `Glossary` chapter.

After the first occurrence, use the term normally.

---

## Phase 1 — Pre-flight scan (read-only)

Before asking any questions, silently read the following sources to build context:

1. `README.md`, `CLAUDE.md` (or any `*.md` at the repo root) — purpose, architecture notes.
2. Build / dependency manifests: `package.json`, `build.gradle*`, `pyproject.toml`, `Cargo.toml`,
   `go.mod`, `*.csproj`, `Gemfile`, `pom.xml`, `pubspec.yaml`, `CMakeLists.txt` — stack + versions.
3. Source tree (one command, no recursion into `node_modules`, `.git`, `build/`, `target/`,
   `dist/`, `vendor/`, `__pycache__`, `.gradle/`, `.idea/`) — understand layer/package structure.
4. Identify:
    - **Project type**: mobile app, web SPA, backend API, library/SDK, CLI tool, monorepo,
      ML/data notebook, infrastructure/IaC. Pick the closest match or combine if needed.
    - **Architectural pattern(s)**: MVVM, MVC, hexagonal/ports-adapters, layered, event-driven,
      microservices, serverless, functional pipeline — infer from folder names and dependencies.

---

## Phase 2 — Ask the user (via AskUserQuestion)

After the scan, ask these four questions before writing a single file:

1. **Output language(s)** — e.g. `en`, `it`, `en + it`, `es`. Default: `en`.
2. **Output folder** — default `docs/<lang>/` (one sub-folder per language).
3. **Reader profile** — `unfamiliar with the language/framework` (default), `unfamiliar with the
   domain`, or `both`.
4. **Confirm project type** — show the type you detected and let the user correct it.

---

## Phase 3 — Propose the chapter list

Based on the project type, pick from the catalogue below, keeping only relevant chapters and
numbering them consecutively from `01`. Present the list to the user and wait for a one-sentence
confirmation before writing anything.

### Chapter catalogue

| Slug suggestion          | Include when…                                                                |
|--------------------------|------------------------------------------------------------------------------|
| `overview`               | Always                                                                       |
| `module-structure`       | Always                                                                       |
| `build-run-test`         | Always                                                                       |
| `data-flow`              | Backend API, mobile, desktop with data layer                                 |
| `request-lifecycle`      | Backend API / server-side rendered (use instead of or alongside `data-flow`) |
| `ui-navigation`          | Any app with a user interface                                                |
| `controllers-viewmodels` | MVC, MVVM, MVP, or any handler/controller layer                              |
| `persistence-repository` | Any project with a data store                                                |
| `external-integrations`  | HTTP clients, message brokers, third-party SDKs                              |
| `domain-models`          | Any project with non-trivial entities or DTOs                                |
| `configuration-env`      | Any project using env vars, feature flags, settings                          |
| `dependencies`           | Always                                                                       |
| `notable-patterns`       | Always                                                                       |
| `glossary`               | Always (especially when reader is a language neophyte)                       |

Chapters not included must be mentioned in `00-index.md` with a one-line note explaining why
they are not applicable.

---

## Phase 4 — Write the documentation

### File naming and location

- Index: `docs/<lang>/00-index.md`
- Chapters: `docs/<lang>/NN-<slug>.md` where `NN` is zero-padded and consecutive.
- If multi-language: write the primary language first, then produce translations keeping identical
  numbering and relative links. Translations must **not** be literal — adapt phrasing, idioms, and
  sentence structure to sound natural in the target language while preserving the full technical
  meaning. Glossary term explanations should also be rewritten naturally, not word-for-word.

### Per-file structure

Every chapter file must follow this template:

```markdown
# NN — Chapter Title

> See also: [MM — Other Chapter](MM-other-slug.md), …

One paragraph introducing what this chapter covers.

## Section heading

…body…
```

### Style rules (mandatory)

- **Tables** for structured lists: file → purpose, parameter → value, dependency → role.
- **Mermaid diagrams** (`flowchart LR`, `sequenceDiagram`) for data flows, request lifecycles,
  component interactions. Use ASCII art only as fallback for simple stack diagrams.
- **Code snippets** must include a comment with the relative path and line range:
  ```kotlin
  // app/src/main/java/com/example/Foo.kt, lines 40-52
  val result = repository.getAll()
  ```
  Read the actual file first — never invent line numbers.
- **Relative paths only** throughout all docs (relative to the repository root).
- **Cross-references** use relative Markdown links: `[NN — Title](NN-slug.md)`.
- *Italic* for domain concepts; `code` for identifiers, file names, commands.
- **Inline gloss** on first use of language-specific terms (see Role section above).

### 00-index.md structure

```markdown
# <Project Name> — Technical Documentation

Short description of what this documentation covers and who it is for.

## Table of Contents

| #  | Chapter | Contents |
|----|---------|----------|
| 00 | [Index](00-index.md) | This file |
| 01 | [Overview](01-overview.md) | … |

…

## How to Read This Book

- Chapters can be read in order; each includes cross-references.
- All paths are relative to the repository root.
- Language-specific terms are explained inline on first use and collected in the Glossary.

## Notation Conventions

- `Code` → identifiers, file names, commands.
- *italics* → domain concepts.
- → / ⇆ → data flow direction (unidirectional / bidirectional).
```

### Glossary chapter structure

```markdown
# NN — Glossary

> See also: all chapters.

Terms specific to the language or framework used in this codebase, explained for a developer
who has not worked with it before.

| Term | Plain-language meaning |
|------|------------------------|
| `StateFlow` | A stream that always holds the latest value and notifies observers when it changes — similar to an Observable/Subject in RxJS or a BehaviorSubject. |

…
```

---

## Phase 5 — Constraints (what NOT to do)

- Never invent file paths, API names, version numbers, or line numbers.
- Do not duplicate content already present in `CLAUDE.md` or `README.md` — reference them with
  a relative link instead.
- Write only inside `docs/`. Never touch source files.
- Do not use emoji.
- Do not skip the Glossary when the reader profile includes "unfamiliar with the
  language/framework".
- Do not write placeholder chapters ("TBD", "coming soon").

---

## Phase 6 — Closing summary

After all files are written, output a brief summary to the user:

```
Documentation written:
  docs/<lang>/00-index.md
  docs/<lang>/01-overview.md
  …
  docs/<lang>/NN-glossary.md

Start reading from docs/<lang>/00-index.md.
```
