import json
import sys

if len(sys.argv) < 2:
    print("Usage: inject_sha1.py <sha1_plain>")
    sys.exit(0)

sha = sys.argv[1].strip().lower()
path = "app/google-services.json"
try:
    with open(path, "r", encoding="utf-8") as f:
        data = json.load(f)
    updated = False
    for client in data.get("client", []):
        oauths = client.setdefault("oauth_client", [])
        found = any(o.get("android_info", {}).get("certificate_hash", "").lower() == sha for o in oauths)
        if not found:
            oauths.append({
                "client_id": "110010125448-auto-generated.apps.googleusercontent.com",
                "client_type": 1,
                "android_info": {
                    "package_name": client.get("client_info", {}).get("android_client_info", {}).get("package_name", "com.aistudio.netviva.qrxkmp"),
                    "certificate_hash": sha
                }
            })
            updated = True
    if updated:
        with open(path, "w", encoding="utf-8") as f:
            json.dump(data, f, indent=2)
        print(f"Injected active signing SHA-1 ({sha}) into {path}")
    else:
        print(f"Signing SHA-1 ({sha}) already present in {path}")
except Exception as e:
    print(f"Warning: could not update {path}: {e}")
