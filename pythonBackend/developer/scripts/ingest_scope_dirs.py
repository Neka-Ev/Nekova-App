import argparse
import sys
from pathlib import Path


def _python_backend_root() -> Path:
    # .../pythonBackend/developer/scripts -> .../pythonBackend
    return Path(__file__).resolve().parents[2]


def _ensure_import_root() -> None:
    root = _python_backend_root()
    if str(root) not in sys.path:
        sys.path.insert(0, str(root))


def _collect_scope_dirs(base_dir: Path) -> list[Path]:
    if not base_dir.exists() or not base_dir.is_dir():
        return []
    return sorted([item.resolve() for item in base_dir.iterdir() if item.is_dir()], key=lambda p: p.name.lower())


def main() -> None:
    parser = argparse.ArgumentParser(
        description="Batch ingest docs by folder name as kb_scope (one scope per subdirectory)."
    )
    parser.add_argument(
        "--base",
        default="/app/pythonBackend/data/markdowns",
        help="Base directory containing scope folders, e.g. markdowns/python markdowns/ml.",
    )
    parser.add_argument(
        "--recursive",
        action="store_true",
        help="Recursively scan files inside each scope folder.",
    )
    parser.add_argument(
        "--dry-run",
        action="store_true",
        help="Parse/split only; does not write vector DB.",
    )
    parser.add_argument(
        "--fail-fast",
        action="store_true",
        help="Stop immediately when one scope ingest fails.",
    )

    args = parser.parse_args()
    base_dir = Path(args.base).expanduser().resolve()

    _ensure_import_root()
    from developer.scripts.ingest_scoped_docs import ingest, _normalize_scope  # pylint: disable=import-outside-toplevel

    scope_dirs = _collect_scope_dirs(base_dir)
    if not scope_dirs:
        print(f"[INFO] no scope folders found under: {base_dir}")
        sys.exit(0)

    total_scopes = 0
    total_files = 0
    total_chunks = 0
    total_deleted = 0
    failed_scopes: list[str] = []

    print(f"[INFO] base={base_dir}, scopes={len(scope_dirs)}, dry_run={'yes' if args.dry_run else 'no'}")

    for scope_dir in scope_dirs:
        raw_scope = scope_dir.name
        kb_scope = _normalize_scope(raw_scope)
        print(f"[SCOPE] {raw_scope} -> {kb_scope}")

        try:
            result = ingest(
                [str(scope_dir)],
                kb_scope=kb_scope,
                recursive=bool(args.recursive),
                dry_run=bool(args.dry_run),
            )
            total_scopes += 1
            total_files += int(result.get("files", 0))
            total_chunks += int(result.get("chunks", 0))
            total_deleted += int(result.get("deleted", 0))
            print(
                "[SCOPE_DONE] files={files}, chunks={chunks}, deleted={deleted}".format(
                    files=result.get("files", 0),
                    chunks=result.get("chunks", 0),
                    deleted=result.get("deleted", 0),
                )
            )
        except Exception as exc:  # pylint: disable=broad-except
            failed_scopes.append(raw_scope)
            print(f"[SCOPE_FAIL] {raw_scope}: {exc}")
            if args.fail_fast:
                break

    print(
        "[DONE] scopes={scopes}, files={files}, chunks={chunks}, deleted={deleted}, failed={failed}".format(
            scopes=total_scopes,
            files=total_files,
            chunks=total_chunks,
            deleted=total_deleted,
            failed=len(failed_scopes),
        )
    )

    if failed_scopes:
        print("[FAILED_SCOPES] " + ", ".join(failed_scopes))
        sys.exit(1)


if __name__ == "__main__":
    main()

