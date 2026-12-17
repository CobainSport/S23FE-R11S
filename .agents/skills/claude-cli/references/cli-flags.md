# Verified Claude Code CLI Flags Reference

Reference of non-interactive (`-p`) and session flags verified against the local `/usr/bin/claude` installation.

## Core Execution & Model Flags

- `-p, --print`: Non-interactive print mode; prints response and exits.
- `--model <model>`: Model ID or alias (`claude-opus-5-5` / `opus`, `claude-sonnet-5-5` / `sonnet`).
- `--fallback-model <models>`: Comma-separated fallback models if the primary model is busy/unavailable (e.g. `--fallback-model claude-sonnet-5-5`).
- `--effort <level>`: Reasoning depth: `low`, `medium`, `high`, `xhigh`, `max`.
- `--max-budget-usd <amount>`: Hard spending cap for print mode.

## Context & Prompting Flags

- `--add-dir <directories...>`: Extra directories Claude is allowed to access outside the current working directory.
- `--append-system-prompt <prompt>`: Appends project context to Claude Code's default system prompt without replacing built-in tool instructions.
- `--system-prompt <prompt>`: Replaces the default system prompt entirely (use sparingly).

## Permissions & Tool Control

- `--permission-mode <mode>`:
  - `plan`: Read-only analysis and planning (safest default).
  - `acceptEdits`: Allows file edits automatically while still gating shell actions.
  - `dontAsk`: Automatically denies any action that would prompt.
  - `auto` / `manual` / `bypassPermissions`: Avoid `bypassPermissions` on host machines.
- `--tools <tools...>`: Restrict built-in tools (e.g. `--tools "Read,Glob,Grep"` for strict read-only, or `""` for pure text-only Q&A with zero tools).
- `--allowed-tools <tools...>` / `--disallowed-tools <tools...>`: Fine-grained tool rules (e.g. `--allowed-tools "Bash(git diff *) Read Grep"`).
- `--restricted`: Removes command/code execution tools and confines file tools to working directories.

## Output & Session Management

- `--output-format <format>`: `text` (default), `json` (single JSON result including `session_id`), or `stream-json`.
- `--json-schema <schema>`: Enforce structured JSON output matching a schema (with `-p`).
- `-n, --name <name>`: Assign a human-readable session name for later resumption.
- `-r, --resume <id-or-name>`: Resume an existing conversation by session ID or name.
- `-c, --continue`: Continue the most recent conversation in the current working directory.
- `--fork-session`: Branch a new session ID when resuming so the original session stays intact.
- `--no-session-persistence`: Do not save one-off `-p` sessions to disk.

## Background Sessions (Long-Running Work)

- `--bg, --background`: Start a session in the background and return its short ID.
- `claude agents`: List background sessions.
- `claude logs <id|name>`: Read recent output from a background session.
- `claude stop <id|name>`: Stop a background session (conversation remains resumable).
