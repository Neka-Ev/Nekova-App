import argparse
import os
import re
import sys
from pathlib import Path
from typing import Dict, List

from langchain_community.document_loaders import TextLoader
from langchain_core.documents import Document
from langchain_text_splitters import MarkdownTextSplitter


def _python_backend_root() -> Path:
    # .../pythonBackend/developer/scripts -> .../pythonBackend
    return Path(__file__).resolve().parents[2]


def _ensure_import_root() -> None:
    root = _python_backend_root()
    if str(root) not in sys.path:
        sys.path.insert(0, str(root))


def _normalize_scope(raw: str) -> str:
    value = (raw or "").strip().lower()
    value = re.sub(r"[^a-z0-9_\-]", "_", value)
    value = re.sub(r"_+", "_", value).strip("_")
    if not value:
        value = "knowledge_general"
    if not value.startswith("knowledge_"):
        value = "knowledge_" + value
    return value


def _read_markdown(file_path: Path) -> List[Document]:
    loader = TextLoader(str(file_path), encoding="utf-8")
    docs = loader.load()
    splitter = MarkdownTextSplitter(chunk_size=800, chunk_overlap=100)
    return splitter.split_documents(docs)


def _inject_metadata(docs: List[Document], file_path: Path, kb_scope: str) -> List[Document]:
    source = file_path.name
    title = file_path.stem
    suffix = file_path.suffix.lower().lstrip(".")

    for idx, doc in enumerate(docs, start=1):
        metadata = dict(doc.metadata or {})
        metadata["source"] = source
        metadata["title"] = metadata.get("title") or title
        metadata["kb_scope"] = kb_scope
        metadata["doc_type"] = "knowledge"
        metadata["content_type"] = suffix or "unknown"
        metadata["chunk_index"] = idx
        metadata["path"] = str(file_path)

        # Keep older compatibility fields if used by existing code.
        if "type" not in metadata:
            metadata["type"] = "knowledge"

        doc.metadata = metadata

    return docs


def _collect_files(inputs: List[str], recursive: bool) -> List[Path]:
    collected: List[Path] = []
    allowed = {".md", ".markdown"}

    for raw in inputs:
        candidate = Path(raw).expanduser().resolve()
        if not candidate.exists():
            print(f"[WARN] path not found: {candidate}")
            continue

        if candidate.is_file():
            if candidate.suffix.lower() in allowed:
                collected.append(candidate)
            else:
                print(f"[WARN] skip unsupported file: {candidate}")
            continue

        if candidate.is_dir():
            pattern = "**/*" if recursive else "*"
            for item in candidate.glob(pattern):
                if item.is_file() and item.suffix.lower() in allowed:
                    collected.append(item.resolve())

    # de-dup while preserving order
    seen = set()
    result: List[Path] = []
    for item in collected:
        key = str(item)
        if key in seen:
            continue
        seen.add(key)
        result.append(item)
    return result


def _load_documents(file_path: Path) -> List[Document]:
    suffix = file_path.suffix.lower()
    if suffix in {".md", ".markdown"}:
        return _read_markdown(file_path)
    return []


def _delete_previous_chunks(vector_store, source: str, kb_scope: str) -> int:
    existing = vector_store.get(where={"$and": [{"source": source}, {"kb_scope": kb_scope}]})
    ids = existing.get("ids") if isinstance(existing, dict) else []
    if not ids:
        return 0
    vector_store.delete(ids=ids)
    return len(ids)


def ingest(inputs: List[str], kb_scope: str, recursive: bool, dry_run: bool) -> Dict[str, int]:
    files = _collect_files(inputs, recursive=recursive)
    if not files:
        print("[INFO] no supported files found (.md/.markdown)")
        return {"files": 0, "chunks": 0, "deleted": 0}

    total_chunks = 0
    total_deleted = 0

    rag_manager = None
    if not dry_run:
        _ensure_import_root()
        from core.rag import rag_manager as manager  # pylint: disable=import-outside-toplevel

        rag_manager = manager

    for file_path in files:
        docs = _load_documents(file_path)
        docs = _inject_metadata(docs, file_path=file_path, kb_scope=kb_scope)

        print(f"[INFO] {file_path.name}: chunks={len(docs)}")
        if not docs:
            continue

        if not dry_run and rag_manager is not None:
            deleted = _delete_previous_chunks(rag_manager.vector_store, file_path.name, kb_scope)
            if deleted:
                print(f"[INFO] removed old chunks: {deleted} (source={file_path.name}, scope={kb_scope})")
            rag_manager.add_documents(docs)
            total_deleted += deleted

        total_chunks += len(docs)

    return {"files": len(files), "chunks": total_chunks, "deleted": total_deleted}


def main() -> None:
    parser = argparse.ArgumentParser(
        description="Ingest markdown into shared vector DB with strict kb_scope metadata."
    )
    parser.add_argument(
        "--input",
        action="append",
        required=True,
        help="Input file or folder. Can be used multiple times.",
    )
    parser.add_argument(
        "--kb-scope",
        required=True,
        help="Knowledge scope, e.g. knowledge_python / fastapi (auto-normalized).",
    )
    parser.add_argument(
        "--recursive",
        action="store_true",
        help="When input is a directory, recursively scan subfolders.",
    )
    parser.add_argument(
        "--dry-run",
        action="store_true",
        help="Parse/split and print stats only; does not write vector DB.",
    )

    args = parser.parse_args()
    scope = _normalize_scope(args.kb_scope)

    print(f"[INFO] kb_scope={scope}")
    result = ingest(args.input, kb_scope=scope, recursive=bool(args.recursive), dry_run=bool(args.dry_run))

    print(
        "[DONE] files={files}, chunks={chunks}, deleted={deleted}, dry_run={dry}".format(
            files=result["files"],
            chunks=result["chunks"],
            deleted=result["deleted"],
            dry="yes" if args.dry_run else "no",
        )
    )


if __name__ == "__main__":
    main()

