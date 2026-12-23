#!/usr/bin/env python3
"""
Languesy v4 Open-Corpus Curation Pipeline
-----------------------------------------
Builds clean, deduplicated, CEFR-classified English learning lessons from
open-licensed datasets ONLY (zero proprietary scraping, zero templated filler):

  1. NGSL 1.2 (2,809 words, CC BY-SA 4.0)      - https://www.newgeneralservicelist.com/new-general-service-list
  2. NGSL-Spoken 1.2 (721 words, CC BY-SA 4.0)  - https://www.newgeneralservicelist.com/ngsl-spoken
  3. NAWL 1.2 (957 words, CC BY-SA 4.0)         - https://www.newgeneralservicelist.com/new-academic-word-list
  4. Tatoeba English sentences (CC BY 2.0 FR)   - https://downloads.tatoeba.org/exports/per_language/eng/eng_sentences.tsv.bz2

Outputs (in --out-dir, default app/src/main/assets/packs):
  - en_chunks_2000.json  (compatible drop-in corpus asset with real Tatoeba sentences & authentic metadata)
  - en_core_words.json   (prioritized target core words: NGSL-S -> NGSL -> NAWL with SFI ranks & lemma coverage)
  - corpus_audit.json    (machine-readable audit report with exact filter/dedup/coverage numbers)

Usage:
  python3 tools/build_languesy_corpus.py --raw-dir ./corpus_raw --out-dir app/src/main/assets/packs
"""

import argparse
import bz2
import csv
import json
import os
import re
import sys
import urllib.request
from collections import Counter, defaultdict
from difflib import SequenceMatcher

UA = (
    "Mozilla/5.0 (compatible; Google-Agent; "
    "+https://developers.google.com/crawling/docs/crawlers-fetchers/google-agent)"
)

SOURCES = {
    "NGSL_12_stats.csv": "https://www.newgeneralservicelist.com/s/NGSL_12_stats.csv",
    "NGSL_12_lemmatized_for_teaching.csv": "https://www.newgeneralservicelist.com/s/NGSL_12_lemmatized_for_teaching.csv",
    "NGSL-Spoken_12_stats.csv": "https://www.newgeneralservicelist.com/s/NGSL-Spoken_12_stats.csv",
    "NGSL-Spoken_12_lemmatized_for_teaching.csv": "https://www.newgeneralservicelist.com/s/NGSL-Spoken_12_lemmatized_for_teaching.csv",
    "NAWL_12_stats.csv": "https://www.newgeneralservicelist.com/s/NAWL_12_stats.csv",
    "NAWL_12_lemmatized_for_teaching.csv": "https://www.newgeneralservicelist.com/s/NAWL_12_lemmatized_for_teaching.csv",
    "eng_sentences.tsv.bz2": "https://downloads.tatoeba.org/exports/per_language/eng/eng_sentences.tsv.bz2",
}

# Common Tatoeba meme / proper-noun-heavy names & places to keep examples general & natural
BLOCKED_NAMES = {
    "tom", "mary", "muiriel", "sami", "layla", "john", "jane", "bob", "alice",
    "boston", "australia", "japan", "french", "german", "spanish", "russian",
    "chinese", "tatoeba", "dan", "linda", "ken", "nancy", "bill", "sue", "mike",
    "mark", "paul", "anna", "emily", "jack", "kate", "nick", "lisa", "dave",
    "frank", "henry", "peter", "george", "steve", "jim", "joe", "ben", "sam",
    "maria", "laura", "sarah", "chris", "alex", "laurie", "yumi", "kenji",
    "taro", "hanako", "ziri", "amira", "omar", "fatima", "kyle", "brad", "todd",
    "greg", "jeff", "carl", "diana", "helen", "claire", "rachel", "susan", "betty",
    "bostonian", "paris", "tokyo", "london", "new york", "chicago", "florida",
    "texas", "california", "france", "germany", "spain", "italy", "russia", "china",
    "brazil", "canada", "mexico", "england", "ireland", "scotland", "sweden",
}

BLOCKED_PROFANITY_AND_DARK = {
    "fuck", "fucking", "fucked", "fucker", "shit", "shitty", "bitch", "bastard",
    "asshole", "damn", "crap", "dick", "cock", "pussy", "cunt", "whore", "slut",
    "nigger", "faggot", "retard", "retarded", "suicide", "kill", "killed", "murder",
    "rape", "raped", "porn", "sex", "sexy", "naked", "nude", "drunk", "cocaine",
    "heroin", "meth", "weed", "marijuana", "gun", "shoot", "shot", "bomb", "terrorist",
    "corpse", "blood", "bleed", "bleeding", "vomit", "poop", "pee", "fart", "penis",
    "vagina", "boobs", "breast", "prostitute", "hangover", "piss", "pissed",
}

ARCHAIC_WORDS = {
    "thou", "thee", "thy", "thine", "hast", "doth", "dost", "shalt", "wilt",
    "whilst", "amongst", "unto", "whence", "thence", "hither", "thither", "methinks",
    "forsooth", "hark", "ye", "nay", "ere", "betwixt",
}

FUNCTION_STOPWORDS = {
    "a", "an", "the", "of", "to", "in", "on", "at", "by", "for", "with", "from",
    "as", "is", "are", "was", "were", "be", "been", "being", "am", "do", "does",
    "did", "have", "has", "had", "will", "would", "can", "could", "may", "might",
    "must", "should", "shall", "and", "or", "but", "if", "so", "yet", "nor", "that",
    "this", "these", "those", "it", "its", "he", "him", "his", "she", "her", "hers",
    "they", "them", "their", "we", "us", "our", "you", "your", "i", "me", "my", "mine",
}

CLEAN_SENT_RE = re.compile(r"^[A-Z][A-Za-z0-9 ,'\-\.\?!;:\u2019]*[\.\?!]$")
TOKEN_RE = re.compile(r"[A-Za-z]+(?:'[A-Za-z]+)?")
NORM_RE = re.compile(r"[^a-z0-9\s]")
URL_OR_HTML_RE = re.compile(r"(https?://|www\.|<[^>]+>|&\w+;|@)", re.I)


def download_if_missing(raw_dir: str) -> None:
    os.makedirs(raw_dir, exist_ok=True)
    for fname, url in SOURCES.items():
        fpath = os.path.join(raw_dir, fname)
        if os.path.exists(fpath) and os.path.getsize(fpath) > 0:
            continue
        print(f"Downloading {fname} from {url} ...")
        req = urllib.request.Request(url, headers={"User-Agent": UA})
        with urllib.request.urlopen(req, timeout=120) as resp, open(fpath, "wb") as out:
            while True:
                chunk = resp.read(65536)
                if not chunk:
                    break
                out.write(chunk)
        print(f"  Saved {fpath} ({os.path.getsize(fpath):,} bytes)")


def load_stats(path: str, word_col: str, rank_col: str, sfi_col: str):
    data = {}
    raw_count = 0
    with open(path, "r", encoding="utf-8-sig", errors="replace") as f:
        reader = csv.DictReader(f)
        for row in reader:
            raw_count += 1
            w = (row.get(word_col) or "").strip().lower()
            if not w:
                continue
            try:
                rank = int(float(row.get(rank_col) or 99999))
            except ValueError:
                rank = 99999
            try:
                sfi = float(row.get(sfi_col) or 0.0)
            except ValueError:
                sfi = 0.0
            data[w] = {"word": w, "rank": rank, "sfi": sfi}
    return data, raw_count


def load_lemma_map(path: str, valid_heads: set):
    lemma_to_head = {}
    for w in valid_heads:
        lemma_to_head[w] = w
    with open(path, "r", encoding="utf-8-sig", errors="replace") as f:
        for line in f:
            line = line.strip()
            if not line or line.startswith("##"):
                continue
            parts = [p.strip().lower() for p in line.split(",") if p.strip()]
            if not parts:
                continue
            head = parts[0]
            if head not in valid_heads:
                continue
            for form in parts:
                if form not in lemma_to_head:
                    lemma_to_head[form] = head
    return lemma_to_head


def normalize_text(s: str) -> str:
    return re.sub(r"\s+", " ", NORM_RE.sub(" ", s.lower())).strip()


def tokenize_alpha(s: str):
    return [t.lower() for t in TOKEN_RE.findall(s)]


def classify_cefr_word(domain: str, rank: int, total_in_domain: int) -> str:
    frac = rank / max(total_in_domain, 1)
    if domain == "Spoken":
        return "A1" if frac <= 0.55 else "A2"
    if domain == "General":
        if frac <= 0.28:
            return "A2"
        elif frac <= 0.72:
            return "B1"
        else:
            return "B2"
    # Academic (NAWL)
    return "B2" if frac <= 0.45 else "C1"


def classify_lesson_cefr(domain: str, avg_rank_frac: float, avg_len: float) -> str:
    if domain == "Spoken":
        return "A1" if (avg_rank_frac <= 0.52 and avg_len <= 7.8) else "A2"
    if domain == "General":
        if avg_rank_frac <= 0.25 and avg_len <= 7.5:
            return "A2"
        elif avg_rank_frac <= 0.72:
            return "B1"
        else:
            return "B2"
    return "B2" if (avg_rank_frac <= 0.42 and avg_len <= 11.5) else "C1"


def compute_phonetic_tip(sentence: str) -> str:
    """Deterministic, sentence-accurate pronunciation focus (NOT blind rotation)."""
    low = sentence.lower()
    words = tokenize_alpha(sentence)
    hits = []
    if re.search(r"\b\w*sts\b", low):
        hits.append("Final '-sts' cluster: release both /s/ sounds cleanly without dropping the ending.")
    elif re.search(r"\b\w*sks\b", low):
        hits.append("Final '-sks' cluster: articulate /s-k-s/ briskly without adding an extra vowel.")
    elif re.search(r"\b\w*ths\b", low):
        hits.append("Final '-ths' cluster: transition smoothly from dental /θ/ or /ð/ to /s/ or /z/.")
    elif any(w.endswith("ed") and len(w) > 3 and w not in {"need", "feed", "seed", "speed", "bed", "red", "fed", "led", "shed", "wed", "sled", "bled", "fled", "bred"} for w in words):
        ed_words = [w for w in words if w.endswith("ed") and len(w) > 3 and w not in {"need", "feed", "seed", "speed"}]
        ex = ", ".join(dict.fromkeys(ed_words[:2]))
        hits.append(f"Past '-ed' endings ({ex}): release as /t/, /d/, or /ɪd/ without adding an extra syllable.")
    elif any(w.endswith("ing") and len(w) > 4 for w in words):
        ing_words = [w for w in words if w.endswith("ing") and len(w) > 4]
        ex = ", ".join(dict.fromkeys(ing_words[:2]))
        hits.append(f"'-ing' ending ({ex}): keep a light nasal /ŋ/ with no hard /g/ release.")
    elif re.search(r"\b(th|they|them|this|that|these|those|think|thought|through|three|thank|with|both|other|another|mother|father|brother)\b", low):
        th_words = re.findall(r"\b[a-z]*th[a-z]*\b", low)
        ex = ", ".join(dict.fromkeys(th_words[:2]))
        hits.append(f"Dental 'th' ({ex}): keep tongue tip lightly between teeth with steady airflow.")
    elif any(w.endswith(("v", "ve")) for w in words):
        v_words = [w for w in words if w.endswith(("v", "ve"))]
        hits.append(f"Labiodental /v/ ({v_words[0]}): upper teeth touch lower lip lightly with continuous voicing.")
    else:
        hits.append("Connected speech: link final consonants smoothly into following vowels and keep function words unstressed.")
    return hits[0]


def compute_stress_pattern(sentence: str) -> str:
    """Marks likely content words uppercase while preserving exact sentence text & punctuation."""
    parts = re.split(r"(\s+)", sentence)
    out = []
    for tok in parts:
        if not tok.strip():
            out.append(tok)
            continue
        alpha = re.sub(r"[^A-Za-z']", "", tok).lower()
        base = alpha.split("'")[0]
        if alpha in FUNCTION_STOPWORDS or (base in FUNCTION_STOPWORDS and "'" in alpha and alpha.endswith(("'m", "'s", "'re", "'ve", "'ll", "'d"))):
            out.append(tok.lower())
        elif len(alpha) <= 2 and alpha in {"to", "of", "in", "on", "at", "by", "as", "or", "if", "so", "be", "am", "is", "do", "up", "no"}:
            out.append(tok.lower())
        else:
            out.append(tok.upper())
    return "".join(out)


def is_fuzzy_dup(norm_cand: str, tok_cand: set, accepted_norms: list, accepted_toks: list, inv_index: dict) -> tuple:
    """Returns (is_dup, reason) using inverted index for fast Jaccard + SequenceMatcher checks."""
    # Gather candidate matches sharing at least 2 tokens (or 1 for very short sentences)
    match_counts = Counter()
    for t in tok_cand:
        for idx in inv_index.get(t, ()):
            match_counts[idx] += 1
    min_shared = 2 if len(tok_cand) >= 4 else 1
    cand_len = len(norm_cand)
    for idx, shared in match_counts.items():
        if shared < min_shared:
            continue
        other_tok = accepted_toks[idx]
        union_sz = len(tok_cand | other_tok)
        if union_sz > 0 and (shared / union_sz) >= 0.72:
            return True, "jaccard"
        other_norm = accepted_norms[idx]
        if abs(cand_len - len(other_norm)) <= max(6, int(0.32 * max(cand_len, len(other_norm)))):
            if SequenceMatcher(None, norm_cand, other_norm).ratio() >= 0.72:
                return True, "seqmatch"
    return False, ""


def main():
    parser = argparse.ArgumentParser(description="Build Languesy v4 open-licensed English corpus.")
    parser.add_argument("--raw-dir", default="corpus_raw", help="Directory containing downloaded raw corpus files.")
    parser.add_argument("--out-dir", default="app/src/main/assets/packs", help="Output directory for JSON assets.")
    parser.add_argument("--skip-download", action="store_true", help="Do not attempt to download missing raw files.")
    args = parser.parse_args()

    if not args.skip_download:
        download_if_missing(args.raw_dir)

    os.makedirs(args.out_dir, exist_ok=True)

    # 1. Load official NGSL-S, NGSL, and NAWL datasets
    ngsl_stats, ngsl_raw = load_stats(os.path.join(args.raw_dir, "NGSL_12_stats.csv"), "Lemma", "SFI Rank", "SFI")
    ngsls_stats, ngsls_raw = load_stats(os.path.join(args.raw_dir, "NGSL-Spoken_12_stats.csv"), "Lemma", "Rank", "SFI")
    nawl_stats, nawl_raw = load_stats(os.path.join(args.raw_dir, "NAWL_12_stats.csv"), "Word", "Rank", "SFI")

    ngsl_heads = set(ngsl_stats.keys())
    ngsls_heads = set(ngsls_stats.keys())
    nawl_heads = set(nawl_stats.keys())
    all_heads = ngsl_heads | ngsls_heads | nawl_heads

    map_ngsl = load_lemma_map(os.path.join(args.raw_dir, "NGSL_12_lemmatized_for_teaching.csv"), ngsl_heads)
    map_ngsls = load_lemma_map(os.path.join(args.raw_dir, "NGSL-Spoken_12_lemmatized_for_teaching.csv"), ngsls_heads)
    map_nawl = load_lemma_map(os.path.join(args.raw_dir, "NAWL_12_lemmatized_for_teaching.csv"), nawl_heads)

    # Combined priority lemma map: NAWL -> NGSL-S -> NGSL (for detecting domain hits accurately)
    print(f"Loaded word lists: NGSL-S={len(ngsls_heads)}, NGSL={len(ngsl_heads)}, NAWL={len(nawl_heads)}, Union={len(all_heads)}")

    # 2. Scan Tatoeba English sentences once, applying strict quality filters and indexing best candidates per core word
    tatoeba_path = os.path.join(args.raw_dir, "eng_sentences.tsv.bz2")
    reject_stats = Counter()
    total_tatoeba = 0
    clean_pool = 0

    # Keep up to TOP_K scored clean sentences per headword across each domain priority
    TOP_K = 8
    candidates_by_word = defaultdict(list)  # headword -> list of (score, tid, text, norm, tok_set, word_len, matched_heads_tuple)
    seen_tatoeba_norms = set()

    with bz2.open(tatoeba_path, "rt", encoding="utf-8", errors="replace") as f:
        for line in f:
            total_tatoeba += 1
            parts = line.rstrip("\n").split("\t")
            if len(parts) < 3:
                reject_stats["malformed_row"] += 1
                continue
            tid, lang, text = parts[0], parts[1], parts[2].strip()
            if lang != "eng":
                reject_stats["non_eng"] += 1
                continue
            if URL_OR_HTML_RE.search(text):
                reject_stats["url_or_html"] += 1
                continue
            if any(ch.isdigit() for ch in text):
                reject_stats["contains_digits"] += 1
                continue
            if not CLEAN_SENT_RE.match(text):
                reject_stats["format_or_punct"] += 1
                continue
            if '"' in text or "(" in text or ")" in text or "[" in text or "]" in text or "--" in text:
                reject_stats["quotes_or_brackets"] += 1
                continue
            words = tokenize_alpha(text)
            wlen = len(words)
            if wlen < 4 or wlen > 16:
                reject_stats["length_out_of_range"] += 1
                continue
            low_words = set(words)
            if low_words & BLOCKED_PROFANITY_AND_DARK:
                reject_stats["profanity_or_sensitive"] += 1
                continue
            if low_words & ARCHAIC_WORDS:
                reject_stats["archaic"] += 1
                continue
            if low_words & BLOCKED_NAMES:
                reject_stats["proper_noun_name"] += 1
                continue
            # Also reject sentences with multiple internal capitalized words (likely obscure proper nouns)
            internal_caps = sum(1 for w in text.split()[1:] if len(w) > 1 and w[0].isupper() and w.lower() not in {"i", "i'm", "i'll", "i've", "i'd", "monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday", "english"})
            if internal_caps >= 1:
                reject_stats["internal_proper_noun"] += 1
                continue

            norm = normalize_text(text)
            if norm in seen_tatoeba_norms:
                reject_stats["exact_dup_raw"] += 1
                continue
            seen_tatoeba_norms.add(norm)

            # Match NGSL-S, NGSL, NAWL headwords via official lemmatized maps
            matched_ngsls = set()
            matched_ngsl = set()
            matched_nawl = set()
            for tok in low_words:
                base = tok.split("'")[0]
                for form in (tok, base):
                    if form in map_ngsls:
                        matched_ngsls.add(map_ngsls[form])
                    if form in map_ngsl:
                        matched_ngsl.add(map_ngsl[form])
                    if form in map_nawl:
                        matched_nawl.add(map_nawl[form])

            all_matched = matched_ngsls | matched_ngsl | matched_nawl
            if not all_matched:
                reject_stats["no_target_core_word"] += 1
                continue

            # For conversational Spoken/General length preference: prefer 4-10 words; Academic: 6-16 words
            has_nawl = len(matched_nawl) > 0
            if not has_nawl and wlen > 10:
                reject_stats["spoken_general_too_long"] += 1
                continue
            if has_nawl and wlen < 6:
                reject_stats["academic_too_short"] += 1
                continue

            clean_pool += 1

            # Score sentence naturalness: ideal length center + question/statement cleanliness + core density
            target_len = 10.0 if has_nawl else 6.5
            len_score = -abs(wlen - target_len) * 0.8
            punct_bonus = 0.6 if text.endswith((".", "?")) else 0.0
            contraction_bonus = 0.5 if ("'" in text and not has_nawl) else 0.0
            density_bonus = min(len(all_matched), 5) * 0.35
            score = round(len_score + punct_bonus + contraction_bonus + density_bonus, 3)

            tok_set = set(norm.split())
            matched_tuple = tuple(sorted(all_matched))
            entry = (score, tid, text, norm, tok_set, wlen, matched_tuple)

            for hw in all_matched:
                bucket = candidates_by_word[hw]
                if len(bucket) < TOP_K:
                    bucket.append(entry)
                    if len(bucket) == TOP_K:
                        bucket.sort(key=lambda x: x[0], reverse=True)
                elif score > bucket[-1][0]:
                    bucket[-1] = entry
                    bucket.sort(key=lambda x: x[0], reverse=True)

    print(f"Tatoeba scanned: {total_tatoeba:,} | Clean candidate pool: {clean_pool:,} | Headwords with >=1 candidate: {len(candidates_by_word):,}")

    # 3. Prioritized paired extraction: NGSL-S -> NGSL (remaining) -> NAWL
    ordered_targets = []
    seen_targets = set()

    for w, meta in sorted(ngsls_stats.items(), key=lambda kv: kv[1]["rank"]):
        ordered_targets.append(("Spoken", "NGSL-S", w, meta["rank"], meta["sfi"], len(ngsls_stats)))
        seen_targets.add(w)

    for w, meta in sorted(ngsl_stats.items(), key=lambda kv: kv[1]["rank"]):
        if w not in seen_targets:
            ordered_targets.append(("General", "NGSL", w, meta["rank"], meta["sfi"], len(ngsl_stats)))
            seen_targets.add(w)

    for w, meta in sorted(nawl_stats.items(), key=lambda kv: kv[1]["rank"]):
        if w not in seen_targets:
            ordered_targets.append(("Academic", "NAWL", w, meta["rank"], meta["sfi"], len(nawl_stats)))
            seen_targets.add(w)

    accepted_items = []
    accepted_norms = []
    accepted_toks = []
    inv_index = defaultdict(list)
    used_norms_set = set()
    used_tids = set()

    dedup_rejects = Counter()
    missing_word_count = Counter()

    covered_ngsls = set()
    covered_ngsl = set()
    covered_nawl = set()

    # Track domain-segmented selected records
    domain_records = {"Spoken": [], "General": [], "Academic": []}

    for domain, list_tag, hw, rank, sfi, domain_total in ordered_targets:
        cands = candidates_by_word.get(hw, [])
        if not cands:
            missing_word_count[list_tag] += 1
            continue
        chosen = None
        for score, tid, text, norm, tok_set, wlen, matched_tuple in cands:
            if tid in used_tids or norm in used_norms_set:
                dedup_rejects["exact_already_used"] += 1
                continue
            is_dup, reason = is_fuzzy_dup(norm, tok_set, accepted_norms, accepted_toks, inv_index)
            if is_dup:
                dedup_rejects[f"fuzzy_{reason}"] += 1
                continue
            chosen = (score, tid, text, norm, tok_set, wlen, matched_tuple)
            break
        if chosen is None:
            missing_word_count[f"{list_tag}_dedup_exhausted"] += 1
            continue

        score, tid, text, norm, tok_set, wlen, matched_tuple = chosen
        idx = len(accepted_norms)
        accepted_norms.append(norm)
        accepted_toks.append(tok_set)
        used_norms_set.add(norm)
        used_tids.add(tid)
        for t in tok_set:
            inv_index[t].append(idx)

        matched_set = set(matched_tuple)
        covered_ngsls |= (matched_set & ngsls_heads)
        covered_ngsl |= (matched_set & ngsl_heads)
        covered_nawl |= (matched_set & nawl_heads)

        # Keep concise targetWords (primary headword first + up to 4 additional core words present)
        others = [w for w in matched_tuple if w != hw]
        # Prioritize NAWL > NGSL-S > NGSL for secondary target display
        others.sort(key=lambda w: (0 if w in nawl_heads else (1 if w in ngsls_heads else 2), ngsl_stats.get(w, ngsls_stats.get(w, nawl_stats.get(w, {"rank": 9999})))["rank"]))
        target_words = [hw] + others[:4]

        word_cefr = classify_cefr_word(domain, rank, domain_total)
        rec = {
            "tid": tid,
            "phrase": text,
            "domain": domain,
            "listTag": list_tag,
            "primaryWord": hw,
            "primaryRank": rank,
            "primarySfi": sfi,
            "domainTotal": domain_total,
            "targetWords": target_words,
            "wordCefr": word_cefr,
            "wordCount": wlen,
        }
        domain_records[domain].append(rec)
        accepted_items.append(rec)

    # 4. Assemble strictly 10-item lessons per domain (drop partial remainder < 10? Keep exact 10s for clean UX)
    lessons_out = []
    core_words_out = []
    lesson_num = 0
    item_id = 0
    cefr_counts = Counter()
    domain_lesson_counts = Counter()
    domain_item_counts = Counter()

    for domain in ("Spoken", "General", "Academic"):
        recs = domain_records[domain]
        # Sort within domain by primary SFI rank so frequency builds naturally
        recs.sort(key=lambda r: r["primaryRank"])
        num_full_lessons = len(recs) // 10
        for b in range(num_full_lessons):
            batch = recs[b * 10 : (b + 1) * 10]
            lesson_num += 1
            avg_frac = sum(r["primaryRank"] / max(r["domainTotal"], 1) for r in batch) / 10.0
            avg_len = sum(r["wordCount"] for r in batch) / 10.0
            level = classify_lesson_cefr(domain, avg_frac, avg_len)
            cefr_counts[level] += 10
            domain_lesson_counts[domain] += 1
            domain_item_counts[domain] += 10

            # Authentic descriptive lesson title (no fake marketing filler)
            first_ranks = f"#{batch[0]['primaryRank']}–#{batch[-1]['primaryRank']}"
            if domain == "Spoken":
                l_title = f"Spoken Core {domain_lesson_counts[domain]} ({level} · NGSL-S {first_ranks})"
                category = "Spoken Core (NGSL-S)"
            elif domain == "General":
                l_title = f"General English {domain_lesson_counts[domain]} ({level} · NGSL {first_ranks})"
                category = "General Core (NGSL)"
            else:
                l_title = f"Academic & Tech {domain_lesson_counts[domain]} ({level} · NAWL {first_ranks})"
                category = "Academic Core (NAWL)"

            for r in batch:
                item_id += 1
                source_id = f"tatoeba:{r['tid']}"
                target_str = ", ".join(r["targetWords"])
                context_str = (
                    f"{domain} English ({r['listTag']} rank #{r['primaryRank']}, SFI {r['primarySfi']:.1f}) · "
                    f"Target: {r['primaryWord']}"
                )
                dialogue_str = (
                    f"Source: {source_id} (CC BY 2.0 FR)\n"
                    f"Core words: {target_str}"
                )
                lessons_out.append({
                    "id": f"en_{item_id:04d}",
                    "packId": "pack-en-core",
                    "lessonNumber": lesson_num,
                    "lessonTitle": l_title,
                    "category": category,
                    "domain": domain,
                    "level": level,
                    "source": source_id,
                    "phrase": r["phrase"],
                    "primaryWord": r["primaryWord"],
                    "targetWords": r["targetWords"],
                    "contextSituation": context_str,
                    "stressPattern": compute_stress_pattern(r["phrase"]),
                    "consonantClusterTip": compute_phonetic_tip(r["phrase"]),
                    "exampleDialogue": dialogue_str,
                })
                core_words_out.append({
                    "word": r["primaryWord"],
                    "lessonNumber": lesson_num,
                    "list": r["listTag"],
                    "domain": domain,
                    "level": level,
                    "rank": r["primaryRank"],
                    "sfi": r["primarySfi"],
                    "sentenceId": f"en_{item_id:04d}",
                    "source": source_id,
                    "example": r["phrase"],
                })

    # Recompute exact coverage from the KEPT lessons_out sentences ONLY
    kept_ngsls = set()
    kept_ngsl = set()
    kept_nawl = set()
    kept_primary_words = set()
    for item in lessons_out:
        kept_primary_words.add(item["primaryWord"])
        toks = set(tokenize_alpha(item["phrase"]))
        for t in toks:
            base = t.split("'")[0]
            for form in (t, base):
                if form in map_ngsls:
                    kept_ngsls.add(map_ngsls[form])
                if form in map_ngsl:
                    kept_ngsl.add(map_ngsl[form])
                if form in map_nawl:
                    kept_nawl.add(map_nawl[form])

    # Write JSON assets
    chunks_path = os.path.join(args.out_dir, "en_chunks_2000.json")
    words_path = os.path.join(args.out_dir, "en_core_words.json")
    audit_path = os.path.join(args.out_dir, "corpus_audit.json")

    with open(chunks_path, "w", encoding="utf-8") as f:
        json.dump(lessons_out, f, ensure_ascii=False, separators=(",", ":"))
    with open(words_path, "w", encoding="utf-8") as f:
        json.dump(core_words_out, f, ensure_ascii=False, separators=(",", ":"))

    audit = {
        "sources": {
            "NGSL_1.2": {"url": SOURCES["NGSL_12_stats.csv"], "license": "CC BY-SA 4.0", "raw_rows": ngsl_raw, "unique_headwords": len(ngsl_heads)},
            "NGSL-S_1.2": {"url": SOURCES["NGSL-Spoken_12_stats.csv"], "license": "CC BY-SA 4.0", "raw_rows": ngsls_raw, "unique_headwords": len(ngsls_heads)},
            "NAWL_1.2": {"url": SOURCES["NAWL_12_stats.csv"], "license": "CC BY-SA 4.0", "raw_rows": nawl_raw, "unique_headwords": len(nawl_heads)},
            "Tatoeba_eng": {"url": SOURCES["eng_sentences.tsv.bz2"], "license": "CC BY 2.0 FR", "raw_rows": total_tatoeba},
        },
        "filters_rejected": dict(reject_stats),
        "dedup_rejected": dict(dedup_rejects),
        "missing_words": dict(missing_word_count),
        "kept": {
            "clean_candidate_pool": clean_pool,
            "lessons": lesson_num,
            "sentences": len(lessons_out),
            "unique_primary_words": len(kept_primary_words),
            "chunks_per_lesson": 10,
            "by_domain_lessons": dict(domain_lesson_counts),
            "by_domain_sentences": dict(domain_item_counts),
            "by_cefr_sentences": dict(cefr_counts),
        },
        "coverage": {
            "NGSL-S": {"covered": len(kept_ngsls), "total": len(ngsls_heads), "pct": round(len(kept_ngsls) / len(ngsls_heads) * 100, 2)},
            "NGSL": {"covered": len(kept_ngsl), "total": len(ngsl_heads), "pct": round(len(kept_ngsl) / len(ngsl_heads) * 100, 2)},
            "NAWL": {"covered": len(kept_nawl), "total": len(nawl_heads), "pct": round(len(kept_nawl) / len(nawl_heads) * 100, 2)},
            "UNION_ALL_3": {"covered": len(kept_ngsls | kept_ngsl | kept_nawl), "total": len(all_heads), "pct": round(len(kept_ngsls | kept_ngsl | kept_nawl) / len(all_heads) * 100, 2)},
        },
        "output_files": {
            "en_chunks_2000.json_bytes": os.path.getsize(chunks_path),
            "en_core_words.json_bytes": os.path.getsize(words_path),
        },
    }
    with open(audit_path, "w", encoding="utf-8") as f:
        json.dump(audit, f, ensure_ascii=False, indent=2)

    print("\n=== AUDIT SUMMARY ===")
    print(json.dumps(audit, indent=2))

    # Print verbatim samples from A1 Spoken, B1 General, C1 Academic
    print("\n=== VERBATIM SAMPLES ===")
    for dom, lvl in [("Spoken", "A1"), ("General", "B1"), ("Academic", "C1")]:
        print(f"\n--- {lvl} {dom} ---")
        samples = [x for x in lessons_out if x["domain"] == dom and x["level"] == lvl][:3]
        for s in samples:
            print(json.dumps(s, ensure_ascii=False))


if __name__ == "__main__":
    main()
