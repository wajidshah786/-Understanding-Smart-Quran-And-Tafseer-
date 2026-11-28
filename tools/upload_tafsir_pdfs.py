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

token = getpass.getpass("Hugging Face WRITE token paste karein (Enter): ").strip()
if not token:
    sys.exit("Token nahi diya.")
api = HfApi(token=token)
user = api.whoami()["name"]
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
print("\nMukammal! Check karein:")
print(f"  https://huggingface.co/datasets/{repo}/resolve/main/zia_001.pdf")
if repo != REPO:
    print(f"\n!! Aap ka username '{user}' hai. TafsirPdfStore.kt mein baseUrl ko yeh karein:")
    print(f"   https://huggingface.co/datasets/{repo}/resolve/main/")
