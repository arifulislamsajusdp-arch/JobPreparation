import json
import os

app_id = "1:110010125448:android:3ae5834c07cbf87087233d"
gs_proj = ""

if os.path.exists("app/google-services.json"):
    try:
        with open("app/google-services.json", "r", encoding="utf-8") as f:
            gs = json.load(f)
        gs_proj = gs.get("project_info", {}).get("project_id", "")
        clients = gs.get("client", [])
        if clients:
            cid = clients[0].get("client_info", {}).get("mobilesdk_app_id", "")
            if cid:
                app_id = cid
    except Exception:
        pass

print(f"{app_id}|{gs_proj}")
