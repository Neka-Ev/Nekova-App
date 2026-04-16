import argparse
import os
import subprocess
import sys
import time
from datetime import datetime, timedelta
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
DEFAULT_DAILY_RUN_AT = os.getenv("RESEARCHER_DAILY_RUN_AT", "04:00")


def run_task(script_rel_path: str) -> int:
    script_path = ROOT / script_rel_path
    if not script_path.exists():
        print(f"[WARN] task script not found: {script_path}")
        return 1

    print(f"[TASK] running: {script_rel_path}")
    result = subprocess.run([sys.executable, str(script_path)], cwd=str(ROOT))
    if result.returncode == 0:
        print(f"[TASK] done: {script_rel_path}")
    else:
        print(f"[TASK] failed ({result.returncode}): {script_rel_path}")
    return result.returncode


def run_once() -> int:
    failures = 0
    failures += 0 if run_task("researcher_workspace/benchmark_scraper.py") == 0 else 1
    failures += 0 if run_task("researcher_workspace/harvester.py") == 0 else 1
    failures += 0 if run_task("researcher_workspace/news_harvester.py") == 0 else 1
    return failures


def _seconds_until_next_run(run_at: str) -> int:
    hour, minute = [int(x) for x in run_at.split(":", 1)]
    now = datetime.now()
    target = now.replace(hour=hour, minute=minute, second=0, microsecond=0)
    if target <= now:
        target = target + timedelta(days=1)
    return int((target - now).total_seconds())


def main() -> None:
    parser = argparse.ArgumentParser(description="Run researcher workspace refresh tasks.")
    parser.add_argument("--once", action="store_true", help="Run a single sync cycle and exit.")
    parser.add_argument("--daily-at", default=DEFAULT_DAILY_RUN_AT, help="Daily run time in HH:MM, default 04:00.")
    parser.add_argument("--run-on-start", action="store_true", help="Run one cycle immediately, then continue daily schedule.")
    args = parser.parse_args()

    if args.once:
        failures = run_once()
        sys.exit(1 if failures else 0)

    print(f"[SCHED] researcher refresh started, daily_at={args.daily_at}")
    if args.run_on_start:
        print("[SCHED] run one cycle on startup")
        started_at = time.time()
        failures = run_once()
        took = int(time.time() - started_at)
        print(f"[SCHED] startup cycle done, failures={failures}, elapsed={took}s")

    while True:
        wait_seconds = max(1, _seconds_until_next_run(args.daily_at))
        print(f"[SCHED] next run in {wait_seconds}s")
        time.sleep(wait_seconds)
        started_at = time.time()
        failures = run_once()
        took = int(time.time() - started_at)
        print(f"[SCHED] cycle done, failures={failures}, elapsed={took}s")


if __name__ == "__main__":
    main()

