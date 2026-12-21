import os
import json
import requests
from google import genai

# Ambil environment variables dari GitHub Actions
GITHUB_TOKEN = os.environ["GITHUB_TOKEN"]
GEMINI_API_KEY = os.environ["GEMINI_API_KEY"]
REPO = os.environ["GITHUB_REPOSITORY"]
ISSUE_NUMBER = os.environ["ISSUE_NUMBER"]
CONTENT_TEXT = os.environ["CONTENT_TEXT"]

client = genai.Client(api_key=GEMINI_API_KEY)

def analyze_content(text: str) -> dict:
    prompt = f"""
    Kamu adalah moderator repositori GitHub. Analisis teks berikut untuk mendeteksi:
    - spam (promosi liar, link mencurigakan, teks acak)
    - toxic (penghinaan, ujaran kebencian, kata kasar)
    - aman (diskusi teknis normal, laporan bug, pertanyaan)

    Teks: \"\"\"{text}\"\"\"

    Balas HANYA dalam format JSON valid seperti ini:
    {{"status": "aman" | "spam" | "toxic", "alasan": "penjelasan singkat dalam bahasa Indonesia"}}
    """
    response = client.models.generate_content(
        model="gemini-2.5-flash",
        contents=prompt,
    )
    # Bersihkan jika AI membungkus output dengan markdown ```json
    raw = response.text.strip().removeprefix("```json").removesuffix("```").strip()
    return json.loads(raw)

def take_action(result: dict):
    status = result.get("status", "aman")
    alasan = result.get("alasan", "")
    if status == "aman":
        print("Konten aman. Tidak ada tindakan yang diperlukan.")
        return

    headers = {
        "Authorization": f"Bearer {GITHUB_TOKEN}",
        "Accept": "application/vnd.github+json",
    }

    # 1. Tambahkan label ke issue/PR
    label_url = f"[https://api.github.com/repos/](https://api.github.com/repos/){REPO}/issues/{ISSUE_NUMBER}/labels"
    requests.post(label_url, headers=headers, json={"labels": [f"flagged-{status}"]})

    # 2. Kirim komentar peringatan
    comment_url = f"[https://api.github.com/repos/](https://api.github.com/repos/){REPO}/issues/{ISSUE_NUMBER}/comments"
    pesan = f"⚠️ **Moderasi Otomatis AI**\n\nKonten ini ditandai sebagai **{status}**.\n*Alasan:* {alasan}\n\nMohon jaga diskusi tetap konstruktif dan sesuai aturan repositori."
    requests.post(comment_url, headers=headers, json={"body": pesan})

if __name__ == "__main__":
    hasil = analyze_content(CONTENT_TEXT)
    print("Hasil analisis:", hasil)
    take_action(hasil)
