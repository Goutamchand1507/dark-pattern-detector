import json
import re
import sqlite3
import subprocess
import threading
import uuid
from datetime import datetime, timezone
from html import unescape
from html.parser import HTMLParser
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import unquote, urlparse

ROOT = Path(__file__).resolve().parents[2]
APP = ROOT / "darkguard-app"
BACKEND = APP / "backend"
DATA = APP / "data"
REPORTS = APP / "reports"
FRONTEND = APP / "frontend"
DB = DATA / "darkguard.db"
JAR = ROOT / "target" / "dark-pattern-detector.jar"
HOST = "127.0.0.1"
PORT = 8765

for folder in (DATA, REPORTS, FRONTEND):
    folder.mkdir(parents=True, exist_ok=True)


def now():
    return datetime.now(timezone.utc).astimezone().isoformat(timespec="seconds")


def connect():
    con = sqlite3.connect(DB, timeout=30)
    con.row_factory = sqlite3.Row
    return con


def initialize():
    with connect() as con:
        con.execute("""
            CREATE TABLE IF NOT EXISTS scans (
                id TEXT PRIMARY KEY,
                mode TEXT NOT NULL,
                target TEXT,
                status TEXT NOT NULL DEFAULT 'queued',
                score INTEGER,
                grade TEXT,
                findings_json TEXT DEFAULT '[]',
                report_html TEXT,
                created_at TEXT NOT NULL,
                completed_at TEXT,
                error TEXT
            )
        """)


def extract_report(html):
    score_match = re.search(
        r'class=["\'][^"\']*ring[^"\']*["\'][^>]*>.*?<b[^>]*>\s*(\d+)',
        html, re.I | re.S
    )
    grade_match = re.search(
        r'class=["\'][^"\']*grade[^"\']*["\'][^>]*>(.*?)</',
        html, re.I | re.S
    )

    grade = ""
    if grade_match:
        grade = re.sub(r"<[^>]+>", " ", grade_match.group(1))
        grade = unescape(" ".join(grade.split()))

    counts = {}
    for severity in ("HIGH", "MEDIUM", "LOW"):
        pattern = (
            r'class=["\'][^"\']*\bfinding\s+'
            + severity
            + r'\b[^"\']*["\']'
        )
        counts[severity] = len(re.findall(pattern, html, re.I))

    findings = [
        {"severity": severity, "count": count}
        for severity, count in counts.items()
        if count
    ]

    score = int(score_match.group(1)) if score_match else None
    return score, grade or None, findings


def update_scan(scan_id, **values):
    allowed = {
        "status", "score", "grade", "findings_json",
        "report_html", "completed_at", "error"
    }
    fields = [(key, value) for key, value in values.items() if key in allowed]
    if not fields:
        return
    assignments = ", ".join(f"{key}=?" for key, _ in fields)
    params = [value for _, value in fields] + [scan_id]
    with connect() as con:
        con.execute(f"UPDATE scans SET {assignments} WHERE id=?", params)


def run_scan(scan_id, mode, target):
    report_dir = REPORTS / scan_id
    report_dir.mkdir(parents=True, exist_ok=True)

    command = ["java", "-jar", str(JAR)]

    if mode == "demo":
        command.append("--demo")
    elif mode == "clean":
        command.append("--demo-clean")
    elif mode == "url":
        command.extend(["--url", target])
    elif mode == "flow":
        command.extend(["--flow", target])

    command.extend([
        "--headless",
        "--wait", "3",
        "--no-open",
        "--out", str(report_dir)
    ])

    update_scan(scan_id, status="running")

    try:
        if not JAR.is_file():
            raise FileNotFoundError(f"Java engine JAR not found: {JAR}")

        result = subprocess.run(
            command,
            cwd=ROOT,
            capture_output=True,
            text=True,
            encoding="utf-8",
            errors="replace",
            timeout=300
        )

        report_files = sorted(
            report_dir.glob("dark-pattern-report-*.html"),
            key=lambda p: p.stat().st_mtime,
            reverse=True
        )

        if result.returncode != 0:
            message = (result.stderr or result.stdout or "Java scanner failed").strip()
            raise RuntimeError(message[-5000:])

        if not report_files:
            raise RuntimeError(
                "Java scanner finished but no HTML report was generated. "
                + (result.stdout or "")[-3000:]
            )

        report_path = report_files[0]
        report_html = report_path.read_text(encoding="utf-8", errors="replace")
        score, grade, findings = extract_report(report_html)

        update_scan(
            scan_id,
            status="completed",
            score=score,
            grade=grade,
            findings_json=json.dumps(findings),
            report_html=str(report_path.resolve()),
            completed_at=now(),
            error=None
        )

        print(f"[DarkGuard] Scan {scan_id} completed. Report: {report_path}")

    except subprocess.TimeoutExpired:
        update_scan(
            scan_id,
            status="failed",
            error="Scan timed out after 5 minutes.",
            completed_at=now()
        )
        print(f"[DarkGuard] Scan {scan_id} timed out.")

    except Exception as exc:
        update_scan(
            scan_id,
            status="failed",
            error=str(exc)[:5000],
            completed_at=now()
        )
        print(f"[DarkGuard] Scan {scan_id} failed: {exc}")


class Handler(BaseHTTPRequestHandler):
    def send_json(self, data, status=200):
        body = json.dumps(data, ensure_ascii=False).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(body)

    def send_html(self, content):
        body = content.encode("utf-8")
        self.send_response(200)
        self.send_header("Content-Type", "text/html; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_GET(self):
        parsed = urlparse(self.path)
        path = unquote(parsed.path)

        if path == "/api/health":
            return self.send_json({
                "application": "DarkGuard",
                "status": "running",
                "version": "1.0.0",
                "database": str(DB),
                "database_exists": DB.is_file(),
                "java_engine": JAR.name,
                "java_engine_exists": JAR.is_file()
            })

        if path == "/api/history":
            with connect() as con:
                rows = con.execute(
                    "SELECT * FROM scans ORDER BY created_at DESC LIMIT 100"
                ).fetchall()
            return self.send_json([dict(row) for row in rows])

        if path.startswith("/api/scan/"):
            scan_id = path.rsplit("/", 1)[-1]
            with connect() as con:
                row = con.execute(
                    "SELECT * FROM scans WHERE id=?", (scan_id,)
                ).fetchone()
            if row is None:
                return self.send_json({"error": "Scan not found"}, 404)
            return self.send_json(dict(row))

        if path.startswith("/reports/"):
            scan_id = path.rsplit("/", 1)[-1]
            with connect() as con:
                row = con.execute(
                    "SELECT report_html FROM scans WHERE id=?", (scan_id,)
                ).fetchone()

            if row is None or not row["report_html"]:
                return self.send_json({"error": "Report not found"}, 404)

            report_path = Path(row["report_html"]).resolve()
            try:
                report_path.relative_to(REPORTS.resolve())
            except ValueError:
                return self.send_json({"error": "Invalid report path"}, 403)

            if not report_path.is_file():
                return self.send_json({"error": "Report file is missing"}, 404)

            return self.send_html(
                report_path.read_text(encoding="utf-8", errors="replace")
            )

        static_files = {
            "/": (FRONTEND / "index.html", "text/html; charset=utf-8"),
            "/assets/style.css": (FRONTEND / "assets" / "style.css", "text/css; charset=utf-8"),
            "/assets/app.js": (FRONTEND / "assets" / "app.js", "application/javascript; charset=utf-8")
        }

        if path in static_files:
            file_path, content_type = static_files[path]
            if file_path.is_file():
                body = file_path.read_bytes()
                self.send_response(200)
                self.send_header("Content-Type", content_type)
                self.send_header("Content-Length", str(len(body)))
                self.end_headers()
                self.wfile.write(body)
                return
            return self.send_json({"error": "Frontend file missing"}, 404)

        return self.send_json({"error": "Not found"}, 404)

    def do_POST(self):
        if self.path != "/api/scan":
            return self.send_json({"error": "Not found"}, 404)
        try:
            length = int(self.headers.get("Content-Length", "0"))
            if length <= 0 or length > 20000:
                return self.send_json({"error": "Invalid request body"}, 400)

            payload = json.loads(self.rfile.read(length).decode("utf-8"))
            mode = str(payload.get("mode", "url")).lower()
            target = str(payload.get("target", "")).strip()

            if mode not in ("url", "flow", "demo", "clean"):
                return self.send_json({"error": "Unsupported scan mode"}, 400)

            if mode == "url":
                parsed = urlparse(target)
                if parsed.scheme not in ("http", "https") or not parsed.netloc:
                    return self.send_json({
                        "error": "Enter a valid URL starting with http:// or https://"
                    }, 400)

            if mode == "flow":
                urls = [item.strip() for item in target.split(",") if item.strip()]
                if not urls:
                    return self.send_json({"error": "Enter URLs for the flow"}, 400)
                for item in urls:
                    parsed = urlparse(item)
                    if parsed.scheme not in ("http", "https") or not parsed.netloc:
                        return self.send_json({
                            "error": f"Invalid URL in flow: {item}"
                        }, 400)
                target = ",".join(urls)

            if mode in ("demo", "clean"):
                target = ""

            scan_id = uuid.uuid4().hex[:12]
            created = now()

            with connect() as con:
                con.execute("""
                    INSERT INTO scans
                    (id, mode, target, status, findings_json, created_at)
                    VALUES (?, ?, ?, 'queued', '[]', ?)
                """, (scan_id, mode, target, created))

            worker = threading.Thread(
                target=run_scan,
                args=(scan_id, mode, target),
                daemon=True
            )
            worker.start()

            return self.send_json({
                "id": scan_id,
                "status": "queued",
                "message": "Scan accepted"
            }, 202)

        except json.JSONDecodeError:
            return self.send_json({"error": "Invalid JSON"}, 400)
        except Exception as exc:
            return self.send_json({"error": str(exc)}, 500)

    def log_message(self, format, *args):
        print("[HTTP]", format % args)


if __name__ == "__main__":
    initialize()
    print("DarkGuard backend starting...")
    print(f"Project: {ROOT}")
    print(f"Java engine found: {JAR.is_file()}")
    print(f"Database: {DB}")
    print(f"API: http://{HOST}:{PORT}")
    ThreadingHTTPServer((HOST, PORT), Handler).serve_forever()


