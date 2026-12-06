const $=s=>document.querySelector(s);
const safeJSON=(key,fallback)=>{try{const value=localStorage.getItem(key);return value?JSON.parse(value):fallback}catch(error){console.warn("HAMSI storage read error:",key,error);return fallback}};
const promptEl=$("#prompt"),messagesEl=$("#messages"),welcome=$("#welcome"),editorPanel=$("#editorPanel"),codeEl=$("#code");
let mode="chat",lang=localStorage.getItem("hamsi_language")||"en",
history=safeJSON("hamsi_history",[]),
projects=safeJSON("hamsi_projects",[]),
apiBase=localStorage.getItem("hamsi_api")||"https://hamsi-ai-backend.onrender.com";
let activeProject=safeJSON("hamsi_active_project",null),
files=activeProject?.files||{"index.html":"<!doctype html><html><head><meta charset='utf-8'><title>HAMSI project</title></head><body><h1>Hello HAMSI AI</h1></body></html>"},
activeFile=activeProject?.activeFile||"index.html",autosaveTimer;

const T={
en:{
tagline:"Code · Create · Innovate",nav_chat:"AI Chat",nav_code:"Code Generator",nav_website:"Website Builder",nav_app:"Android App Builder",nav_editor:"Code Editor",nav_fix:"Error Fixer",nav_voice:"Voice AI",nav_agent:"AI Agent",nav_media:"Image / Video Studio",nav_research:"Research Browser",
projects:"Projects & Files",storage:"Storage & Backup",history:"Chat History",security:"Security Center",settings:"Settings",subtitle:"Your AI coding partner",online:"● Online UI",new_chat:"New chat",
eyebrow:"YOUR CREATIVE AI PARTNER",welcome_title:'Build anything with <span>HAMSI AI</span>',welcome_desc:"Describe your idea. Get help with code, websites and apps.",
quick_website:"Create a website",quick_app:"Build an Android app",quick_learn:"Learn coding",quick_fix:"Fix an error",
workspace_title:"Multi-file coding workspace",new_file:"＋ New file",save_project:"Save project",export_file:"Export file",preview_html:"▶ Preview HTML",autosave:"Auto-save on this device",
code_placeholder:"Paste or write code here...",preview_hint:"HTML/CSS/JavaScript preview runs in a browser sandbox. Python, Node and Android builds require a separately configured secure execution service.",
ask_placeholder:"Ask HAMSI AI anything...",voice_input:"Voice input",send:"Send",disclaimer:"HAMSI AI can make mistakes. Review generated code before using it.",
thinking:"HAMSI AI is thinking…",connection:"Connection error: ",settings_title:"Settings",backend_url:"Backend API URL",save_server:"Save server URL",api_hint:"Keep the API key in backend/.env only. Never put it in frontend code.",
saved:"Server URL saved.",new_filename:"New file name, e.g. styles.css",file_exists:"File already exists.",project_name:"Project name?",saved_local:"Project saved on this device. Cloud sync is not configured yet.",
no_projects:"No saved projects yet.",upload_files:"Upload files",export_backup:"Export backup JSON",invalid_backup:"Invalid backup file.",backup_restored:"Backup restored.",
local_storage:"Local storage usage",stored_browser:"stored in this browser on this device.",autosave_active:"Active project auto-saves locally.",cloud_storage:"Cloud storage",not_connected:"Not connected. Cloud capacity is not provisioned.",
storage_hint:"Real cloud sync needs user accounts, database, object storage, hosting and quota controls. Clearing browser data may erase local projects.",
api_keys:"API keys",api_security:"Keep GEMINI_API_KEY in backend/.env only. Never expose it in frontend code.",code_execution:"Code execution",execution_info:"Only HTML preview is enabled in a sandboxed iframe. Python, Node and Android builds are not enabled.",
production:"Production checklist",production_info:"HTTPS · authentication · access controls · encrypted storage · rate limits · backups · audit logs.",
voice_title:"🎙 Voice AI",voice_desc:"Browser voice recognition and spoken replies. Browser/device support is required.",listen:"Start voice input",speak:"Speak latest AI reply",stop:"Stop",voice_unsupported:"Speech recognition is not supported in this browser.",voice_converted:"Voice converted to text. Press Send.",listening:"Listening…",voice_error:"Voice error: ",
agent_title:"✧ AI Agent",agent_desc:"Send a task to Gemini for a step-by-step plan. It does not independently control your device or external apps.",agent_placeholder:"Describe the task...",plan:"Plan with AI",
media_title:"▧ Image & Video Studio",media_desc:"Upload and preview local media. AI generation requires a connected image/video provider and is not active yet.",media_placeholder:"Describe your image or video prompt...",upload_preview:"Upload / preview media",copy_prompt:"Copy prompt",
research_title:"⌕ Research Browser",research_desc:"Opens a web search. Automated source retrieval and citation need a configured search integration.",research_placeholder:"Search the web...",search:"Search",
no_response:"No response",check_backend:"Check the Backend API URL in Settings and make sure GEMINI_API_KEY is configured in backend/.env.",
you:"You",assistant:"HAMSI AI",close:"Close",import_files:"Upload files",export_backup:"Export backup",restore_backup:"Import backup"
},
ta:{
tagline:"குறியீடு · உருவாக்கு · புதுமை",nav_chat:"AI உரையாடல்",nav_code:"கோடு உருவாக்கி",nav_website:"வலைத்தளம் உருவாக்கி",nav_app:"Android செயலி உருவாக்கி",nav_editor:"கோடு திருத்தி",nav_fix:"பிழை திருத்தி",nav_voice:"குரல் AI",nav_agent:"AI முகவர்",nav_media:"படம் / வீடியோ ஸ்டுடியோ",nav_research:"ஆராய்ச்சி உலாவி",
projects:"திட்டங்கள் மற்றும் கோப்புகள்",storage:"சேமிப்பு மற்றும் காப்புப்பிரதி",history:"உரையாடல் வரலாறு",security:"பாதுகாப்பு மையம்",settings:"அமைப்புகள்",subtitle:"உங்கள் AI நிரலாக்க உதவியாளர்",online:"● இணைய UI",new_chat:"புதிய உரையாடல்",
eyebrow:"உங்கள் படைப்பாற்றல் AI துணை",welcome_title:'HAMSI AI மூலம் எதையும் உருவாக்குங்கள்',welcome_desc:"உங்கள் யோசனையைச் சொல்லுங்கள். கோடு, வலைத்தளம், செயலி உருவாக்க உதவி பெறுங்கள்.",
quick_website:"வலைத்தளம் உருவாக்கு",quick_app:"Android செயலி உருவாக்கு",quick_learn:"நிரலாக்கம் கற்க",quick_fix:"பிழையைச் சரிசெய்",
workspace_title:"பல கோப்புகள் கொண்ட நிரலாக்கப் பணியிடம்",new_file:"＋ புதிய கோப்பு",save_project:"திட்டத்தைச் சேமி",export_file:"கோப்பை ஏற்றுமதி செய்",preview_html:"▶ HTML முன்னோட்டம்",autosave:"இந்தச் சாதனத்தில் தானாகச் சேமிக்கப்படும்",
code_placeholder:"குறியீட்டை இங்கே எழுதவும் அல்லது ஒட்டவும்...",preview_hint:"HTML/CSS/JavaScript முன்னோட்டம் பாதுகாப்பான உலாவி பகுதியில் இயங்கும். Python, Node மற்றும் Android உருவாக்கத்திற்கு தனி பாதுகாப்பான சேவை தேவை.",
ask_placeholder:"HAMSI AI-யிடம் எதையும் கேளுங்கள்...",voice_input:"குரல் உள்ளீடு",send:"அனுப்பு",disclaimer:"HAMSI AI சில நேரங்களில் தவறாக பதிலளிக்கலாம். உருவாக்கிய குறியீட்டைப் பயன்படுத்தும் முன் சரிபார்க்கவும்.",
thinking:"HAMSI AI யோசிக்கிறது…",connection:"இணைப்பு பிழை: ",settings_title:"அமைப்புகள்",backend_url:"Backend API முகவரி",save_server:"சேவையக முகவரியைச் சேமி",api_hint:"API key-ஐ backend/.env கோப்பில் மட்டும் வைக்கவும். frontend கோப்பில் வைக்க வேண்டாம்.",
saved:"சேவையக முகவரி சேமிக்கப்பட்டது.",new_filename:"புதிய கோப்பின் பெயர், உதா: styles.css",file_exists:"இந்தக் கோப்பு ஏற்கனவே உள்ளது.",project_name:"திட்டத்தின் பெயர்?",saved_local:"இந்தச் சாதனத்தில் திட்டம் சேமிக்கப்பட்டது. Cloud sync இன்னும் இணைக்கப்படவில்லை.",
no_projects:"சேமித்த திட்டங்கள் இல்லை.",upload_files:"கோப்புகளைப் பதிவேற்று",export_backup:"காப்புப்பிரதி JSON ஏற்றுமதி",invalid_backup:"தவறான காப்புப்பிரதி கோப்பு.",backup_restored:"காப்புப்பிரதி மீட்டமைக்கப்பட்டது.",
local_storage:"உள்ளூர் சேமிப்பு பயன்பாடு",stored_browser:"இந்தச் சாதனத்தின் உலாவியில் சேமிக்கப்பட்டுள்ளது.",autosave_active:"செயலில் உள்ள திட்டம் தானாகச் சேமிக்கப்படுகிறது.",cloud_storage:"Cloud சேமிப்பு",not_connected:"இணைக்கப்படவில்லை. Cloud சேமிப்பு இன்னும் அமைக்கப்படவில்லை.",
storage_hint:"Cloud sync-க்கு பயனர் கணக்குகள், தரவுத்தளம், கோப்பு சேமிப்பு, hosting மற்றும் quota கட்டுப்பாடுகள் தேவை. உலாவி தரவை அழித்தால் உள்ளூர் திட்டங்கள் நீங்கலாம்.",
api_keys:"API விசைகள்",api_security:"GEMINI_API_KEY-ஐ backend/.env கோப்பில் மட்டும் வைக்கவும். frontend-ல் வெளிப்படுத்த வேண்டாம்.",code_execution:"குறியீடு இயக்கம்",execution_info:"பாதுகாப்பான iframe-ல் HTML முன்னோட்டம் மட்டும் இயக்கப்படுகிறது. Python, Node, Android build இன்னும் இயக்கப்படவில்லை.",
production:"வெளியீட்டுக்கு முன் பாதுகாப்பு பட்டியல்",production_info:"HTTPS · உள்நுழைவு · அணுகல் கட்டுப்பாடு · குறியாக்கம் · பயன்பாட்டு வரம்பு · காப்புப்பிரதி · பதிவுகள்.",
voice_title:"🎙 குரல் AI",voice_desc:"உலாவி குரல் அறிதல் மற்றும் குரல் பதில்கள். உலாவி/சாதன ஆதரவு தேவை.",listen:"குரல் உள்ளீட்டைத் தொடங்கு",speak:"கடைசி AI பதிலைக் கேள்",stop:"நிறுத்து",voice_unsupported:"இந்த உலாவியில் குரல் அறிதல் ஆதரிக்கப்படவில்லை.",voice_converted:"குரல் உரையாக மாற்றப்பட்டது. அனுப்பு பொத்தானை அழுத்தவும்.",listening:"கேட்கிறேன்…",voice_error:"குரல் பிழை: ",
agent_title:"✧ AI முகவர்",agent_desc:"படிப்படியான திட்டத்திற்காக Gemini-க்கு பணியை அனுப்புங்கள். இது உங்கள் சாதனம் அல்லது வெளிப்புற செயலிகளைத் தனியாகக் கட்டுப்படுத்தாது.",agent_placeholder:"செய்ய வேண்டிய பணியை விவரிக்கவும்...",plan:"AI மூலம் திட்டமிடு",
media_title:"▧ படம் மற்றும் வீடியோ ஸ்டுடியோ",media_desc:"உங்கள் சாதனத்திலுள்ள படங்கள் மற்றும் வீடியோக்களைப் பதிவேற்றி முன்னோட்டம் பார்க்கலாம். AI உருவாக்கத்திற்கு தனி சேவை இணைப்பு தேவை.",media_placeholder:"படம் அல்லது வீடியோ எப்படி இருக்க வேண்டும் என்று எழுதவும்...",upload_preview:"பதிவேற்று / முன்னோட்டம்",copy_prompt:"விளக்கத்தை நகலெடு",
research_title:"⌕ ஆராய்ச்சி உலாவி",research_desc:"இணையத் தேடலைத் திறக்கும். தானியங்கி ஆதாரத் தேடல் மற்றும் மேற்கோள்களுக்கு தனி இணைப்பு தேவை.",research_placeholder:"இணையத்தில் தேடவும்...",search:"தேடு",
no_response:"பதில் இல்லை",check_backend:"அமைப்புகளில் Backend API முகவரியைச் சரிபார்த்து backend/.env-ல் GEMINI_API_KEY உள்ளதா எனப் பார்க்கவும்.",
you:"நீங்கள்",assistant:"HAMSI AI",close:"மூடு",import_files:"கோப்புகளைப் பதிவேற்று",export_backup:"காப்புப்பிரதியை ஏற்றுமதி செய்",restore_backup:"காப்புப்பிரதியை இறக்கு"
}};
const t=k=>(T[lang]&&T[lang][k])||T.en[k]||k;
const labels={chat:"nav_chat",code:"nav_code",website:"nav_website",app:"nav_app",editor:"nav_editor",fix:"nav_fix",voice:"nav_voice",agent:"nav_agent",media:"nav_media",research:"nav_research"};
function applyLanguage(){
 document.documentElement.lang=lang;
 document.querySelectorAll("[data-i18n]").forEach(el=>{const k=el.dataset.i18n;el.innerHTML=t(k)});
 document.querySelectorAll("[data-i18n-placeholder]").forEach(el=>el.placeholder=t(el.dataset.i18nPlaceholder));
 document.querySelectorAll("[data-i18n-title]").forEach(el=>el.title=t(el.dataset.i18nTitle));
 $("#languageSelect").value=lang;
 $("#pageTitle").textContent=t(labels[mode]||"nav_chat");
 promptEl.placeholder=mode==="agent"?(lang==="ta"?"HAMSI AI முகவரிக்கு பணியை எழுதுங்கள்...":"Describe a task for HAMSI AI Agent..."):t("ask_placeholder");
 if(["voice","agent","media","research"].includes(mode))renderFeature(mode);
}
$("#languageSelect").addEventListener("change",e=>{lang=e.target.value;localStorage.setItem("hamsi_language",lang);applyLanguage()});
function setMode(m){mode=m;$("#pageTitle").textContent=t(labels[m]||"nav_chat");document.querySelectorAll(".nav[data-mode]").forEach(b=>b.classList.toggle("active",b.dataset.mode===m));editorPanel.classList.toggle("show",m==="editor");$("#featurePanel").hidden=!["voice","agent","media","research"].includes(m);welcome.style.display=history.length===0&&m==="chat"?"block":"none";$("#sidebar").classList.remove("open");promptEl.placeholder=m==="agent"?(lang==="ta"?"HAMSI AI முகவரிக்கு பணியை எழுதுங்கள்...":"Describe a task for HAMSI AI Agent..."):t("ask_placeholder");if(m==="editor")renderFileSelect();if(["voice","agent","media","research"].includes(m))renderFeature(m)}
document.querySelectorAll("[data-mode]").forEach(b=>b.onclick=()=>setMode(b.dataset.mode));
$("#menuBtn").onclick=()=>$("#sidebar").classList.toggle("open");
function addMsg(role,text){const d=document.createElement("div");d.className="msg "+role;d.textContent=text;messagesEl.append(d);messagesEl.scrollIntoView({block:"end",behavior:"smooth"});return d}
function saveHistory(){localStorage.setItem("hamsi_history",JSON.stringify(history.slice(-80)))}
function persistProject(){activeProject={name:activeProject?.name||"My HAMSI project",files,activeFile,updatedAt:new Date().toISOString()};localStorage.setItem("hamsi_active_project",JSON.stringify(activeProject));$("#saveState").textContent=(lang==="ta"?"✓ இந்தச் சாதனத்தில் சேமிக்கப்பட்டது · ":"✓ Auto-saved locally · ")+new Date().toLocaleTimeString()}
function scheduleSave(){clearTimeout(autosaveTimer);$("#saveState").textContent=lang==="ta"?"சேமிக்கிறது…":"Saving…";autosaveTimer=setTimeout(persistProject,400)}
function renderFileSelect(){const s=$("#fileSelect");if(!s)return;s.innerHTML="";Object.keys(files).sort().forEach(n=>{const o=document.createElement("option");o.value=n;o.textContent=n;s.append(o)});if(!files[activeFile])activeFile=Object.keys(files)[0]||"index.html";s.value=activeFile;codeEl.value=files[activeFile]||""}
$("#fileSelect").onchange=()=>{files[activeFile]=codeEl.value;activeFile=$("#fileSelect").value;codeEl.value=files[activeFile]||"";scheduleSave()};
codeEl.addEventListener("input",()=>{files[activeFile]=codeEl.value;scheduleSave()});
$("#newFile").onclick=()=>{const n=prompt(t("new_filename"));if(!n)return;if(files[n])return alert(t("file_exists"));files[n]="";activeFile=n;renderFileSelect();scheduleSave()};
async function send(text){
  text=String(text||"").trim();
  if(!text)return;
  welcome.style.display="none";
  addMsg("user",text);
  history.push({role:"user",content:text});
  saveHistory();
  promptEl.value="";
  const wait=addMsg("ai",t("thinking"));
  const modePrompt={
    code:lang==="ta"?"முழுமையாக இயங்கும் குறியீட்டை கோப்பு பெயர்கள் மற்றும் அமைக்கும் வழிமுறைகளுடன் உருவாக்கு: ":"Generate complete working code with filenames and setup instructions: ",
    website:lang==="ta"?"மொபைலுக்கு ஏற்ற வலைத்தளத்தை உருவாக்கி, கோப்புகளைத் தனித்தனியாகக் கொடு: ":"Build a responsive website and return complete files separated by filenames: ",
    app:lang==="ta"?"Android Studio project-ஐ திட்டமிட்டு கோப்புகள் மற்றும் build படிகளை விளக்கு. உண்மையில் APK உருவாக்கப்படாவிட்டால் உருவாக்கியதாகக் கூற வேண்டாம்: ":"Plan an Android Studio project. List files and build steps. Do not claim an APK is built unless it is: ",
    fix:lang==="ta"?"இந்தப் பிழையை விளக்கி சரிசெய்த முழுக் குறியீட்டைக் கொடு: ":"Explain and fix this error with corrected complete code: ",
    agent:lang==="ta"?"HAMSI AI முகவராகச் செயல்படு. படிப்படியான திட்டம் கொடுத்து, இந்த உரையாடலில் செய்யக்கூடியதை முடி. அனுமதி அல்லது வெளிப்புற சேவை தேவைப்படும் படிகளைக் குறிப்பிடு: ":"Act as HAMSI AI Agent. Make an ordered plan and complete what is possible in this chat. Identify steps needing my approval or external services: "
  };
  const msgs=history.slice(-30).map(x=>({...x}));
  if(modePrompt[mode]&&msgs.length)msgs[msgs.length-1].content=modePrompt[mode]+text;
  const base=String(apiBase||"").trim().replace(/\/+$/,"");
  if(!/^https?:\/\/[^ ]+$/i.test(base)){
    wait.textContent=lang==="ta"?"Settings-ல் சரியான Backend URL கொடு.":"Enter a valid Backend URL in Settings.";
    return;
  }
  const controller=new AbortController();
  const timeout=setTimeout(()=>controller.abort(),45000);
  try{
    const response=await fetch(base+"/api/chat",{
      method:"POST",
      headers:{"Content-Type":"application/json","Accept":"application/json"},
      body:JSON.stringify({messages:msgs,mode}),
      signal:controller.signal
    });
    const raw=await response.text();
    let data={};
    try{data=raw?JSON.parse(raw):{}}catch(parseError){
      throw new Error("Backend returned an invalid response. Check that /api/chat returns JSON.");
    }
    if(!response.ok){
      const detail=typeof data.detail==="string"?data.detail:
        typeof data.error==="string"?data.error:"HTTP "+response.status;
      throw new Error(detail);
    }
    const answer=typeof data.answer==="string"?data.answer:
      typeof data.reply==="string"?data.reply:"";
    if(!answer)throw new Error("The backend response did not contain an answer.");
    wait.textContent=answer;
    history.push({role:"assistant",content:answer});
    saveHistory();
    const match=answer.match(/```(?:html)?\s*([\s\S]*?)```/i);
    if(match&&["website","code"].includes(mode)){
      files["index.html"]=match[1];
      activeFile="index.html";
      setMode("editor");
      renderFileSelect();
      scheduleSave();
    }
  }catch(error){
    const message=error.name==="AbortError"?
      (lang==="ta"?"Backend பதில் வர 45 வினாடிகளுக்கு மேல் ஆனது.":"The backend request timed out after 45 seconds."):
      error.message==="Failed to fetch"?
      (lang==="ta"?"Backend-ஐ இணைக்க முடியவில்லை. Render சேவை இயங்குகிறதா, Backend URL சரியா என்று சரிபார்.":"Could not reach the backend. Check that the Render service is running and the Backend URL is correct."):
      error.message;
    wait.textContent=t("connection")+message+"\n\n"+t("check_backend");
  }finally{
    clearTimeout(timeout);
  }
}
$("#send").onclick=()=>send(promptEl.value);promptEl.addEventListener("keydown",e=>{if(e.key==="Enter"&&!e.shiftKey){e.preventDefault();send(promptEl.value)}});
document.querySelectorAll("[data-prompt]").forEach(b=>b.onclick=()=>{promptEl.value=lang==="ta"?(b.dataset.promptTa||b.dataset.promptEn):(b.dataset.promptEn||b.dataset.prompt);promptEl.focus()});
$("#newChat").onclick=()=>{history=[];messagesEl.innerHTML="";saveHistory();welcome.style.display="block"};
$("#runCode").onclick=()=>{let html=files["index.html"]??codeEl.value;const css=Object.entries(files).filter(([n])=>n.toLowerCase().endsWith(".css")).map(([,v])=>v).join("\n");const js=Object.entries(files).filter(([n])=>n.toLowerCase().endsWith(".js")&&n!=="app.js").map(([,v])=>v).join("\n");if(css){const style=`<style>\n${css.replace(/<\/style/gi,"<\\/style")}\n</style>`;html=html.includes("</head>")?html.replace("</head>",style+"</head>"):style+html}if(js){const script=`<script>\n${js.replace(/<\/script/gi,"<\\/script")}\n</script>`;html=html.includes("</body>")?html.replace("</body>",script+"</body>"):html+script}$("#preview").srcdoc=html};
function download(content,name,type){const a=document.createElement("a"),u=URL.createObjectURL(new Blob([content],{type}));a.href=u;a.download=name;a.click();setTimeout(()=>URL.revokeObjectURL(u),1000)}
$("#downloadCode").onclick=()=>download(codeEl.value,activeFile,"text/plain");
$("#saveCode").onclick=()=>{const n=prompt(t("project_name"),activeProject?.name||"My HAMSI project");if(!n)return;activeProject={name:n,files,activeFile,updatedAt:new Date().toISOString()};projects=projects.filter(p=>p.name!==n);projects.push(activeProject);localStorage.setItem("hamsi_projects",JSON.stringify(projects));persistProject();alert(t("saved_local"))};
function modal(title,html){$("#modalTitle").textContent=title;$("#modalBody").innerHTML=html;$("#modal").showModal()}
$("#closeModal").onclick=()=>$("#modal").close();
function esc(s){return String(s).replace(/[&<>"']/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]))}
$("#settingsBtn").onclick=()=>{modal(t("settings_title"),`<label>${t("backend_url")}</label><input id="apiInput" value="${esc(apiBase)}" placeholder="https://your-backend.example.com"><button id="saveApi">${t("save_server")}</button><p class="hint">${t("api_hint")}</p>`);$("#saveApi").onclick=()=>{apiBase=$("#apiInput").value.trim().replace(/\/$/,"");localStorage.setItem("hamsi_api",apiBase);$("#modal").close();alert(t("saved"))}};
$("#projectsBtn").onclick=()=>{modal(t("projects"),`<div class="modalActions"><button id="importFiles">${t("upload_files")}</button><button id="backupAll">${t("export_backup")}</button></div>`+(projects.length?projects.map((p,i)=>`<div class="projectItem" data-project="${i}"><b>${esc(p.name)}</b><p>${Object.keys(p.files||{}).map(esc).join(" · ")}</p></div>`).join(""):`<p>${t("no_projects")}</p>`));document.querySelectorAll("[data-project]").forEach(e=>e.onclick=()=>{activeProject=projects[+e.dataset.project];files=activeProject.files||{};activeFile=activeProject.activeFile||Object.keys(files)[0];persistProject();$("#modal").close();setMode("editor")});$("#importFiles").onclick=uploadFiles;$("#backupAll").onclick=()=>download(JSON.stringify({projects,activeProject,history},null,2),"hamsi-backup.json","application/json")};
$("#historyBtn").onclick=()=>modal(t("history"),history.length?history.map(m=>`<div class="projectItem"><b>${m.role==="user"?t("you"):t("assistant")}</b><p>${esc(m.content.slice(0,220))}</p></div>`).join(""):`<p>${lang==="ta"?"உரையாடல் வரலாறு இல்லை.":"No history yet."}</p>`);
$("#storageBtn").onclick=()=>{const kb=(new Blob([JSON.stringify({projects,activeProject})]).size/1024).toFixed(1);modal(t("storage"),`<div class="projectItem"><b>${t("local_storage")}</b><p>${kb} KB ${t("stored_browser")}</p></div><div class="projectItem"><b>${lang==="ta"?"தானியங்கு சேமிப்பு":"Auto-save"}</b><p>${t("autosave_active")}</p></div><div class="projectItem"><b>${t("cloud_storage")}</b><p>${t("not_connected")}</p></div><button id="backupBtn">${t("export_backup")}</button><button id="restoreBtn">${t("restore_backup")}</button><p class="hint">${t("storage_hint")}</p>`);$("#backupBtn").onclick=()=>download(JSON.stringify({projects,activeProject,history},null,2),"hamsi-backup.json","application/json");$("#restoreBtn").onclick=uploadBackup};
$("#securityBtn").onclick=()=>modal(t("security"),`<div class="projectItem"><b>${t("api_keys")}</b><p>${t("api_security")}</p></div><div class="projectItem"><b>${t("code_execution")}</b><p>${t("execution_info")}</p></div><div class="projectItem"><b>${t("production")}</b><p>${t("production_info")}</p></div>`);
function uploadFiles(){const i=document.createElement("input");i.type="file";i.multiple=true;i.onchange=async()=>{for(const f of i.files){if(/\.(html|css|js|json|txt|md|py|java|kt|xml)$/i.test(f.name))files[f.name]=await f.text()}activeFile=i.files[0]?.name||activeFile;persistProject();renderFileSelect();$("#modal").close();setMode("editor")};i.click()}
function uploadBackup(){const i=document.createElement("input");i.type="file";i.accept=".json,application/json";i.onchange=async()=>{try{const d=JSON.parse(await i.files[0].text());projects=d.projects||projects;activeProject=d.activeProject||activeProject;history=d.history||history;localStorage.setItem("hamsi_projects",JSON.stringify(projects));saveHistory();if(activeProject){files=activeProject.files||{};activeFile=activeProject.activeFile||Object.keys(files)[0];persistProject()}$("#modal").close();alert(t("backup_restored"))}catch(e){alert(t("invalid_backup"))}};i.click()}
function renderFeature(m){const p=$("#featurePanel"),views={
voice:`<h2>${t("voice_title")}</h2><p>${t("voice_desc")}</p><button id="listen" class="primary">${t("listen")}</button> <button id="speak">${t("speak")}</button> <button id="stopVoice">${t("stop")}</button><p id="voiceStatus" class="hint"></p>`,
agent:`<h2>${t("agent_title")}</h2><p>${t("agent_desc")}</p><textarea id="agentTask" placeholder="${t("agent_placeholder")}"></textarea><button id="agentGo" class="primary">${t("plan")}</button>`,
media:`<h2>${t("media_title")}</h2><p>${t("media_desc")}</p><textarea id="mediaPrompt" placeholder="${t("media_placeholder")}"></textarea><button id="mediaUpload">${t("upload_preview")}</button><button id="copyPrompt">${t("copy_prompt")}</button><div id="mediaPreview"></div>`,
research:`<h2>${t("research_title")}</h2><p>${t("research_desc")}</p><input id="researchQuery" placeholder="${t("research_placeholder")}"><button id="researchGo" class="primary">${t("search")}</button>`};
p.innerHTML=views[m];p.hidden=false;
if(m==="voice"){$("#listen").onclick=()=>{const SR=window.SpeechRecognition||window.webkitSpeechRecognition;if(!SR){$("#voiceStatus").textContent=t("voice_unsupported");return}const r=new SR();r.lang=lang==="ta"?"ta-IN":"en-US";r.onresult=e=>{promptEl.value=e.results[0][0].transcript;$("#voiceStatus").textContent=t("voice_converted")};r.onerror=e=>$("#voiceStatus").textContent=t("voice_error")+e.error;r.start();$("#voiceStatus").textContent=t("listening")};$("#speak").onclick=()=>{const last=[...history].reverse().find(x=>x.role==="assistant");if(last&&window.speechSynthesis){speechSynthesis.cancel();const u=new SpeechSynthesisUtterance(last.content);u.lang=lang==="ta"?"ta-IN":"en-US";speechSynthesis.speak(u)}};$("#stopVoice").onclick=()=>window.speechSynthesis?.cancel()}
if(m==="agent")$("#agentGo").onclick=()=>{const task=$("#agentTask").value.trim();if(task){setMode("chat");send(task)}};
if(m==="media"){$("#mediaUpload").onclick=()=>{const i=document.createElement("input");i.type="file";i.accept="image/*,video/*";i.onchange=()=>{const f=i.files[0];if(!f)return;const u=URL.createObjectURL(f);$("#mediaPreview").innerHTML=f.type.startsWith("image/")?`<img alt="Uploaded preview" style="max-width:100%;max-height:280px" src="${u}">`:`<video controls style="max-width:100%;max-height:280px" src="${u}"></video>`};i.click()};$("#copyPrompt").onclick=()=>navigator.clipboard?.writeText($("#mediaPrompt").value)}
if(m==="research")$("#researchGo").onclick=()=>{const q=$("#researchQuery").value.trim();if(q)window.open("https://www.google.com/search?q="+encodeURIComponent(q),"_blank","noopener")}}
$("#micBtn").onclick=()=>{setMode("voice");$("#listen")?.click()};
if("serviceWorker"in navigator)navigator.serviceWorker.register("sw.js").catch(()=>{});
if(history.length){welcome.style.display="none";history.slice(-30).forEach(m=>addMsg(m.role==="user"?"user":"ai",m.content))}
renderFileSelect();applyLanguage();
