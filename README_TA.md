# HAMSI AI — Gemini Free Tier Starter

இந்த பதிப்பில் பழைய Anthropic backend-க்கு பதிலாக Google Gemini API பயன்படுத்தப்படுகிறது.

## முக்கியம்
- API key browser/frontend-ல் போடாதீர்கள்.
- `backend/.env` file-ல் மட்டும் வையுங்கள்.
- Gemini API Free Tier-க்கு model மற்றும் usage limits உண்டு; unlimited அல்ல.
- Screenshot-ல் ஏற்கனவே key பகுதி தெரிந்திருந்தால், Google AI Studio-வில் அந்த key-ஐ revoke/delete செய்து புதிய key உருவாக்குவது பாதுகாப்பானது.
- இந்த starter HTML/CSS/JS preview மட்டும் browser sandbox-ல் காட்டும். Python/Node/Android code-ஐ server-ல் இயக்காது.
- Projects/chat history இந்த ஆரம்ப பதிப்பில் அந்த browser/device-ன் localStorage-ல் சேமிக்கப்படும்.

## Computer-ல் setup
Python 3.10+ தேவை.

Terminal:
```bash
cd backend
python -m venv .venv
```
Windows:
```bash
.venv\Scripts\activate
```
Mac/Linux:
```bash
source .venv/bin/activate
```
பிறகு:
```bash
pip install -r requirements.txt
```

`backend/.env.example`-ஐ copy செய்து அதே folder-ல் `.env` என்று பெயர் மாற்றவும்.
அதில்:
```env
GEMINI_API_KEY=உங்கள்_புதிய_API_KEY
GEMINI_MODEL=gemini-2.5-flash
```
பிறகு backend folder-ல்:
```bash
uvicorn main:app --host 0.0.0.0 --port 8000
```

மற்றொரு terminal:
```bash
cd frontend
python -m http.server 5500
```
Browser:
`http://localhost:5500`

Frontend-ல் Settings → Backend API URL பகுதியில் `http://localhost:8000` இருக்க வேண்டும்.

## Android mobile-ல்
இந்த project-ஐ மொபைலில் மட்டும் unzip செய்தால் Python backend run ஆகாது. Backend-ஐ Python support உள்ள hosting service-ல் deploy செய்து HTTPS URL பெற வேண்டும். அந்த URL-ஐ HAMSI AI Settings-ல் உள்ள Backend API URL-ல் சேர்க்க வேண்டும். Frontend-ஐ HTTPS static hosting-ல் deploy செய்யலாம்; பிறகு Chrome → menu → Install app.

API key-ஐ frontend code-ல் ஒருபோதும் வைக்க வேண்டாம்.


## HAMSI AI Future Feature Update

இந்த update-ல் Gemini Starter-ன் backend மற்றும் API-key பாதுகாப்பு அமைப்பை வைத்துக்கொண்டு frontend-ல் கீழ்கண்ட வசதிகள் சேர்க்கப்பட்டுள்ளன:

- Voice AI: browser Speech Recognition மற்றும் Speech Synthesis ஆதரவு இருந்தால் குரல் உள்ளீடு/வெளியீடு.
- AI Agent: Gemini-யிடம் task plan உருவாக்கக் கேட்கும்; தானாக device/app control செய்யாது.
- Multi-file Code Editor: file உருவாக்குதல், file மாற்றுதல், HTML preview.
- Local Storage: active project auto-save, project save/load, file import.
- Backup: JSON backup export மற்றும் import.
- Image/Video Studio: உள்ளூர் media upload மற்றும் preview; generation provider இன்னும் இணைக்கப்படவில்லை.
- Research Browser: web search tab திறக்கும்; automated research/search API இணைக்கப்படவில்லை.
- Security Center: API key, code execution மற்றும் production deployment குறிப்புகள்.

### இன்னும் இணைக்கப்படாத எதிர்கால சேவைகள்
Cloud account மற்றும் multi-device sync, உண்மையான cloud/object storage quota, hosted image/video generation, Android APK build, Python/Node code execution, multi-model routing, autonomous computer control ஆகியவற்றுக்கு தனி backend/provider integrations, authentication, hosting மற்றும் பாதுகாப்பு சோதனை தேவை. இவை இந்த ZIP-ல் live-ஆக செயல்படுவதாகக் கூறப்படவில்லை.

### முக்கிய பாதுகாப்பு
`GEMINI_API_KEY`-ஐ `backend/.env`-ல் மட்டும் வைக்கவும். Frontend-ல் key சேர்க்க வேண்டாம். ஏற்கெனவே பகிரப்பட்ட key இருந்தால் அதை revoke செய்து புதிய key உருவாக்கவும்.
