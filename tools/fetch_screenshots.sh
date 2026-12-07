#!/usr/bin/env bash
# Pull the latest Screenshots run's images out of its log (no artifact download needed).
# Usage: tools/fetch_screenshots.sh <branch> <out-dir>
set -euo pipefail
BRANCH="$1"; OUT="$2"; REPO="${REPO:-patrickppires/treino-app}"
RUN=$(gh api "repos/$REPO/actions/runs?branch=$BRANCH&per_page=20" --jq '[.workflow_runs[]|select(.name=="Screenshots" and .conclusion=="success")][0].id')
JOB=$(gh api "repos/$REPO/actions/runs/$RUN/jobs" --jq '.jobs[0].id')
mkdir -p "$OUT"
gh api "repos/$REPO/actions/jobs/$JOB/logs" | sed -n '/SHOTS-BEGIN/,/SHOTS-END/p' | grep -v 'SHOTS-' | sed 's/^[^ ]* //' | grep -v '^$' | tail -1 | base64 -d | tar -xz -C "$OUT"
ls "$OUT/small"
