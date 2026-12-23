# Open Data Attribution & Licenses — Languesy

Languesy ships 100% offline with English learning sentences and core vocabulary curated solely from open-licensed datasets. No proprietary wordlists or copyrighted materials were scraped or included.

## 1. Tatoeba Project — English Sentences
- **Dataset:** `eng_sentences.tsv.bz2` (2,043,615 raw rows scanned; 3,770 deduplicated sentences included in `app/src/main/assets/packs/en_chunks_2000.json`)
- **Source:** https://downloads.tatoeba.org/exports/per_language/eng/eng_sentences.tsv.bz2
- **Website:** https://tatoeba.org/
- **License:** Creative Commons Attribution 2.0 France (**CC BY 2.0 FR**)
- **Attribution:** Every included sentence retains its original Tatoeba sentence identifier in the `source` field (format: `tatoeba:<id>`).

## 2. New General Service List (NGSL) Project
Created by Dr. Charles Browne, Dr. Brent Culligan, and Joseph Phillips.
- **Website:** https://www.newgeneralservicelist.com/
- **License:** Creative Commons Attribution-ShareAlike 4.0 International (**CC BY-SA 4.0**)
- **Citation (APA):** Browne, C., Culligan, B., & Phillips, J. (2013–2023). *The New General Service List Project*. Retrieved from https://www.newgeneralservicelist.com.

Included open wordlists (all version 1.2):
1. **NGSL 1.2 (New General Service List)** — 2,809 core general English headwords
   - Source: https://www.newgeneralservicelist.com/new-general-service-list
   - Coverage in Languesy v4: **2,808 / 2,809 (99.96%)**
2. **NGSL-S 1.2 (New General Service List – Spoken)** — 721 core spoken English headwords
   - Source: https://www.newgeneralservicelist.com/ngsl-spoken
   - Coverage in Languesy v4: **721 / 721 (100.00%)**
3. **NAWL 1.2 (New Academic Word List)** — 957 core academic English headwords
   - Source: https://www.newgeneralservicelist.com/new-academic-word-list
   - Coverage in Languesy v4: **941 / 957 (98.33%)**

## Reproducibility
The full filtering, lemmatized coverage matching, deduplication, and CEFR-classification pipeline is included at:
- `tools/build_languesy_corpus.py`
- Audit snapshot: `app/src/main/assets/packs/corpus_audit.json`
- Core words index: `app/src/main/assets/packs/en_core_words.json`

## ShareAlike Notice
Adaptations of the NGSL, NGSL-S, and NAWL wordlists (`en_core_words.json` and derived wordlist metadata in `en_chunks_2000.json`) are made available under the same **CC BY-SA 4.0** license.
