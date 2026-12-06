
/* HAMSI AI - Updated app.js
 * API keys must stay in backend/.env
 */
"use strict";

const $ = (selector, root = document) => root.querySelector(selector);
const $$ = (selector, root = document) => [...root.querySelectorAll(selector)];

const STORE = {
  language: "hamsi_language",
  api: "hamsi_api",
  history: "hamsi_history",
  projects: "hamsi_projects",
  active: "hamsi_active_project"
};

const DEFAULT_API = "https://hamsi-ai-backend.onrender.com";

const DEFAULT_HTML = `<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>HAMSI Project</title>
</head>
<body>
<h1>Hello HAMSI AI</h1>
</body>
</html>`;

function readJSON(key, fallback) {
  try {
    const raw = localStorage.getItem(key);
    return raw === null ? fallback : JSON.parse(raw);
  } catch (error) {
    console.warn("Could not read saved data:", error);
    return fallback;
  }
}

function storeJSON(key, value) {
  try {
    localStorage.setItem(key, JSON.stringify(value));
    return true;
  } catch (error) {
    console.error("Could not save data:", error);
    return false;
  }
}

function escapeHTML(value) {
  return String(value ?? "").replace(/[&<>"']/g, c => ({
    "&": "&amp;",
    "<": "&lt;",
    ">": "&gt;",
    '"': "&quot;",
    "'": "&#39;"
  })[c]);
}

function notify(message) {
  window.alert(message);
}

const T = {
  en: {
    nav_chat: "AI Chat",
    nav_code: "Code Generator",
    nav_website: "Website Builder",
    nav_app: "Android App Builder",
    nav_editor: "Code Editor",
    nav_fix: "Error Fixer",
    nav_voice: "Voice AI",
    nav_agent: "AI Agent",
    nav_media: "Image / Video Studio",
    nav_research: "Research Browser",
    projects: "Projects & Files",
    storage: "Storage & Backup",
    history: "Chat History",
    security: "Security Center",
    settings_title: "Settings",
    new_chat: "New chat",
    ask_placeholder: "Ask HAMSI AI anything...",
    thinking: "HAMSI AI is thinking...",
    connection: "Connection error: ",
    enter_api: "Enter a valid backend URL.",
    check_backend: "Check the Backend API URL and make sure the backend is running.",
    no_response: "No response",
    cancelled: "Request cancelled.",
    saved_local: "Project saved on this device.",
    save_failed: "Save failed. Browser storage may be full.",
    new_filename: "Enter a new filename:",
    file_exists: "File already exists.",
    project_name: "Project name?",
    backend_url: "Backend API URL",
    save_server: "Save server URL",
    saved: "Server URL saved.",
    api_hint: "Keep API keys in backend/.env only.",
    no_projects: "No saved projects yet.",
    upload_files: "Upload files",
    export_backup: "Export backup JSON",
    invalid_backup: "Invalid backup file.",
    backup_restored: "Backup restored.",
    you: "You",
    assistant: "HAMSI AI",
    voice_unsupported: "Speech recognition is not supported.",
    voice_converted: "Voice converted to text. Press Send.",
    listening: "Listening...",
    voice_error: "Voice error: ",
    listen: "Start voice input",
    speak: "Speak latest AI reply",
    stop: "Stop",
    agent_placeholder: "Describe the task...",
    plan: "Plan with AI",
    media_placeholder: "Describe your image or video...",
    upload_preview: "Upload / preview media",
    copy_prompt: "Copy prompt",
    research_placeholder: "Search the web...",
    search: "Search",
    restore_backup: "Import backup",
    local_storage: "Local storage usage",
    cloud_storage: "Cloud storage",
    not_connected: "Cloud storage is not connected.",
    stored_browser: "stored in this browser.",
    autosave_active: "Active project auto-saves locally.",
    storage_hint: "Cloud sync needs a database and file storage service.",
    api_keys: "API keys",
    api_security: "Never expose API keys in frontend code.",
    code_execution: "Code execution",
    execution_info: "Only HTML preview is enabled.",
    production: "Production checklist",
    production_info: "HTTPS, authentication, access controls and backups.",
    close: "Close"
  },

  ta: {
    nav_chat: "AI உரையாடல்",
    nav_code: "கோடு உருவாக்கி",
    nav_website: "வலைத்தளம் உருவாக்கி",
    nav_app: "Android செயலி உருவாக்கி",
    nav_editor: "கோடு திருத்தி",
    nav_fix: "பிழை திருத்தி",
    nav_voice: "குரல் AI",
    nav_agent: "AI முகவர்",
    nav_media: "படம் / வீடியோ ஸ்டுடியோ",
    nav_research: "ஆராய்ச்சி உலாவி",
    projects: "திட்டங்கள் மற்றும் கோப்புகள்",
    storage: "சேமிப்பு மற்றும் காப்புப்பிரதி",
    history: "உரையாடல் வரலாறு",
    security: "பாதுகாப்பு மையம்",
    settings_title: "அமைப்புகள்",
    new_chat: "புதிய உரையாடல்",
    ask_placeholder: "HAMSI AI-யிடம் கேளுங்கள்...",
    thinking: "HAMSI AI யோசிக்கிறது...",
    connection: "இணைப்பு பிழை: ",
    enter_api: "சரியான Backend முகவரியை உள்ளிடவும்.",
    check_backend: "Backend முகவரியையும் சேவையகத்தையும் சரிபார்க்கவும்.",
    no_response: "பதில் இல்லை",
    cancelled: "கோரிக்கை நிறுத்தப்பட்டது.",
    saved_local: "திட்டம் இந்தச் சாதனத்தில் சேமிக்கப்பட்டது.",
    save_failed: "சேமிக்க முடியவில்லை.",
    new_filename: "புதிய கோப்பின் பெயரை உள்ளிடவும்:",
    file_exists: "இந்தக் கோப்பு ஏற்கனவே உள்ளது.",
    project_name: "திட்டத்தின் பெயர்?",
    backend_url: "Backend API முகவரி",
    save_server: "முகவரியைச் சேமி",
    saved: "சேவையக முகவரி சேமிக்கப்பட்டது.",
    api_hint: "API key-ஐ backend/.env கோப்பில் மட்டும் வைக்கவும்.",
    no_projects: "சேமித்த திட்டங்கள் இல்லை.",
    upload_files: "கோப்புகளைப் பதிவேற்று",
    export_backup: "காப்புப்பிரதி ஏற்றுமதி",
    invalid_backup: "தவறான காப்புப்பிரதி கோப்பு.",
    backup_restored: "காப்புப்பிரதி மீட்டமைக்கப்பட்டது.",
    you: "நீங்கள்",
    assistant: "HAMSI AI",
    voice_unsupported: "இந்த உலாவியில் குரல் வசதி இல்லை.",
    voice_converted: "குரல் உரையாக மாற்றப்பட்டது. அனுப்பவும்.",
    listening: "கேட்கிறேன்...",
    voice_error: "குரல் பிழை: ",
    listen: "குரல் உள்ளீட்டைத் தொடங்கு",
    speak: "AI பதிலைக் கேள்",
    stop: "நிறுத்து",
    agent_placeholder: "செய்ய வேண்டிய பணியை எழுதவும்...",
    plan: "AI மூலம் திட்டமிடு",
    media_placeholder: "படம் அல்லது வீடியோவை விவரிக்கவும்...",
    upload_preview: "பதிவேற்று / முன்னோட்டம்",
    copy_prompt: "நகலெடு",
    research_placeholder: "இணையத்தில் தேடவும்...",
    search: "தேடு",
    restore_backup: "காப்புப்பிரதியை இறக்கு",
    local_storage: "உள்ளூர் சேமிப்பு",
    cloud_storage: "Cloud சேமிப்பு",
    not_connected: "Cloud சேமிப்பு இணைக்கப்படவில்லை.",
    stored_browser: "இந்த உலாவியில் சேமிக்கப்பட்டுள்ளது.",
    autosave_active: "திட்டம் தானாகச் சேமிக்கப்படுகிறது.",
    storage_hint: "Cloud sync-க்கு தரவுத்தளமும் கோப்பு சேமிப்பு சேவையும் தேவை.",
    api_keys: "API விசைகள்",
    api_security: "API விசைகளை frontend-ல் வைக்க வேண்டாம்.",
    code_execution: "குறியீடு இயக்கம்",
    execution_info: "HTML முன்னோட்டம் மட்டும் இயங்குகிறது.",
    production: "வெளியீட்டுக்கு முன் பாதுகாப்பு",
    production_info: "HTTPS, உள்நுழைவு, அணுகல் கட்டுப்பாடு மற்றும் காப்புப்பிரதி.",
    close: "மூடு"
  }
};
