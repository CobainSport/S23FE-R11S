---
name: claude-cli
description: >-
  Delegate tasks, second-opinion reviews, debugging, or implementation work to
  local Claude Code CLI models (`claude -p`) such as Claude Opus 5.5 and Claude
  Sonnet 5.5. Use whenever the user asks to run, consult, ask, or use a Claude
  model (e.g., "Claude'a sor", "Opus ile incele", "Sonnet'e yaptır", "claude -p")
  during Galaxy S23 FE (`r11s`) Custom ROM development or general engineering work.
---

# Claude CLI Delegation (`claude -p`)

Use the locally installed Claude Code CLI (`/usr/bin/claude`) in non-interactive print mode (`-p`) to consult or delegate work to Anthropic's Claude models from this workspace.

## 1. Model Selection

| Task Type | Model Flag | Alias | Notes |
| :--- | :--- | :--- | :--- |
| Deep debugging, ROM bring-up, kernel/DT/HAL/SEPolicy, architecture, complex reviews | `--model claude-opus-5-5` | `opus` | Default choice for hard S23 FE (`r11s`) Custom ROM work. Pair with `--effort high` or `xhigh`. |
| Fast code edits, scripts, log summarization, quick checks | `--model claude-sonnet-5-5` | `sonnet` | Faster and lighter for routine tasks. |
| Fable (`claude-fable-5-2` / `5-1`) | *Do not use by default* | `fable` | Requires extra usage credits on this account; only use if the user explicitly confirms credits are enabled. |

## 2. Execution Rules

1. **Sandbox & Approval Shape**:
   - `/usr/bin/claude` executes `/opt/claude-code/bin/claude` and requires live API access and `~/.claude` credentials, so it fails inside the standard sandbox (`exit 127`).
   - Run `claude ...` as a standalone command (no shell chaining with `&&`/`;`, no pipes, no `$(...)`, no wrapper binaries) so command approvals stay clean and prefix-matchable.
   - Retry with `BypassSandbox: true` using the exact same `toolSummary` when sandbox execution returns exit code `127`.
2. **Timeouts**:
   - Quick questions / Sonnet: `NotificationTimeoutSeconds: 120`
   - Deep Opus analysis (`--effort high` / `xhigh` / multi-file inspection): `NotificationTimeoutSeconds: 300`
3. **Avoid Huge Inline Prompts**:
   - Do not paste giant build logs, `dmesg`, `logcat`, or diffs directly into the shell argument.
   - Instead, point Claude to the exact workspace file paths (or write a brief/log excerpt to a scratch file and pass its directory with `--add-dir`).

## 3. Standard Command Patterns

### Read-Only Analysis, Planning, or Second Opinion (Default)

Use `--permission-mode plan` (or `--tools "Read,Glob,Grep"`) whenever the user wants advice, debugging, or a review without modifying files:

```bash
claude --model claude-opus-5-5 --effort high --permission-mode plan -p "Inspect <file_or_dir> and diagnose <issue>. Return root cause and concrete fix steps."
```

### Delegated File Edits (Only When Explicitly Requested)

Use `--permission-mode acceptEdits` only when the user asks Claude to apply changes directly:

```bash
claude --model claude-opus-5-5 --effort high --permission-mode acceptEdits -p "Apply the fix for <issue> in <files>. Do not run destructive or flashing commands."
```

Always inspect the resulting diff (`git diff` or `read_file`) and verify the changes yourself afterward.

### Multi-Turn Named Sessions (Recommended for Long ROM Work)

Keep context across follow-up turns instead of re-explaining the ROM tree every time:

```bash
# Start a named session
claude --model claude-opus-5-5 --effort high --permission-mode plan -n r11s-bringup -p "<initial prompt>"

# Continue the same session later
claude --resume r11s-bringup -p "<follow-up prompt>"
```

### Accessing External ROM / Kernel / Firmware Trees

If the Android/LineageOS source tree, kernel repo, or stock firmware dump is outside `/home/cobainsport/Masaüstü/S23FE-R11S`, grant read access explicitly:

```bash
claude --model claude-opus-5-5 --effort high --permission-mode plan --add-dir /path/to/rom-tree -p "<prompt>"
```

## 4. Prompting Checklist for S23 FE (`r11s`) Custom ROM Tasks

Before invoking Claude on a ROM task, ground the prompt with concrete workspace facts:

- **Device & Variant**: Samsung Galaxy S23 FE `r11s` (Exynos 2200 / `s5e9925` — verify from workspace manifests/trees before stating specifics).
- **ROM Base & Build Context**: Android version, ROM base (e.g. LineageOS/AOSP/OneUI port), kernel version, and target (`userdebug`/`eng`).
- **Exact Evidence**: Exact paths to device tree, vendor blobs, `BoardConfig.mk`, kernel configs, SEPolicy `.te` files, or captured `logcat`/`dmesg`/build error logs.
- **Expected Output**: Specify clearly whether you want a root-cause diagnosis, minimal patch/diff, `BoardConfig`/SEPolicy rules, or a step-by-step verification checklist.
- **Safety Boundary**: Never instruct Claude to execute flashing or destructive device commands (`heimdall`, `odin`, `fastboot flash`, `dd` to block devices, `adb reboot bootloader`) unattended.

## 5. Validation & Error Handling

- Check the exit code and verify Claude actually inspected the referenced files rather than guessing.
- If a model fails with a usage-credit or rate-limit message, report the exact error to the user and offer to fall back (`claude-opus-5-5` <-> `claude-sonnet-5-5`).
- Cross-check any proposed Soong/Makefile flags, kernel defconfig symbols, or SEPolicy rules against the actual workspace files before applying or recommending them.

For additional verified CLI flags (JSON output, tool allowlists, effort levels, background sessions), see [references/cli-flags.md](./references/cli-flags.md).
