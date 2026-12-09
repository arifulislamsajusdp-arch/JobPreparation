import json
import os
import sys

file_path = "docs/questions_sync_template.json"
if not os.path.exists(file_path):
    print(f"Skipping: {file_path} not found.")
    sys.exit(0)

with open(file_path, "r", encoding="utf-8") as f:
    data = json.load(f)

assert isinstance(data.get("version"), int) and data["version"] >= 1, "version must be integer >= 1"
questions = data.get("questions", [])
formulas = data.get("formulas", [])
assert isinstance(questions, list), "questions must be a list"
assert isinstance(formulas, list), "formulas must be a list"

for q in questions:
    assert q.get("id") and q.get("questionBn") and q.get("answerBn"), f"Invalid question entry: {q}"
for fm in formulas:
    assert fm.get("id") and fm.get("titleBn") and fm.get("formulaEn"), f"Invalid formula entry: {fm}"

print(f"Validated {file_path} (v{data['version']}): {len(questions)} questions, {len(formulas)} formulas.")
