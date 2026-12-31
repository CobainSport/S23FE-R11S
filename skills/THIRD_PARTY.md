# Third-party skills

These skills are copied from [mattpocock/skills](https://github.com/mattpocock/skills),
commit `558baad362af1352fb24c7998d758ba15ed8d581` (28 Dec 2026), under the MIT license below.

| Skill | Upstream path | Changes |
| --- | --- | --- |
| diagnosing-bugs | skills/engineering/diagnosing-bugs | "This repo (OxygenRR / r11s)" section added at the end |
| research | skills/engineering/research | none |
| retro | skills/engineering/retro | none |
| grilling | skills/productivity/grilling | none |
| grill-me | skills/productivity/grill-me | none |
| handoff | skills/productivity/handoff | none |
| writing-for-agents | skills/productivity/writing-for-agents | none |

This folder is the repo's copy and is not loaded by Claude Code from here (no `.claude/skills/`),
so a local session does not see each skill twice. To use them, copy the folders to `~/.claude/skills/`:

    cp -r skills/{diagnosing-bugs,research,retro,grilling,grill-me,handoff,writing-for-agents} ~/.claude/skills/

`agents/openai.yaml` files are Codex metadata and are kept as upstream ships them.

To update: clone upstream, copy the folders over, re-apply the local section in diagnosing-bugs,
then copy them to `~/.claude/skills/` again.

---

MIT License

Copyright (c) 2026 Matt Pocock

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
