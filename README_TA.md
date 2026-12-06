# HAMSI AI Android — Self-Modify Edition

## இந்த build என்ன செய்கிறது?
- தற்போதைய HAMSI AI Chat-ஐ வைத்திருக்கிறது.
- Self Modify mode-ல் Android Storage Access Framework மூலம் நீ தேர்ந்தெடுக்கும் Project Folder-ஐ அணுகுகிறது.
- தேர்ந்தெடுத்த folder-ல் உள்ள ஆதரிக்கப்படும் source files-ஐ மட்டும் படிக்கிறது.
- Backend `/api/chat`-க்கு code context அனுப்பி AI-யிடம் JSON மாற்றங்களைப் பெறுகிறது.
- மாற்றங்களை Preview செய்து, உன் explicit approval பிறகே கோப்புகளை எழுதுகிறது.
- எழுதுவதற்கு முன் `.hamsi-backups/<timestamp>/`-ல் originals-ஐ backup செய்கிறது.

## Android Studio-ல் எங்கே paste செய்வது?
1. ZIP-ஐ Extract செய்.
2. Android Studio-ல் Extract ஆன `android` folder-ஐ Open செய்.
3. `app/src/main/java/com/hamsi/ai/MainActivity.kt` திறந்து முழு உள்ளடக்கத்தையும் இந்த ZIP-இன் `MainActivity.kt` உள்ளடக்கத்தால் replace செய்.
4. `app/build.gradle.kts`-ல் DocumentFile dependency சேர்க்கப்பட்டிருக்கும்; இந்த ZIP-இன் file-ஐப் பயன்படுத்தவும்.
5. Gradle Sync செய்து Build > Build APK(s) செய்.
6. `app/build/outputs/apk/debug/app-debug.apk` install செய்து சோதிக்கவும்.

## முக்கிய பாதுகாப்பு / வரம்புகள்
- இந்த app தேர்ந்தெடுத்த Project Folder-ஐ மட்டுமே மாற்றும்; தானாக APK-யின் சொந்த installed code-ஐ மாற்றாது.
- .env, .git, build, .gradle, node_modules, hidden files, APK/AAB files ஆகியவை படிக்க/மாற்றப்படுவதில்லை.
- அதிகபட்சம் 35 source files மற்றும் மொத்தம் 220,000 எழுத்துகள் மட்டும் AI-க்கு அனுப்பப்படும்.
- AI பதில்கள் எப்போதும் சரியாக இருக்காது. Preview-ஐ சரிபார்த்து, தேவையானால் Git backup வைத்திருக்கவும்.
- AI response JSON-ஆக இல்லாவிட்டால் Save செய்யாது.
- இந்த app backend-ல் ஏற்கெனவே உள்ள `POST /api/chat` endpoint-ஐ மட்டுமே பயன்படுத்துகிறது. API key app-க்குள் சேர்க்கப்படவில்லை.
- Android Studio build / device test இங்கு இயக்கப்படவில்லை; எனவே install செய்வதற்கு முன் compile செய்து சோதிக்கவும்.
