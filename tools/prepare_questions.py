#!/usr/bin/env python3
"""把题库与四段式解析合并成 App 内置的 assets/questions.json。"""
import argparse, glob, json, os, re

def split_points(text):
    parts = re.split(r"[\n；;。、，,]+", text or "")
    seen = []
    for p in parts:
        p = p.strip(" ：:→-—（）()")
        if 2 <= len(p) <= 24 and p not in seen: seen.append(p)
    return seen[:5]

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--source", default=os.path.join(os.path.dirname(__file__), "..", "..", "题库"))
    ap.add_argument("--out", default=os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "assets", "questions.json"))
    args = ap.parse_args(); src = args.source; questions = []
    for name in ("gd_gkzhenti_bank.json", "questions_app.json"):
        with open(os.path.join(src, name), encoding="utf-8") as f: questions.extend(json.load(f))
    answers = {}
    for path in sorted(glob.glob(os.path.join(src, "reference_answers*.json")), key=os.path.getmtime):
        try:
            with open(path, encoding="utf-8") as f: data = json.load(f)
        except Exception: continue
        items = data.get("items", []) if isinstance(data, dict) else []
        if isinstance(items, dict): items = [dict(v, id=k) for k, v in items.items() if isinstance(v, dict)]
        for item in items:
            if isinstance(item, dict) and item.get("id"): answers[item["id"]] = item
    merged = []; missing = []
    for q in questions:
        ans = answers.get(q["id"])
        if not ans: missing.append(q["id"]); continue
        tips = ans.get("tips", "")
        merged.append({"id": q.get("id", ""), "source": q.get("source", ""), "province": q.get("province", ""), "year": q.get("year", 0), "category": q.get("category", ""), "title": q.get("title", ""), "duration": q.get("duration", ""), "exam_type": q.get("exam_type", ""), "material": q.get("material", "") or "", "answer": {"analysis": ans.get("analysis", ""), "approach": ans.get("approach", ""), "answer": ans.get("answer", ""), "tips": tips}, "referencePoints": split_points(tips)})
    os.makedirs(os.path.dirname(args.out), exist_ok=True)
    with open(args.out, "w", encoding="utf-8") as f: json.dump(merged, f, ensure_ascii=False, separators=(",", ":"))
    print(f"已生成 {len(merged)} 题；缺少解析 {len(missing)} 题；文件 {os.path.getsize(args.out) / 1024:.0f} KB")
if __name__ == "__main__": main()
