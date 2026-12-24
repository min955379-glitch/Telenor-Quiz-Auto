#!/bin/sh
# Usage (daily quiz, up to 10 answers):
#   ./update-answers.sh 2026-12-24 "A1" "A2" ... "A10"
# Writes answers.json with empty question_text (app stops instead of
# guessing for remote answers without question_text — fix C9 — so prefer
# writing question_text for each answer; use manual answers in the app
# only when the quiz order is certain).
# Fixes M32: no assert (disabled under python3 -O), real validation,
# backup of previous answers.json, trailing newline.
set -eu; cd "$(dirname "$0")"
python3 - "$@" <<'PY'
import json,sys,shutil,os,re
args=sys.argv[1:]
if not (2 <= len(args) <= 11):
    sys.exit("ERROR: need date + 1 to 10 answers")
d,a=args[0],args[1:]
if not re.fullmatch(r"\d{4}-\d{2}-\d{2}", d):
    sys.exit("ERROR: date must be YYYY-MM-DD, got %r" % d)
if not all(x.strip() for x in a):
    sys.exit("ERROR: answers must not be empty")
if len(set(x.strip() for x in a)) != len(a):
    sys.exit("WARNING: duplicate answers present (check them), continuing")
if os.path.exists("answers.json"):
    shutil.copyfile("answers.json","answers.json.bak")
data={"date":d,"answers":[{"question_no":i+1,"question_text":"","correct_text":x.strip()} for i,x in enumerate(a)]}
with open("answers.json","w") as f:
    json.dump(data,f,indent=1); f.write("\n")
print("answers.json updated",d,len(a),"answers")
PY
