#!/usr/bin/env python3
"""pdf_out/zia ki 114 surah PDFs Hugging Face par upload karo (app wahan se fetch karti hai).

Ek dafa:
    pip install huggingface_hub
    Token banao: https://huggingface.co/settings/tokens  ->  "Create new token"  ->  type: Write

Chalao (project folder mein):
    python tools/upload_tafsir_pdfs.py

Token poocha jayega (screen par nazar nahi aata, kahin save nahi hota). Upload ruk jaye to dobara
chalayein: jo files pehle se wahan hain woh dobara nahi jaati.

App mein link: app/src/main/java/com/example/data/local/TafsirPdfStore.kt -> ZIA.baseUrl
    https://huggingface.co/datasets/Usama-Ayoub/zia-ul-quran-pdf/resolve/main/
"""
import getpass
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
REPO = "Usama-Ayoub/zia-ul-quran-pdf"
FOLDER = ROOT / "pdf_out" / "zia"

try:
    from huggingface_hub import HfApi
except ImportError:
    sys.exit("Pehle install karein:  pip install huggingface_hub")

pdfs = sorted(FOLDER.glob("zia_*.pdf"))
if len(pdfs) != 114:
    sys.exit(f"{FOLDER} mein 114 PDFs honi chahiyein, {len(pdfs)} mili. Pehle: python tools/split_pdf_by_surah.py")

import os
import re

# Token: from the HF_TOKEN environment variable if set, otherwise typed/pasted (hidden).
token = os.environ.get("HF_TOKEN", "").strip()
if not token:
    print("Token paste karein: PowerShell mein RIGHT-CLICK se paste karein (Ctrl+V yahan kaam nahi karta).")
    token = getpass.getpass("Hugging Face WRITE token paste karein (Enter): ")
# A paste can bring invisible characters along (e.g. Ctrl+V as a raw ^V): keep only token characters
token = re.sub(r"[^A-Za-z0-9_]", "", token)
if not token:
    sys.exit("Token nahi mila. Dobara chalayein aur RIGHT-CLICK se paste karein.")
if not token.startswith("hf_") or len(token) < 30:
    sys.exit(
        f"Yeh Hugging Face token nahi lagta (hf_ se shuru aur ~37 huroof hona chahiye; mila: {len(token)} huroof).\n"
        "Dobara chalayein aur token RIGHT-CLICK se paste karein."
    )
api = HfApi(token=token)
try:
    user = api.whoami()["name"]
except Exception as e:
    sys.exit(
        "Hugging Face ne token qabool nahi kiya.\n"
        "  - Token type 'Write' hona chahiye (Read nahi)\n"
        "  - Token delete to nahi hua? https://huggingface.co/settings/tokens par dekhein\n"
        f"(tafseel: {e.__class__.__name__})"
    )
print(f"Login: {user}")
repo = REPO if user == REPO.split("/")[0] else f"{user}/zia-ul-quran-pdf"
api.create_repo(repo, repo_type="dataset", exist_ok=True, private=False)
print(f"Upload ho raha hai -> https://huggingface.co/datasets/{repo}  (~273 MB, internet ke hisaab se 5-30 minute)")
api.upload_folder(
    repo_id=repo,
    repo_type="dataset",
    folder_path=str(FOLDER),
    allow_patterns=["zia_*.pdf", "zia_index.json"],
    commit_message="Zia-ul-Quran: 114 surah-wise PDFs",
)
# Madinah Mushaf PDF (15 MB): the app no longer carries it and downloads it from here (fast),
# falling back to archive.org. Local copy: pdf_out/mushaf/ (MushafPdfStore.kt checks its SHA-256).
MUSHAF = ROOT / "pdf_out" / "mushaf" / "quran_mushaf_full_v1.pdf"
if MUSHAF.is_file():
    existing = set(api.list_repo_files(repo, repo_type="dataset"))
    if "mushaf/quran_mushaf_full_v1.pdf" not in existing:
        print("Mushaf PDF upload ho rahi hai (~15 MB) ...")
        api.upload_file(
            path_or_fileobj=str(MUSHAF),
            path_in_repo="mushaf/quran_mushaf_full_v1.pdf",
            repo_id=repo,
            repo_type="dataset",
            commit_message="Madinah Mushaf PDF (620 pages) for the app",
        )
else:
    print(f"(Mushaf PDF {MUSHAF} par nahi mili, woh skip)")
# The app downloads without logging in, so the dataset must be public. create_repo(exist_ok=True)
# does not change a dataset that already existed as private (e.g. one made earlier on the website).
api.update_repo_settings(repo, repo_type="dataset", private=False)
pdf_files = [f for f in api.list_repo_files(repo, repo_type="dataset") if f.endswith(".pdf")]
print(f"\nHugging Face par {len(pdf_files)} PDFs hain (114 honi chahiyein) — dataset PUBLIC hai.")
print("\nMukammal! Check karein:")
print(f"  https://huggingface.co/datasets/{repo}/resolve/main/zia_001.pdf")
if repo != REPO:
    print(f"\n!! Aap ka username '{user}' hai. TafsirPdfStore.kt mein baseUrl ko yeh karein:")
    print(f"   https://huggingface.co/datasets/{repo}/resolve/main/")
