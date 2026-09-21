# Watches the project and rebuilds graphify-out/graph.json automatically as code changes.
#
# Covers code files only (.java, .py, ...) - AST re-extraction, no LLM, no tokens spent.
# Doc/design changes (design/*.md, codex/*.md, PLAN.md etc) are NOT picked up here: they
# need a semantic re-extraction pass, which needs an LLM in the loop. This script just
# flags that a doc changed (graphify-out/needs_update) and reminds you to run
# /graphify --update in a Claude Code session, which dispatches the extraction subagents.
#
# Usage: right-click > Run with PowerShell, or from a terminal:
#   pwsh tools/graphify-watch.ps1
# Ctrl+C to stop.

Set-Location (Join-Path $PSScriptRoot "..")
graphify watch . --debounce 3
