#!/bin/sh
# Usage (daily quiz, up to 10 answers):
#   ./update-answers.sh 2026-12-24 "A1" "A2" ... "A10"
# Writes answers.json with empty question_text (order fallback in app).
# Preferred: write question_text for each answer in answers.json directly,
# so the app matches each on-screen question by similarity and stops if
# unsure. Then push answers.json to Telenor-Quiz-Auto main and
# telenor-answers.json to DailyMB main (daily Telenor job does this).
set -eu; cd "$(dirname "$0")"
python3 - "$@" <<'PY'
import json,sys
assert 2 <= len(sys.argv) <= 11, "need date + 1 to 10 answers"
d,a=sys.argv[1],sys.argv[2:]
assert all(x.strip() for x in a), "answers must not be empty"
json.dump({"date":d,"answers":[{"question_no":i+1,"question_text":"","correct_text":x} for i,x in enumerate(a)]},open("answers.json","w"),indent=1)
print("answers.json updated",d,len(a),"answers",a)
PY
