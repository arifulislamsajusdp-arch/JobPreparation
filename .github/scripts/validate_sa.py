import base64
import json
import os
import sys

raw = os.environ.get("RAW_SA", "").strip()
out_path = sys.argv[1] if len(sys.argv) > 1 else "firebase-sa.json"
parsed = None

try:
    parsed = json.loads(raw)
except Exception:
    try:
        decoded = base64.b64decode("".join(raw.splitlines())).decode("utf-8")
        parsed = json.loads(decoded)
    except Exception:
        parsed = None

if not isinstance(parsed, dict) or not parsed.get("private_key") or not parsed.get("client_email"):
    print("invalid|")
    sys.exit(0)

try:
    with open(out_path, "w", encoding="utf-8") as f:
        json.dump(parsed, f)
    print(f"ok|{parsed.get('project_id', '')}")
except Exception:
    print("invalid|")
