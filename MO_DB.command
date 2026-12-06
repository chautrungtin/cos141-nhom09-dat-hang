#!/usr/bin/env bash
set -euo pipefail
nhom09_project_dir="$(cd -- "$(dirname -- "$0")" && pwd)"
cd "$nhom09_project_dir"
exec python3 scripts/demo_console.py --port 5109 --database nhom09_upgrade_demo
