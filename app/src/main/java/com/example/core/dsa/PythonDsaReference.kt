package com.example.core.dsa

data class PythonReferenceModule(
    val title: String,
    val dsaTag: String,
    val complexity: String,
    val snippet: String
)

/**
 * Mirrors every Android engine back to the requested Python + Streamlit DSA specification
 * so students and evaluators can inspect the exact Python reference inside Project COMPAS.
 */
object PythonDsaReference {
    val modules: List<PythonReferenceModule> = listOf(
        PythonReferenceModule(
            title = "1. Operator Auth & Rate Limit",
            dsaTag = "dict + collections.deque",
            complexity = "O(1) lookup & window eviction",
            snippet = """
import hashlib, hmac, secrets, time
from collections import deque

operators: dict[str, tuple[bytes, bytes]] = {}
failed_windows: dict[str, deque[float]] = {}

def register(user: str, password: str) -> None:
    salt = secrets.token_bytes(16)
    digest = hashlib.pbkdf2_hmac("sha256", password.encode(), salt, 120_000)
    operators[user.lower()] = (salt, digest)

def login(user: str, password: str, window_s: int = 60, max_tries: int = 5) -> bool:
    u, now = user.lower(), time.time()
    q = failed_windows.setdefault(u, deque())
    while q and now - q[0] > window_s:
        q.popleft()  # Amortized O(1) sliding window
    if len(q) >= max_tries or u not in operators:
        q.append(now)
        return False
    salt, expected = operators[u]
    actual = hashlib.pbkdf2_hmac("sha256", password.encode(), salt, 120_000)
    ok = hmac.compare_digest(actual, expected)  # Constant-time
    q.clear() if ok else q.append(now)
    return ok
            """.trimIndent()
        ),
        PythonReferenceModule(
            title = "2. SHA-256 & 64-bit dHash Matching",
            dsaTag = "dict + bit_count() Hamming",
            complexity = "O(1) exact · O(n) perceptual scan",
            snippet = """
import hashlib
from PIL import Image

sha_index: dict[str, str] = {}
dhash_index: dict[str, int] = {}

def compute_dhash(img: Image.Image) -> int:
    small = img.convert("L").resize((9, 8), Image.Resampling.LANCZOS)
    px = list(small.getdata())
    bits = 0
    for row in range(8):
        for col in range(8):
            idx = row * 9 + col
            if px[idx] > px[idx + 1]:
                bits |= (1 << (row * 8 + col))
    return bits

def hamming(h1: int, h2: int) -> int:
    return (h1 ^ h2).bit_count()

def match_image(raw_bytes: bytes, img: Image.Image, threshold: int = 10):
    sha = hashlib.sha256(raw_bytes).hexdigest()
    dh = compute_dhash(img)
    exact = sha_index.get(sha)  # O(1)
    similar = [
        (sid, hamming(dh, h))
        for sid, h in dhash_index.items()
        if sid != exact and hamming(dh, h) <= threshold
    ]
    return exact, sorted(similar, key=lambda x: x[1])
            """.trimIndent()
        ),
        PythonReferenceModule(
            title = "3. Max-Heap COMPAS Ranking & Deceased Guard",
            dsaTag = "heapq (negated min-heap)",
            complexity = "O(log n) push/pop",
            snippet = """
import heapq

def build_priority_heap(suspects: dict[str, dict]):
    heap = []
    for sid, rec in suspects.items():
        if rec["is_deceased"]:
            rec["risk_tier"] = "NO_PREDICTION_DECEASED"
            continue  # Skip risk scoring completely
        heapq.heappush(heap, (-rec["risk_score"], sid, rec))
    return heap

def tier_for(score: int) -> str:
    if score >= 70: return "RED"     # High Risk
    if score >= 40: return "BLUE"    # Medium Risk
    return "YELLOW"                  # Low Risk
            """.trimIndent()
        ),
        PythonReferenceModule(
            title = "4. Hash-Chained Audit Log & OSINT BFS",
            dsaTag = "Hash Chain + Adjacency List",
            complexity = "O(n) verify · O(V+E) BFS",
            snippet = """
import hashlib
from collections import deque

def append_block(chain: list[dict], actor: str, action: str, detail: str):
    prev = chain[-1]["hash"] if chain else "0" * 64
    payload = f"{len(chain)}|{actor}|{action}|{detail}|{prev}"
    chain.append({"index": len(chain), "prev": prev,
                  "hash": hashlib.sha256(payload.encode()).hexdigest()})

def bfs_path(graph: dict[str, list[str]], src: str, dst: str) -> list[str]:
    q, seen, parent = deque([src]), {src}, {src: None}
    while q:
        cur = q.popleft()
        if cur == dst:
            path = []
            while cur is not None:
                path.append(cur); cur = parent[cur]
            return path[::-1]
        for nxt in graph.get(cur, []):
            if nxt not in seen:
                seen.add(nxt); parent[nxt] = cur; q.append(nxt)
    return []
            """.trimIndent()
        ),
        PythonReferenceModule(
            title = "5. Streamlit UI + Emergency Wipe (C:\\ fallback)",
            dsaTag = "Streamlit + pathlib",
            complexity = "Safe cross-platform disk snapshot",
            snippet = """
import json, pathlib, streamlit as st

def emergency_wipe(state: dict, redact: bool = True):
    win_dir = pathlib.Path(r"C:\\ProjectCOMPAS_Emergency")
    target = win_dir if win_dir.drive else pathlib.Path.home() / "ProjectCOMPAS_Emergency"
    target.mkdir(parents=True, exist_ok=True)
    snap = target / "emergency_snapshot.json"
    payload = {"records_cleared": len(state), "redacted": redact}
    snap.write_text(json.dumps(payload, indent=2), encoding="utf-8")
    state.clear()
    st.warning(f"Cleared in-memory stores. Snapshot saved to {snap}")
            """.trimIndent()
        )
    )
}
