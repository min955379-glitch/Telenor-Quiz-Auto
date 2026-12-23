#!/bin/sh
# Usage: ./update-answers.sh 2026-12-24 "A1" "A2" "A3" "A4" "A5"
# Writes answers.json; then push answers.json to Telenor-Quiz-Auto main
# and telenor-answers.json to DailyMB main (daily Telenor job does this).
set -eu; cd "$(dirname "$0")"
python3 - "$@" <<'PY'
import json,sys
assert len(sys.argv)==7, "need date + 5 answers"
d,a=sys.argv[1],sys.argv[2:7]
json.dump({"date":d,"answers":[{"question_no":i+1,"question_text":"","correct_text":x} for i,x in enumerate(a)]},open("answers.json","w"),indent=1)
print("answers.json updated",d,a)
PY
