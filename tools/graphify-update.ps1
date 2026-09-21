# One-shot refresh of graphify-out/graph.json: re-extracts changed CODE files (AST only,
# no LLM, no tokens spent) and rebuilds the graph + report + graph.html.
#
# Run this any time after a coding session instead of leaving the watcher running.
# It does NOT pick up design/*.md, codex/*.md, or other doc changes - those need
# semantic (LLM) extraction, which only runs inside a Claude Code session via
# /graphify --update. This script tells you if one is pending.
#
# Usage:
#   pwsh tools/graphify-update.ps1

Set-Location (Join-Path $PSScriptRoot "..")
graphify update .
graphify check-update .
