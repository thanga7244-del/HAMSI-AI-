# HAMSI AI Android — Complete Project

## இதில் உள்ளவை
- HAMSI AI Chat
- Code / Website / Android App உதவி modes
- Project folder தேர்வு செய்து source files ஆய்வு செய்யும் Self Modify mode
- AI மாற்றங்களை முதலில் Preview காட்டும்
- பயனர் Approve செய்த பிறகே கோப்புகளை மாற்றும்
- மாற்றத்திற்கு முன் `.hamsi-backups/` folder-ல் backup
- GitHub Actions மூலம் Debug APK build மற்றும் Artifact upload

## GitHub-ல் சரியாக வைக்க வேண்டிய அமைப்பு

Repository-யின் `main` branch-ல் கீழே உள்ள structure இருக்க வேண்டும்:

```text
HAMSI-AI/
├── .github/
│   └── workflows/
│       └── build-apk.yml
└── android/
    ├── settings.gradle.kts
    ├── build.gradle.kts
    ├── gradle.properties
    └── app/
        ├── build.gradle.kts
        └── src/main/
            ├── AndroidManifest.xml
            └── java/com/hamsi/ai/MainActivity.kt
```

ZIP-ஐ Extract செய்து, ZIP-க்குள் உள்ள `.github` மற்றும் `android` folders-ஐ repository root-க்கு upload/replace செய்யவும். `android` folder-ஐ இன்னொரு `android` folder-க்குள் போடாதீர்கள்.

## APK பெறுவது
1. GitHub repository → Actions.
2. `Build HAMSI AI APK` workflow தேர்வு செய்யவும்.
3. `Run workflow` அழுத்தவும்.
4. Build பச்சை check ஆகும் வரை காத்திருக்கவும்.
5. வெற்றியான run-ஐத் திறந்து கீழே `Artifacts` பகுதியில் `HAMSI-AI-debug-APK` download செய்யவும்.
6. ZIP-ஐ extract செய்து `app-debug.apk` install செய்யவும்.

## Backend
App, `https://hamsi-ai-backend.onrender.com/api/chat` endpoint-ஐ பயன்படுத்துகிறது. Backend Live என்று காட்டுவது மட்டும் endpoint சரியாக பதிலளிக்கிறது என்பதற்கான உறுதி அல்ல. API key-ஐ Android code அல்லது GitHub repository-ல் சேர்க்க வேண்டாம்; backend environment variables-ல் மட்டும் வைத்திருக்கவும்.

## Self Modify பாதுகாப்பு
- App-ல் பயனர் தேர்வு செய்த folder-ஐ மட்டுமே வாசிக்கும்/மாற்றும்.
- `.env`, `.git`, hidden folders, build outputs, node_modules, APK/AAB மற்றும் key/secret பெயருள்ள files தவிர்க்கப்படும்.
- மாற்றங்களைச் சேமிப்பதற்கு முன் Preview மற்றும் பயனர் Approval தேவை.
- Backup உருவாக்கப்படும். இருந்தாலும் முக்கிய project-க்கு Git commit/backup வைத்திருக்கவும்.

## முக்கிய குறிப்பு
இது முழு source project ZIP. இச்சூழலில் Android SDK கொண்டு APK compile செய்து device-test செய்யப்படவில்லை. GitHub Actions build-ஐ இயக்கி, ஏதேனும் புதிய error வந்தால் அதன் முதல் `FAILURE`/`What went wrong` பகுதியை அனுப்பவும்.
