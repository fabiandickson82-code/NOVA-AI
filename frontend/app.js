const pageContent = document.getElementById('pageContent');
const crumb = document.getElementById('crumb');
const toast = document.getElementById('toast');
const navItems = [...document.querySelectorAll('.nav-item')];
const sidebar = document.getElementById('sidebar');
let toastTimer;
let pendingConversationId=null;
let activeConversationId=null;
function closeNavigationDrawer(){
  sidebar.classList.remove('open');
  document.getElementById('sidebarBackdrop')?.classList.remove('visible');
  document.getElementById('mobileMenu')?.setAttribute('aria-expanded','false');
}
async function loadSidebarHistory(){
  const panel=document.getElementById('sidebarConversationList');
  if(!panel||!authToken())return;
  panel.textContent='Loading conversations…';
  try{
    const data=await apiRequest('/api/v1/conversations');
    panel.replaceChildren();
    if(!data.conversations.length){
      const empty=document.createElement('small');
      empty.className='history-empty';empty.textContent='Your saved conversations will appear here.';
      panel.appendChild(empty);return;
    }
    data.conversations.forEach(item=>{
      const button=document.createElement('button');
      button.type='button';button.className='history-item';button.textContent=item.title||'Untitled conversation';
      button.title=item.title||'Untitled conversation';
      button.classList.toggle('active',item.id===activeConversationId);
      button.addEventListener('click',()=>{
        pendingConversationId=item.id;activeConversationId=item.id;
        closeNavigationDrawer();
        showView('chat');
      });
      panel.appendChild(button);
    });
  }catch(error){panel.textContent='Chat history unavailable: '+error.message;}
}
const views = {
  home: {title:'Overview'},
  chat: {title:'AI Chat'},
  images: {title:'Image Studio'},
  workbench: {title:'Workbench'},
  documents: {title:'Documents'},
  code: {title:'Code Studio'},
  research: {title:'Research'},
  memory: {title:'Memory'},
  settings: {title:'Settings'},
  admin: {title:'Admin Center'}
};
function notify(message){toast.textContent=message;toast.classList.add('show');clearTimeout(toastTimer);toastTimer=setTimeout(()=>toast.classList.remove('show'),2600)}

const API_BASE=(window.NOVA_API_BASE||'https://nova-ai-1-fsr3.onrender.com').replace(/\/$/,'');
function authToken(){return sessionStorage.getItem('nova_access_token')||''}
async function apiRequest(path,options={}){
  const response=await fetch(API_BASE+path,{...options,headers:{'Content-Type':'application/json',...(authToken()?{Authorization:'Bearer '+authToken()}:{}),...(options.headers||{})}});
  const data=await response.json().catch(()=>({detail:'The API returned an unreadable response.'}));
  if(!response.ok)throw new Error(data.detail||'Request failed');
  return data;
}
function renderAuth(){
  navItems.forEach(item=>item.classList.remove('active'));
  crumb.textContent='Account';
  pageContent.innerHTML=`
    <section class="recent-panel" style="max-width:480px;margin:7vh auto;padding:30px">
      <div class="eyebrow"><span class="live-dot"></span> NOVA SECURE ACCESS</div>
      <h1 style="font:600 30px var(--display);margin:16px 0 7px">Welcome to <span style="color:#E45F16">NOVA.</span></h1>
      <p class="subheading" style="line-height:1.7;margin-bottom:24px">Create your personal workspace or sign in to continue.</p>
      <div style="display:flex;gap:8px;margin-bottom:18px"><button id="authLoginTab" class="hero-cta" type="button">Sign in</button><button id="authRegisterTab" class="hero-cta" type="button" style="background:#F3E7D7;box-shadow:none">Create account</button></div>
      <form id="authForm" style="display:grid;gap:12px">
        <label style="font-size:11px;color:#777166">Username or email<input id="authUsername" required minlength="3" maxlength="254" autocomplete="username" style="display:block;width:100%;margin-top:6px;padding:13px;background:#FFFCF6;border:1px solid var(--line);border-radius:8px;color:#302D28"></label>
        <label id="authEmailLabel" style="font-size:11px;color:#777166;display:none">Email address<input id="authEmail" type="email" maxlength="254" autocomplete="email" style="display:block;width:100%;margin-top:6px;padding:13px;background:#FFFCF6;border:1px solid var(--line);border-radius:8px;color:#302D28"></label>
        <label style="font-size:11px;color:#777166">Password<input id="authPassword" type="password" required minlength="10" maxlength="128" autocomplete="current-password" style="display:block;width:100%;margin-top:6px;padding:13px;background:#FFFCF6;border:1px solid var(--line);border-radius:8px;color:#302D28"></label>
        <button id="authSubmit" class="hero-cta" type="submit">Sign in ↗</button>
        <p id="authError" role="alert" style="font-size:11px;color:#ff9caa;min-height:16px"></p>
      </form>
      <p style="font-size:9px;color:#938A7B;line-height:1.6">Use a password of at least 10 characters. This early build stores the login session in this browser tab session.</p>
    </section>`;
  let mode='login';
  const loginTab=document.getElementById('authLoginTab');
  const registerTab=document.getElementById('authRegisterTab');
  const submit=document.getElementById('authSubmit');
  function setMode(next){
    mode=next;submit.textContent=mode==='login'?'Sign in ↗':'Create account ↗';
    const emailLabel=document.getElementById('authEmailLabel');emailLabel.style.display=mode==='register'?'block':'none';document.getElementById('authEmail').required=mode==='register';
    document.getElementById('authPassword').autocomplete=mode==='login'?'current-password':'new-password';
    loginTab.style.background=mode==='login'?'linear-gradient(100deg,#E45F16,#E45F16)':'#F3E7D7';
    registerTab.style.background=mode==='register'?'linear-gradient(100deg,#E45F16,#E45F16)':'#F3E7D7';
  }
  loginTab.addEventListener('click',()=>setMode('login'));
  registerTab.addEventListener('click',()=>setMode('register'));
  document.getElementById('authForm').addEventListener('submit',async event=>{
    event.preventDefault();submit.disabled=true;
    const error=document.getElementById('authError');error.textContent='';
    try{
      const result=await apiRequest('/api/v1/auth/'+mode,{method:'POST',body:JSON.stringify({username:document.getElementById('authUsername').value.trim(),email:mode==='register'?document.getElementById('authEmail').value.trim():undefined,password:document.getElementById('authPassword').value})});
      sessionStorage.setItem('nova_access_token',result.access_token);
      const identity=await apiRequest('/api/v1/auth/me');
      document.getElementById('adminNav').hidden=!identity.user.is_admin;
      await loadSidebarHistory();
      showView('chat');
    }catch(problem){error.textContent=problem.message}
    finally{submit.disabled=false}
  });
}
async function bootAuth(){
  if(!authToken()){renderAuth();return}
  try{const result=await apiRequest('/api/v1/auth/me');document.getElementById('adminNav').hidden=!result.user.is_admin;await loadSidebarHistory();}
  catch(_){sessionStorage.removeItem('nova_access_token');renderAuth();return}
}
function showView(view){
  if(!authToken()){renderAuth();return}
  const data=views[view]||views.home;
  navItems.forEach(item=>item.classList.toggle('active',item.dataset.view===view));
  crumb.textContent=data.title;
  closeNavigationDrawer();
  if(view==='home'){location.reload();return}
  const descriptions={
    chat:'A focused space for ideas, questions, and problem solving.',
    images:'Create original visuals with your configured image provider.',
    workbench:'Bring your tasks and tools together in one focused workspace.',
    documents:'Understand your files and turn information into useful answers.',
    code:'Explore code, troubleshoot problems, and shape better software.',
    research:'Explore a topic and organize the questions worth asking.',
    memory:'Your preferences and saved context will live here, under your control.',
    settings:'Manage your workspace, privacy, and connected services.',
    admin:'Manage NOVA users and monitor platform activity.'
  };
  const icons={chat:'✳',workbench:'▦',documents:'▤',code:'⌘',research:'◎',memory:'◈',settings:'⚙'};
  const artwork={chat:['https://thumb.wikimedia.org/wikipedia/commons/thumb/4/42/Honey_Badger.jpg/1280px-Honey_Badger.jpg','CONVERSATION SPACE'],images:['https://upload.wikimedia.org/wikipedia/commons/e/e0/Tanzanite.jpg','CREATIVE STUDIO'],documents:['https://upload.wikimedia.org/wikipedia/commons/e/e0/Tanzanite.jpg','YOUR KNOWLEDGE LIBRARY'],code:['https://upload.wikimedia.org/wikipedia/commons/b/b1/Saturn_-_PIA21046.jpg','BUILD BEYOND LIMITS'],research:['https://d9-wret.s3.us-west-2.amazonaws.com/assets/palladium/production/s3fs-public/thumbnails/image/A.BARTH_.15.MILKYWAY.05252019.jpg','DISCOVER WITH EVIDENCE'],memory:['https://thumb.wikimedia.org/wikipedia/commons/thumb/4/42/Honey_Badger.jpg/1280px-Honey_Badger.jpg','YOUR PERSONAL SPACE'],workbench:['https://upload.wikimedia.org/wikipedia/commons/b/b1/Saturn_-_PIA21046.jpg','ALL YOUR TOOLS, ONE WORKSPACE'],settings:['https://upload.wikimedia.org/wikipedia/commons/e/e0/Tanzanite.jpg','WORKSPACE CONTROL'],admin:['https://d9-wret.s3.us-west-2.amazonaws.com/assets/palladium/production/s3fs-public/thumbnails/image/A.BARTH_.15.MILKYWAY.05252019.jpg','PLATFORM OVERVIEW']};
  const [artUrl,artLabel]=artwork[view]||artwork.workbench;
  pageContent.innerHTML=`
    <section class="view-banner" style="--view-art:url('${artUrl}')"><div><span class="eyebrow"><i class="live-dot"></i> ${artLabel}</span><h1>${data.title}<span>.</span></h1><p>${descriptions[view]}</p></div><span class="view-banner-mark">NOVA / ${String(Object.keys(views).indexOf(view)+1).padStart(2,'0')}</span></section>
    ${view==='chat'?chatMarkup():view==='images'?imageStudioMarkup():view==='documents'?documentsMarkup():view==='code'?codeStudioMarkup():view==='research'?researchMarkup():view==='memory'?memoryMarkup():view==='workbench'?workbenchMarkup():view==='settings'?settingsMarkup():view==='admin'?adminMarkup():placeholderMarkup(view,icons[view])}
    <footer class="footer"><span>© 2026 NOVA AI</span><span>BUILT FOR WHAT'S NEXT <i>✦</i></span></footer>`;
  if(view==='chat')wireChat();
  if(view==='images')wireImageStudio();
  if(view==='documents')wireDocuments();
  if(view==='code')wireCodeStudio();
  if(view==='research')wireResearch();
  if(view==='memory')wireMemory();
  if(view==='settings')loadProviderStatus();
  if(view==='admin')loadAdminOverview();
}
function chatMarkup(){return `
  <section class="chat-workspace">
    <div class="panel-heading chat-heading">
      <div><span class="eyebrow muted">CONVERSATION SPACE</span><h3 id="conversationTitle">New conversation</h3></div>
      <button id="newConversation" class="hero-cta" type="button">＋ New chat</button>
    </div>
    <div class="chat-main">
      <div id="messages" class="chat-messages" aria-live="polite">
        <div class="chat-empty-state"><div class="empty-symbol">✳</div><b>Where should we begin?</b><p>Your conversations are saved in the menu.</p></div>
      </div>
      <div id="chatStatus" class="chat-status" role="status" aria-live="polite"></div>
      <form id="chatForm" class="chat-composer">
        <textarea id="chatInput" rows="2" maxlength="12000" placeholder="Message NOVA..." aria-label="Message NOVA"></textarea>
        <div class="chat-composer-actions">
          <div class="chat-voice-actions">
            <button id="voiceInput" class="secondary-action" type="button">🎙 Speak</button>
            <button id="speakReply" class="secondary-action" type="button">🔊 Read reply</button>
          </div>
          <button class="hero-cta send-button" type="submit">Send message ↗</button>
        </div>
      </form>
    </div>
  </section>`}
function imageStudioMarkup(){return `<section class="recent-panel" style="max-width:900px;padding:24px"><div class="eyebrow muted">NOVA CREATIVE ENGINE</div><h3 style="font:600 20px var(--display);margin:10px 0">Image Studio</h3><p class="subheading">Describe an image. A server-side image provider must be configured.</p><form id="imageForm" style="display:grid;gap:12px;margin-top:20px"><textarea id="imagePrompt" required minlength="3" maxlength="1000" rows="4" placeholder="A cinematic futuristic city at sunset..." style="width:100%;background:#FFFCF6;border:1px solid var(--line);border-radius:9px;padding:14px;color:#302D28"></textarea><div style="display:flex;gap:10px;align-items:center;flex-wrap:wrap"><select id="imageSize" style="padding:11px;background:#FFFCF6;border:1px solid var(--line);border-radius:8px;color:#302D28"><option value="1024x1024">1024 × 1024</option><option value="512x512">512 × 512</option><option value="256x256">256 × 256</option></select><button id="generateImage" class="hero-cta" type="submit">✦ Generate image</button></div></form><p id="imageStatus" role="status" style="font-size:11px;color:#777166;margin-top:14px"></p><div id="imageResult" style="margin-top:12px"></div></section>`}
async function wireImageStudio(){
  document.getElementById('imageForm').addEventListener('submit',async event=>{
    event.preventDefault();const button=document.getElementById('generateImage');const status=document.getElementById('imageStatus');const result=document.getElementById('imageResult');
    button.disabled=true;status.textContent='Generating…';result.replaceChildren();
    try{const data=await apiRequest('/api/v1/images/generations',{method:'POST',body:JSON.stringify({prompt:document.getElementById('imagePrompt').value.trim(),size:document.getElementById('imageSize').value})});
      const image=document.createElement('img');image.alt='Image generated by NOVA';image.src='data:'+data.media_type+';base64,'+data.image_base64;image.style.cssText='display:block;width:100%;max-width:720px;height:auto;border-radius:12px;border:1px solid var(--line)';result.appendChild(image);status.textContent='Generated with '+data.model+'.'
    }catch(error){status.textContent=error.message}finally{button.disabled=false}
  });
}

function workbenchMarkup(){return `<div class="capability-grid" style="grid-template-columns:repeat(2,minmax(0,1fr));max-width:720px">${[['documents','▤','Document workspace','Review and understand files.'],['code','⌘','Code workspace','Plan and review software.'],['research','◎','Research workspace','Explore topics and sources.'],['chat','✳','AI conversation','Think through your next idea.']].map(x=>`<button class="cap-card" data-view="${x[0]}"><span class="cap-icon">${x[1]}</span><span class="cap-arrow">↗</span><b>${x[2]}</b><small>${x[3]}</small><span class="cap-line"></span></button>`).join('')}</div>`}
function settingsMarkup(){return `
  <section class="recent-panel" style="max-width:760px;padding:24px">
    <div class="eyebrow muted">AI ENGINE CONNECTION</div>
    <h3 style="font:600 18px var(--display);margin:10px 0">Provider status</h3>
    <p class="subheading" style="line-height:1.7">NOVA checks its server-side AI connection. Secret keys are never displayed here.</p>
    <div id="providerStatus" style="margin-top:20px;padding:18px;border:1px solid rgba(174,180,220,.14);border-radius:10px;background:#F3F0E9">
      <span class="live-dot"></span> Checking connection…
    </div>
    <p style="font-size:10px;color:#938A7B;line-height:1.7;margin-top:14px">To connect a model, configure NOVA_AI_BASE_URL, NOVA_AI_API_KEY and NOVA_AI_MODEL in the backend .env file, then restart the API.</p>
    <button id="refreshProviderStatus" class="hero-cta" type="button" style="margin-top:12px">↻ Check again</button>
  </section>`}
async function loadProviderStatus(){
  const panel=document.getElementById('providerStatus');
  const refresh=document.getElementById('refreshProviderStatus');
  if(!panel)return;
  panel.textContent='Checking provider configuration…';
  try{
    const status=await apiRequest('/api/v1/system/provider-status');
    panel.replaceChildren();
    const heading=document.createElement('strong');
    heading.textContent=status.configured?'AI provider configured':'AI provider not connected';
    heading.style.cssText='display:block;margin-bottom:8px;color:'+(status.configured?'#83e6c5':'#E45F16');
    const detail=document.createElement('p');
    detail.textContent=status.configured?'Provider: '+status.provider+' · Model: '+status.model:status.message;
    detail.style.cssText='margin:0;color:#777166;font-size:11px;line-height:1.7';
    panel.append(heading,detail);
  }catch(error){panel.textContent='Could not check provider: '+error.message}
  refresh?.addEventListener('click',loadProviderStatus,{once:true});
}
function adminMarkup(){return `
  <section class="recent-panel" style="padding:24px;max-width:1000px">
    <div class="eyebrow muted">OWNER CONTROL PANEL</div>
    <h3 style="font:600 20px var(--display);margin:10px 0">Platform overview</h3>
    <p class="subheading">Live account and activity totals from the NOVA database.</p>
    <div id="adminMetrics" class="capability-grid" style="grid-template-columns:repeat(auto-fit,minmax(145px,1fr));margin:22px 0">
      <div class="cap-card">Loading metrics…</div>
    </div>
    <div class="panel-heading" style="margin-top:26px"><div><span class="eyebrow muted">USAGE & COST CONTROL</span><h3>AI consumption ledger</h3></div></div>
    <div id="adminUsage" style="margin:12px 0 24px">Loading usage records…</div>
    <div class="panel-heading"><div><span class="eyebrow muted">MODEL PRICING</span><h3>Token rates · TSh per 1M tokens</h3></div></div>
    <form id="modelPricingForm" style="display:grid;grid-template-columns:1.2fr 1fr 1fr auto;gap:8px;margin:12px 0">
      <input id="pricingModelId" required maxlength="160" placeholder="Exact model ID" style="min-width:0;padding:10px;background:#FFFCF6;border:1px solid var(--line);border-radius:8px;color:#302D28">
      <input id="pricingInputRate" required type="number" min="0" step="any" placeholder="Input / 1M" style="min-width:0;padding:10px;background:#FFFCF6;border:1px solid var(--line);border-radius:8px;color:#302D28">
      <input id="pricingOutputRate" required type="number" min="0" step="any" placeholder="Output / 1M" style="min-width:0;padding:10px;background:#FFFCF6;border:1px solid var(--line);border-radius:8px;color:#302D28">
      <button class="hero-cta" type="submit">Save rates</button>
    </form>
    <div id="adminPricing" style="overflow:auto;margin:8px 0 24px">Loading model rates…</div>
    <div class="panel-heading" style="margin-top:28px"><div><span class="eyebrow muted">SUBSCRIPTION CONTROL</span><h3>Plans & memberships</h3></div></div>
    <form id="subscriptionPlanForm" style="display:grid;grid-template-columns:1fr 1.3fr 1fr 1fr auto;gap:8px;margin:12px 0">
      <input id="planName" required maxlength="80" placeholder="Plan name" style="min-width:0;padding:10px;background:#FFFCF6;border:1px solid var(--line);border-radius:8px;color:#302D28">
      <input id="planDescription" maxlength="500" placeholder="Description" style="min-width:0;padding:10px;background:#FFFCF6;border:1px solid var(--line);border-radius:8px;color:#302D28">
      <input id="planPrice" type="number" min="0" step="any" placeholder="Price TSh (blank = unset)" style="min-width:0;padding:10px;background:#FFFCF6;border:1px solid var(--line);border-radius:8px;color:#302D28">
      <select id="planPeriod" style="min-width:0;padding:10px;background:#FFFCF6;border:1px solid var(--line);border-radius:8px;color:#302D28"><option value="monthly">Monthly</option><option value="yearly">Yearly</option><option value="one_time">One-time</option></select>
      <button class="hero-cta" type="submit">＋ Add plan</button>
    </form>
    <div id="adminPlans" style="margin:10px 0 18px">Loading plans…</div>
    <form id="assignSubscriptionForm" style="display:grid;grid-template-columns:1fr 1fr auto;gap:8px;margin:12px 0">
      <select id="subscriptionUser" required style="min-width:0;padding:10px;background:#FFFCF6;border:1px solid var(--line);border-radius:8px;color:#302D28"><option value="">Select user</option></select>
      <select id="subscriptionPlan" required style="min-width:0;padding:10px;background:#FFFCF6;border:1px solid var(--line);border-radius:8px;color:#302D28"><option value="">Select plan</option></select>
      <button class="hero-cta" type="submit">＋ Assign & activate</button>
    </form>
    <div id="adminSubscriptions" style="overflow:auto;margin:10px 0 24px">Loading memberships…</div>
    <div class="panel-heading"><div><span class="eyebrow muted">USER MANAGEMENT</span><h3>Latest registered users</h3></div><button id="refreshAdmin" class="hero-cta" type="button">↻ Refresh</button></div>
    <div id="adminUsers" style="overflow:auto;margin-top:12px">Loading users…</div>
    <div class="panel-heading" style="margin-top:28px"><div><span class="eyebrow muted">AI ENGINE</span><h3>Model management</h3></div></div>
    <form id="modelForm" style="display:grid;grid-template-columns:1fr 1fr auto;gap:9px;margin:14px 0">
      <input id="modelName" required maxlength="80" placeholder="Display name (e.g. Llama Local)" style="min-width:0;padding:11px;background:#FFFCF6;border:1px solid var(--line);border-radius:8px;color:#302D28">
      <input id="modelId" required maxlength="160" placeholder="Model ID (e.g. llama3.2)" style="min-width:0;padding:11px;background:#FFFCF6;border:1px solid var(--line);border-radius:8px;color:#302D28">
      <button class="hero-cta" type="submit">＋ Add model</button>
    </form>
    <p style="font-size:10px;color:#938A7B;line-height:1.6">Register model identifiers supported by the server-side provider. API keys and endpoint addresses remain in backend environment settings.</p>
    <div id="adminModels" style="overflow:auto;margin-top:12px">Loading models…</div>
    <div class="panel-heading" style="margin-top:28px"><div><span class="eyebrow muted">SECURITY HISTORY</span><h3>Administrator audit log</h3></div></div>
    <div id="adminAudit" style="overflow:auto;margin-top:12px">Loading audit history…</div>
    <p style="font-size:10px;color:#938A7B;margin-top:16px">Account status changes are recorded for administrator review. Payment gateway integration and automatic token-limit enforcement are still pending.</p>
  </section>`}
async function loadAdminOverview(){
  const metrics=document.getElementById('adminMetrics'),users=document.getElementById('adminUsers');
  if(!metrics||!users)return;
  try{
    const data=await apiRequest('/api/v1/admin/overview');
    metrics.replaceChildren();
    [['Users',data.metrics.users],['Conversations',data.metrics.conversations],['Messages',data.metrics.messages],['Sessions',data.metrics.sessions]].forEach(([label,value])=>{
      const card=document.createElement('div');card.className='cap-card';
      const name=document.createElement('small');name.textContent=label;
      const count=document.createElement('b');count.textContent=String(value);count.style.cssText='display:block;font:600 26px var(--display);margin-top:12px;color:#E45F16';
      card.append(name,count);metrics.append(card);
    });
    users.replaceChildren();
    await loadAdminUsage();
    await loadAdminPricing();
    await loadAdminSubscriptions();
    const table=document.createElement('table');table.style.cssText='width:100%;border-collapse:collapse;font-size:11px;text-align:left';
    const head=document.createElement('tr');
    ['Username','Email','Account','Created','Action'].forEach(label=>{const th=document.createElement('th');th.textContent=label;th.style.cssText='padding:12px;border-bottom:1px solid var(--line);color:#777166';head.append(th)});
    const thead=document.createElement('thead');thead.append(head);table.append(thead);
    const body=document.createElement('tbody');
    data.users.forEach(user=>{
      const tr=document.createElement('tr');
      [user.username,user.email||'—',user.is_active?'Active':'Suspended',user.created_at].forEach(value=>{const td=document.createElement('td');td.textContent=String(value);td.style.cssText='padding:12px;border-bottom:1px solid rgba(174,180,220,.08);color:#302D28';tr.append(td)});
      const actionCell=document.createElement('td');
      const action=document.createElement('button');action.type='button';action.textContent=user.is_active?'Suspend':'Activate';action.className='hero-cta';action.style.cssText='padding:7px 10px;font-size:10px';
      action.disabled=user.id===data.current_admin_id||user.is_admin===true;
      action.addEventListener('click',async()=>{
        action.disabled=true;
        try{
          await apiRequest('/api/v1/admin/users/'+encodeURIComponent(user.id)+'/status',{method:'PATCH',body:JSON.stringify({is_active:!user.is_active})});
          await loadAdminOverview();
        }catch(error){notify('Could not update account: '+error.message);action.disabled=false}
      });
      actionCell.append(action);tr.append(actionCell);body.append(tr);
    });
    table.append(body);users.append(table);
    if(!data.users.length)users.textContent='No users registered yet.';
    const auditPanel=document.getElementById('adminAudit');
    if(auditPanel){
      try{
        const audit=await apiRequest('/api/v1/admin/audit?limit=30');
        auditPanel.replaceChildren();
        if(!audit.events.length){auditPanel.textContent='No administrator actions recorded yet.';}
        else{
          const log=document.createElement('table');log.style.cssText='width:100%;border-collapse:collapse;font-size:11px;text-align:left';
          const header=document.createElement('tr');
          ['Action','Administrator','Target user','Date'].forEach(label=>{const th=document.createElement('th');th.textContent=label;th.style.cssText='padding:11px;border-bottom:1px solid var(--line);color:#777166';header.append(th)});
          const thead=document.createElement('thead');thead.append(header);log.append(thead);
          const body=document.createElement('tbody');
          audit.events.forEach(event=>{
            const tr=document.createElement('tr');
            [event.action,event.admin_username,event.target_username||'Deleted user',event.created_at].forEach(value=>{const td=document.createElement('td');td.textContent=String(value);td.style.cssText='padding:11px;border-bottom:1px solid rgba(174,180,220,.08);color:#302D28';tr.append(td)});
            body.append(tr);
          });
          log.append(body);auditPanel.append(log);
        }
      }catch(error){auditPanel.textContent='Audit history unavailable: '+error.message}
    }
    await loadAdminModels();
    wireSubscriptionPlanForm();
    document.getElementById('modelForm')?.addEventListener('submit',async event=>{
      event.preventDefault();
      const button=event.currentTarget.querySelector('button[type="submit"]');
      button.disabled=true;
      try{
        await apiRequest('/api/v1/admin/models',{method:'POST',body:JSON.stringify({name:document.getElementById('modelName').value.trim(),model_id:document.getElementById('modelId').value.trim()})});
        event.currentTarget.reset();notify('AI model registered');await loadAdminModels();
      }catch(error){notify('Could not add model: '+error.message)}
      finally{button.disabled=false}
    });
    document.getElementById('refreshAdmin')?.addEventListener('click',loadAdminOverview,{once:true});
  }catch(error){metrics.textContent='Admin data unavailable: '+error.message;users.textContent='Access denied or API unavailable.'}
}

async function loadAdminUsage(){
  const panel=document.getElementById('adminUsage');
  if(!panel)return;
  try{
    const result=await apiRequest('/api/v1/admin/usage/summary');
    panel.replaceChildren();
    const summary=result.summary||{};
    const metrics=document.createElement('div');metrics.className='capability-grid';metrics.style.cssText='grid-template-columns:repeat(auto-fit,minmax(135px,1fr));margin-bottom:14px';
    [['AI requests',summary.requests||0],['Reported tokens',summary.total_tokens||0],['Metered requests',summary.metered_requests||0],['Estimated cost',summary.estimated_cost==null?'Not configured':'TSh '+Number(summary.estimated_cost).toLocaleString()]].forEach(([label,value])=>{
      const card=document.createElement('div');card.className='cap-card';
      const small=document.createElement('small');small.textContent=label;
      const strong=document.createElement('b');strong.textContent=String(value);strong.style.cssText='display:block;margin-top:10px;color:#E45F16;font:600 19px var(--display)';
      card.append(small,strong);metrics.append(card);
    });
    panel.append(metrics);
    const note=document.createElement('p');note.textContent='Token totals appear when the AI provider returns authoritative usage metadata. Providers that omit usage remain unmetered; per-model pricing is not configured yet.';note.style.cssText='font-size:10px;line-height:1.6;color:#999ab0;margin:8px 0 14px';panel.append(note);
    const table=document.createElement('table');table.style.cssText='width:100%;border-collapse:collapse;font-size:11px;text-align:left';
    const head=document.createElement('tr');['User','Requests','Reported tokens','Metered'].forEach(label=>{const th=document.createElement('th');th.textContent=label;th.style.cssText='padding:10px;border-bottom:1px solid var(--line);color:#777166';head.append(th)});
    const thead=document.createElement('thead');thead.append(head);table.append(thead);
    const body=document.createElement('tbody');
    (result.users||[]).forEach(user=>{const tr=document.createElement('tr');[user.username,user.requests||0,user.total_tokens||0,user.metered_requests||0].forEach(value=>{const td=document.createElement('td');td.textContent=String(value);td.style.cssText='padding:10px;border-bottom:1px solid rgba(174,180,220,.08);color:#302D28';tr.append(td)});body.append(tr)});
    table.append(body);panel.append(table);
    if(!(result.users||[]).length){const empty=document.createElement('small');empty.textContent='No AI usage recorded yet.';panel.append(empty)}
  }catch(error){panel.textContent='Usage ledger unavailable: '+error.message}
}


async function loadAdminPricing(){
  const panel=document.getElementById('adminPricing');
  if(!panel)return;
  try{
    const result=await apiRequest('/api/v1/admin/pricing');
    panel.replaceChildren();
    const table=document.createElement('table');table.style.cssText='width:100%;border-collapse:collapse;font-size:11px;text-align:left';
    const head=document.createElement('tr');
    ['Model ID','Input / 1M tokens','Output / 1M tokens','Currency'].forEach(label=>{const th=document.createElement('th');th.textContent=label;th.style.cssText='padding:10px;border-bottom:1px solid var(--line);color:#777166';head.append(th)});
    const thead=document.createElement('thead');thead.append(head);table.append(thead);
    const body=document.createElement('tbody');
    (result.pricing||[]).forEach(rate=>{const tr=document.createElement('tr');[rate.model_id,Number(rate.input_cost_per_1m).toLocaleString(),Number(rate.output_cost_per_1m).toLocaleString(),rate.currency].forEach(value=>{const td=document.createElement('td');td.textContent=String(value);td.style.cssText='padding:10px;border-bottom:1px solid rgba(174,180,220,.08);color:#302D28';tr.append(td)});body.append(tr)});
    table.append(body);panel.append(table);
    if(!(result.pricing||[]).length){panel.textContent='No token rates configured. Add the exact provider model ID and its published rates above.'}
    const form=document.getElementById('modelPricingForm');
    if(form&&!form.dataset.wired){
      form.dataset.wired='true';
      form.addEventListener('submit',async event=>{
        event.preventDefault();
        const button=form.querySelector('button[type="submit"]');button.disabled=true;
        try{
          const model=encodeURIComponent(document.getElementById('pricingModelId').value.trim());
          await apiRequest('/api/v1/admin/pricing/'+model,{method:'PUT',body:JSON.stringify({
            input_cost_per_1m:Number(document.getElementById('pricingInputRate').value),
            output_cost_per_1m:Number(document.getElementById('pricingOutputRate').value)
          })});
          form.reset();notify('Token rates saved in TSh');await loadAdminPricing();
        }catch(error){notify('Could not save token rates: '+error.message)}
        finally{button.disabled=false}
      });
    }
  }catch(error){panel.textContent='Model pricing unavailable: '+error.message}
}

async function loadAdminModels(){
  const panel=document.getElementById('adminModels');
  if(!panel)return;
  try{
    const result=await apiRequest('/api/v1/admin/models');
    panel.replaceChildren();
    if(!result.models.length){panel.textContent='No models registered. Add a model identifier above.';return}
    result.models.forEach(model=>{
      const row=document.createElement('div');
      row.style.cssText='display:flex;gap:12px;align-items:center;justify-content:space-between;padding:12px;border:1px solid rgba(174,180,220,.12);border-radius:9px;margin:8px 0;background:#F3F0E9';
      const info=document.createElement('div');
      const name=document.createElement('strong');name.textContent=model.name;name.style.cssText='display:block;color:#302D28;font-size:12px';
      const id=document.createElement('small');id.textContent=model.model_id;id.style.cssText='display:block;color:#938A7B;margin-top:5px;font-size:10px';
      info.append(name,id);
      const actions=document.createElement('div');actions.style.cssText='display:flex;gap:7px;align-items:center';
      if(model.is_active){const active=document.createElement('span');active.textContent='ACTIVE';active.style.cssText='font-size:9px;color:#83e6c5;letter-spacing:1px';actions.append(active)}
      else{
        const activate=document.createElement('button');activate.type='button';activate.className='hero-cta';activate.textContent='Activate';activate.style.cssText='padding:7px 10px;font-size:10px';
        activate.addEventListener('click',async()=>{
          activate.disabled=true;
          try{await apiRequest('/api/v1/admin/models/'+encodeURIComponent(model.id)+'/activate',{method:'PATCH'});notify('Active model updated');await loadAdminModels()}
          catch(error){notify('Could not activate model: '+error.message);activate.disabled=false}
        });
        actions.append(activate);
      }
      const remove=document.createElement('button');remove.type='button';remove.textContent='Remove';remove.style.cssText='padding:7px 9px;border:1px solid #59434b;border-radius:7px;background:transparent;color:#e7a6b1;font-size:10px;cursor:pointer';
      remove.addEventListener('click',async()=>{
        if(model.is_active){notify('Activate another model before removing this one');return}
        remove.disabled=true;
        try{await apiRequest('/api/v1/admin/models/'+encodeURIComponent(model.id),{method:'DELETE'});await loadAdminModels();notify('Model removed')}
        catch(error){notify('Could not remove model: '+error.message);remove.disabled=false}
      });
      actions.append(remove);row.append(info,actions);panel.append(row);
    });
  }catch(error){panel.textContent='Model management unavailable: '+error.message}
}

async function loadAdminSubscriptions(){
  const plansPanel=document.getElementById('adminPlans');
  const subsPanel=document.getElementById('adminSubscriptions');
  if(!plansPanel||!subsPanel)return;
  try{
    const [plansData,subsData,overviewData]=await Promise.all([
      apiRequest('/api/v1/subscriptions/admin/plans'),
      apiRequest('/api/v1/subscriptions/admin/users'),
      apiRequest('/api/v1/admin/overview')
    ]);
    plansPanel.replaceChildren();
    const userSelect=document.getElementById('subscriptionUser');
    const planSelect=document.getElementById('subscriptionPlan');
    if(userSelect){userSelect.replaceChildren(new Option('Select user',''));overviewData.users.forEach(user=>{const option=document.createElement('option');option.value=user.id;option.textContent=user.username+' · '+(user.email||'');userSelect.append(option)})}
    if(planSelect){planSelect.replaceChildren(new Option('Select active plan',''));plansData.plans.filter(plan=>plan.is_active).forEach(plan=>{const option=document.createElement('option');option.value=plan.id;option.textContent=plan.name+' · '+(plan.price_tzs==null?'Price unset':'TSh '+Number(plan.price_tzs).toLocaleString());planSelect.append(option)})}
    if(!plansData.plans.length)plansPanel.textContent='No plans yet. Create the first plan above.';
    plansData.plans.forEach(plan=>{
      const row=document.createElement('div');row.style.cssText='display:flex;justify-content:space-between;gap:12px;align-items:center;padding:11px;border:1px solid rgba(174,180,220,.12);border-radius:8px;margin:7px 0';
      const info=document.createElement('div');
      const title=document.createElement('strong');title.textContent=plan.name+' · '+(plan.price_tzs==null?'Price not set':'TSh '+Number(plan.price_tzs).toLocaleString())+' / '+plan.billing_period;title.style.cssText='display:block;color:#302D28;font-size:11px';
      const desc=document.createElement('small');desc.textContent=(plan.description||'No description')+' · '+(plan.token_limit==null?'No token cap configured':Number(plan.token_limit).toLocaleString()+' tokens')+' · '+(plan.is_active?'Active':'Inactive');desc.style.cssText='display:block;color:#999;margin-top:5px';
      info.append(title,desc);
      const toggle=document.createElement('button');toggle.type='button';toggle.className='hero-cta';toggle.textContent=plan.is_active?'Deactivate':'Activate';toggle.style.cssText='padding:7px 10px;font-size:10px';
      toggle.addEventListener('click',async()=>{toggle.disabled=true;try{await apiRequest('/api/v1/subscriptions/admin/plans/'+encodeURIComponent(plan.id)+'/status?is_active='+(!plan.is_active),{method:'PATCH'});await loadAdminSubscriptions()}catch(error){notify('Plan update failed: '+error.message);toggle.disabled=false}});
      row.append(info,toggle);plansPanel.append(row);
    });
    const assignForm=document.getElementById('assignSubscriptionForm');
    if(assignForm&&!assignForm.dataset.wired){assignForm.dataset.wired='true';assignForm.addEventListener('submit',async event=>{event.preventDefault();const button=assignForm.querySelector('button[type="submit"]');button.disabled=true;try{await apiRequest('/api/v1/subscriptions/admin/users/'+encodeURIComponent(document.getElementById('subscriptionUser').value),{method:'POST',body:JSON.stringify({plan_id:document.getElementById('subscriptionPlan').value,status:'active',duration_days:30})});notify('Subscription assigned and activated');await loadAdminSubscriptions()}catch(error){notify('Could not assign subscription: '+error.message)}finally{button.disabled=false}})}
    subsPanel.replaceChildren();
    const table=document.createElement('table');table.style.cssText='width:100%;border-collapse:collapse;font-size:11px;text-align:left';
    const head=document.createElement('tr');['User','Plan','Status','Ends','Action'].forEach(label=>{const th=document.createElement('th');th.textContent=label;th.style.cssText='padding:10px;border-bottom:1px solid var(--line);color:#777166';head.append(th)});table.append(head);
    const body=document.createElement('tbody');
    (subsData.subscriptions||[]).forEach(sub=>{
      const tr=document.createElement('tr');
      [sub.username,sub.plan_name,sub.status,sub.ends_at||'—'].forEach(value=>{const td=document.createElement('td');td.textContent=String(value);td.style.cssText='padding:10px;border-bottom:1px solid rgba(174,180,220,.08);color:#302D28';tr.append(td)});
      const td=document.createElement('td');const btn=document.createElement('button');btn.type='button';btn.className='hero-cta';btn.style.cssText='padding:6px 9px;font-size:10px';btn.textContent=sub.status==='active'?'Cancel':'Activate';
      btn.addEventListener('click',async()=>{btn.disabled=true;try{await apiRequest('/api/v1/subscriptions/admin/users/'+encodeURIComponent(sub.id)+'/status',{method:'PATCH',body:JSON.stringify({status:sub.status==='active'?'cancelled':'active',duration_days:30})});await loadAdminSubscriptions()}catch(error){notify('Membership update failed: '+error.message);btn.disabled=false}});
      td.append(btn);tr.append(td);body.append(tr);
    });
    table.append(body);subsPanel.append(table);
    if(!(subsData.subscriptions||[]).length)subsPanel.textContent='No user subscriptions have been assigned.';
  }catch(error){plansPanel.textContent='Subscription controls unavailable: '+error.message;subsPanel.textContent='Membership list unavailable.'}
}
function wireSubscriptionPlanForm(){
  const form=document.getElementById('subscriptionPlanForm');
  if(!form||form.dataset.wired)return;
  form.dataset.wired='true';
  form.addEventListener('submit',async event=>{
    event.preventDefault();const button=form.querySelector('button[type="submit"]');button.disabled=true;
    const rawPrice=document.getElementById('planPrice').value;
    try{
      await apiRequest('/api/v1/subscriptions/admin/plans',{method:'POST',body:JSON.stringify({
        name:document.getElementById('planName').value.trim(),
        description:document.getElementById('planDescription').value.trim(),
        price_tzs:rawPrice===''?null:Number(rawPrice),
        billing_period:document.getElementById('planPeriod').value,
        token_limit:null
      })});
      form.reset();notify('Subscription plan created');await loadAdminSubscriptions();
    }catch(error){notify('Could not create plan: '+error.message)}
    finally{button.disabled=false}
  });
}

function documentsMarkup(){return `
  <section class="recent-panel" style="min-height:440px">
    <div class="panel-heading"><div><span class="eyebrow muted">PRIVATE FILE LIBRARY</span><h3>Your documents</h3></div><span class="status-good">Account protected</span></div>
    <p style="color:#777166;font-size:11px;line-height:1.7;margin:0 0 16px">Upload TXT, Markdown, CSV, JSON, PDF, DOCX or Excel XLSX files (up to 1 MiB each). Ask NOVA to summarize one file or analyze up to 10 selected files together.</p>
    <form id="documentUploadForm" style="display:flex;gap:10px;flex-wrap:wrap;align-items:center;padding:15px;border:1px dashed rgba(174,180,220,.25);border-radius:10px;background:#F3F0E9">
      <input id="documentFile" type="file" accept=".txt,.md,.csv,.json,.pdf,.docx,.xlsx,text/plain,text/markdown,text/csv,application/json,application/pdf" required style="max-width:100%;color:#777166;font-size:11px">
      <button class="hero-cta" type="submit">Upload file ↗</button>
      <small id="documentUploadStatus" style="color:#999"></small>
    </form>
    <div id="documentList" style="display:grid;gap:9px;margin-top:18px"><p style="color:#999;font-size:11px">Loading documents…</p></div><section style="margin-top:18px;padding:15px;border:1px solid rgba(153,130,255,.2);border-radius:10px"><b style="color:#302D28;font-size:12px">Ask multiple documents</b><p style="color:#777166;font-size:10px">Select up to 10 files below, then ask a combined question.</p><form id="multiDocumentAskForm" style="display:grid;gap:9px"><textarea id="multiDocumentQuestion" rows="2" maxlength="4000" required placeholder="Compare these files, find common points…" style="width:100%;padding:12px;border-radius:8px;border:1px solid var(--line);background:#FFFCF6;color:#302D28"></textarea><button class="hero-cta" type="submit">Ask selected files ↗</button></form><div id="multiDocumentAnswer" style="white-space:pre-wrap;color:#514C43;font-size:12px;line-height:1.7;margin-top:10px"></div></section>
    <div id="documentQuestionBox" hidden style="margin-top:20px;padding:16px;border:1px solid rgba(153,130,255,.28);border-radius:10px;background:#EEE9DE">
      <div class="eyebrow muted">ASK THIS DOCUMENT</div><b id="selectedDocumentName" style="display:block;margin:8px 0 12px;color:#302D28;font-size:12px"></b>
      <form id="documentAskForm" style="display:grid;gap:9px">
        <textarea id="documentQuestion" rows="2" required maxlength="4000" placeholder="Ask a question about this file…" style="width:100%;padding:12px;border-radius:8px;border:1px solid var(--line);background:#FFFCF6;color:#302D28"></textarea>
        <button class="hero-cta" type="submit">Ask NOVA ↗</button>
      </form>
      <div id="documentAnswer" style="white-space:pre-wrap;color:#514C43;font-size:12px;line-height:1.7;margin-top:12px"></div>
    </div>
  </section>`}
async function wireDocuments(){
  const list=document.getElementById('documentList');
  const questionBox=document.getElementById('documentQuestionBox');
  let selectedDocument=null;
  async function request(path,options={}){
    const response=await fetch(API_BASE+path,{...options,headers:{...(authToken()?{Authorization:'Bearer '+authToken()}:{}),...(options.headers||{})}});
    const data=await response.json().catch(()=>({detail:'The API returned an unreadable response.'}));
    if(!response.ok)throw new Error(data.detail||'Request failed');
    return data;
  }
  async function refresh(){
    try{
      const data=await request('/api/v1/documents');list.replaceChildren();
      if(!data.documents.length){list.textContent='No documents uploaded yet.';list.style.color='#999';return}
      data.documents.forEach(doc=>{
        const row=document.createElement('div');row.style.cssText='display:flex;gap:10px;align-items:center;justify-content:space-between;padding:12px;border:1px solid rgba(174,180,220,.12);border-radius:9px';
        const info=document.createElement('div');info.style.minWidth='0';
        const name=document.createElement('b');name.textContent=doc.filename;name.style.cssText='display:block;color:#302D28;font-size:11px;overflow-wrap:anywhere';
        const meta=document.createElement('small');meta.textContent=(doc.size_bytes/1024).toFixed(1)+' KB · '+new Date(doc.created_at).toLocaleString();meta.style.cssText='display:block;color:#888;margin-top:4px;font-size:9px';info.append(name,meta);
        const actions=document.createElement('div');actions.style.cssText='display:flex;gap:6px;flex-shrink:0';
        const pick=document.createElement('input');pick.type='checkbox';pick.className='document-multi-select';pick.value=doc.id;pick.setAttribute('aria-label','Select '+doc.filename);pick.style.cssText='accent-color:#E45F16;width:16px;height:16px';
        const ask=document.createElement('button');ask.type='button';ask.className='hero-cta';ask.textContent='Ask';ask.style.cssText='padding:7px 10px;font-size:10px';
        const summary=document.createElement('button');summary.type='button';summary.textContent='Summary';summary.style.cssText='padding:7px 10px;border:1px solid rgba(153,130,255,.3);border-radius:7px;background:transparent;color:#E45F16;font-size:10px';
        summary.addEventListener('click',async()=>{summary.disabled=true;document.getElementById('documentQuestionBox').hidden=false;document.getElementById('selectedDocumentName').textContent='Summary · '+doc.filename;const answer=document.getElementById('documentAnswer');answer.textContent='NOVA is summarizing…';try{const result=await request('/api/v1/documents/'+encodeURIComponent(doc.id)+'/summarize',{method:'POST'});answer.textContent=result.reply+'\\n\\nMODEL · '+result.model}catch(error){answer.textContent='Summary failed: '+error.message}finally{summary.disabled=false}});
        ask.addEventListener('click',()=>{selectedDocument=doc.id;document.getElementById('selectedDocumentName').textContent=doc.filename;document.getElementById('documentAnswer').textContent='';questionBox.hidden=false;document.getElementById('documentQuestion').focus()});
        const remove=document.createElement('button');remove.type='button';remove.textContent='Delete';remove.style.cssText='padding:7px 10px;border:1px solid rgba(255,130,150,.3);border-radius:7px;background:transparent;color:#f0a0ad;font-size:10px';
        remove.addEventListener('click',async()=>{if(!confirm('Delete '+doc.filename+'?'))return;remove.disabled=true;try{await request('/api/v1/documents/'+encodeURIComponent(doc.id),{method:'DELETE'});if(selectedDocument===doc.id){selectedDocument=null;questionBox.hidden=true}await refresh()}catch(error){notify('Delete failed: '+error.message);remove.disabled=false}});
        actions.append(pick,ask,summary,remove);row.append(info,actions);list.append(row);
      });
    }catch(error){list.textContent='Could not load documents: '+error.message}
  }
  document.getElementById('documentUploadForm').addEventListener('submit',async event=>{
    event.preventDefault();const input=document.getElementById('documentFile');const status=document.getElementById('documentUploadStatus');const file=input.files[0];if(!file)return;
    const button=event.currentTarget.querySelector('button[type="submit"]');button.disabled=true;status.textContent='Uploading…';
    try{const form=new FormData();form.append('file',file);await request('/api/v1/documents',{method:'POST',body:form});input.value='';status.textContent='Upload complete';notify('Document uploaded');await refresh()}
    catch(error){status.textContent=error.message}
    finally{button.disabled=false}
  });
  document.getElementById('multiDocumentAskForm').addEventListener('submit',async event=>{
    event.preventDefault();const ids=[...document.querySelectorAll('.document-multi-select:checked')].map(input=>input.value);const answer=document.getElementById('multiDocumentAnswer');if(!ids.length){answer.textContent='Select at least one document first.';return}if(ids.length>10){answer.textContent='Select no more than 10 documents.';return}const button=event.currentTarget.querySelector('button[type=submit]');button.disabled=true;answer.textContent='NOVA is analyzing the selected files…';try{const result=await request('/api/v1/documents/ask-multiple',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({document_ids:ids,question:document.getElementById('multiDocumentQuestion').value.trim()})});answer.textContent=result.reply+'\\n\\nFILES · '+result.filenames.join(', ')+'\\nMODEL · '+result.model}catch(error){answer.textContent='Analysis failed: '+error.message}finally{button.disabled=false}
  });
  document.getElementById('documentAskForm').addEventListener('submit',async event=>{
    event.preventDefault();if(!selectedDocument)return;const button=event.currentTarget.querySelector('button[type="submit"]');const answer=document.getElementById('documentAnswer');button.disabled=true;answer.textContent='NOVA is reading the document…';
    try{const data=await request('/api/v1/documents/'+encodeURIComponent(selectedDocument)+'/ask',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({question:document.getElementById('documentQuestion').value.trim()})});answer.textContent=data.reply+'\n\nMODEL · '+data.model}
    catch(error){answer.textContent='Could not analyze document: '+error.message}
    finally{button.disabled=false}
  });
  editor.addEventListener('input',()=>{status.textContent=(editor.value!==savedContent?'Unsaved changes · ':'All changes saved · ')+editor.value.length.toLocaleString()+' characters';});
  document.addEventListener('keydown',event=>{if((event.ctrlKey||event.metaKey)&&event.key.toLowerCase()==='s'){event.preventDefault();document.getElementById('codeSave').click()}if((event.ctrlKey||event.metaKey)&&event.key==='Enter'){event.preventDefault();document.getElementById('codeCheck').click()}});
  await refresh();
}

function codeStudioMarkup(){return `
  <section class="recent-panel code-studio-panel">
    <div class="panel-heading"><div><span class="eyebrow muted">NOVA DEVELOPER WORKSPACE</span><h3>Code Studio</h3><p class="subheading">Create, edit, save, validate and get AI help with your source files.</p></div><button id="codeNewFile" class="hero-cta" type="button">＋ New file</button></div>
    <div class="code-studio-grid">
      <aside class="code-file-pane"><div class="eyebrow muted" style="margin-bottom:10px">PROJECT FILES</div><div id="codeFileList" style="display:grid;gap:7px;color:#999;font-size:11px">Loading files…</div></aside>
      <div class="code-editor-pane">
        <div class="code-toolbar"><input id="codeFilename" class="code-filename" maxlength="120" placeholder="example.py" aria-label="File name"><button id="codeSave" class="hero-cta" type="button">Save file</button><button id="codeCheck" class="secondary-action" type="button">Syntax check</button></div>
        <textarea id="codeEditor" class="code-editor" spellcheck="false" autocapitalize="off" autocomplete="off" autocorrect="off" aria-label="Source code editor" placeholder="# Start writing code here…"></textarea>
        <div id="codeStatus" class="code-status" role="status" aria-live="polite">Files are private to your account. Python and JSON have static syntax checks. Ctrl/⌘ + S to save.</div>
        <div class="code-actions"><button id="codeExplain" class="hero-cta" type="button">✳ Explain</button><button id="codeReview" class="secondary-action" type="button">Review code</button><button id="codeFix" class="secondary-action" type="button">Suggest fix</button><button id="codeDelete" class="code-delete" type="button">Delete file</button></div>
        <div id="codeAiResult" class="code-ai-result">AI explanations and reviews will appear here. Connect a provider in Settings to enable AI assistance.</div>
      </div>
    </div>
  </section>`}
async function wireCodeStudio(){
  const list=document.getElementById('codeFileList'), filename=document.getElementById('codeFilename'), editor=document.getElementById('codeEditor'), status=document.getElementById('codeStatus'), result=document.getElementById('codeAiResult');
  let activeId=null, savedContent='';
  async function request(path,options={}){
    const response=await fetch(API_BASE+path,{...options,headers:{'Content-Type':'application/json',...(authToken()?{Authorization:'Bearer '+authToken()}:{}),...(options.headers||{})}});
    const data=await response.json().catch(()=>({detail:'Unreadable API response'}));
    if(!response.ok)throw new Error(data.detail||'Request failed');return data;
  }
  async function refresh(){
    try{const data=await request('/api/v1/code/files');list.replaceChildren();
      if(!data.files.length){list.textContent='No project files yet.';return}
      data.files.forEach(file=>{const button=document.createElement('button');button.type='button';button.textContent=file.filename;button.title=file.filename;button.className='code-file-button'+(file.id===activeId?' is-active':'');button.addEventListener('click',()=>open(file.id));list.append(button)});
    }catch(error){list.textContent='Could not load files: '+error.message}
  }
  async function open(id){if(editor.value!==savedContent&&!confirm('Discard unsaved changes and open another file?'))return;try{const file=await request('/api/v1/code/files/'+encodeURIComponent(id));activeId=id;filename.value=file.filename;editor.value=file.content;savedContent=file.content;status.textContent='Opened '+file.filename+' · '+file.size_bytes+' bytes';result.textContent='AI explanations and reviews will appear here.';await refresh()}catch(error){status.textContent='Could not open file: '+error.message}}
  document.getElementById('codeNewFile').addEventListener('click',()=>{if(editor.value!==savedContent&&!confirm('Discard unsaved changes and create a new file?'))return;activeId=null;savedContent='';filename.value='untitled.py';editor.value='';status.textContent='New file. Save it to your private workspace.';result.textContent='';refresh()});
  document.getElementById('codeSave').addEventListener('click',async()=>{const name=filename.value.trim();if(!name){status.textContent='Enter a file name.';return}const button=document.getElementById('codeSave');button.disabled=true;status.textContent='Saving…';try{const body=JSON.stringify({filename:name,content:editor.value});const saved=await request(activeId?'/api/v1/code/files/'+encodeURIComponent(activeId):'/api/v1/code/files',{method:activeId?'PUT':'POST',body});activeId=saved.id;savedContent=editor.value;status.textContent='Saved '+saved.filename+' · '+saved.size_bytes+' bytes';notify('Code file saved');await refresh()}catch(error){status.textContent='Save failed: '+error.message}finally{button.disabled=false}});
  document.getElementById('codeCheck').addEventListener('click',async()=>{status.textContent='Checking…';try{const data=await request('/api/v1/code/check',{method:'POST',body:JSON.stringify({filename:filename.value,content:editor.value})});status.textContent=(data.valid===true?'PASS · ':data.valid===false?'FAIL · ':'LIMITED · ')+data.message+(data.line?' · Line '+data.line:'')}catch(error){status.textContent='Check failed: '+error.message}});
  async function assist(action){if(!editor.value.trim()){result.textContent='Write or open some code first.';return}const button=document.getElementById(action==='explain'?'codeExplain':action==='review'?'codeReview':'codeFix');button.disabled=true;result.textContent='NOVA is working…';try{const data=await request('/api/v1/code/assist',{method:'POST',body:JSON.stringify({action,filename:filename.value,code:editor.value})});result.textContent=data.reply+'\\n\\nMODEL · '+data.model}catch(error){result.textContent='AI assistance unavailable: '+error.message}finally{button.disabled=false}}
  document.getElementById('codeExplain').addEventListener('click',()=>assist('explain'));document.getElementById('codeReview').addEventListener('click',()=>assist('review'));document.getElementById('codeFix').addEventListener('click',()=>assist('fix'));
  document.getElementById('codeDelete').addEventListener('click',async()=>{if(!activeId){status.textContent='Save the file before deleting.';return}if(!confirm('Delete '+filename.value+'?'))return;try{await request('/api/v1/code/files/'+encodeURIComponent(activeId),{method:'DELETE'});activeId=null;savedContent='';filename.value='';editor.value='';status.textContent='File deleted.';await refresh()}catch(error){status.textContent='Delete failed: '+error.message}});
  await refresh();
}


function researchMarkup(){return `
  <section class="recent-panel" style="padding:22px;max-width:1000px">
    <div class="eyebrow muted">NOVA RESEARCH ENGINE</div><h3 style="font:600 20px var(--display);margin:10px 0">Explore with evidence.</h3>
    <p class="subheading" style="line-height:1.7">Search trusted web results through your configured SearXNG service, save findings and ask NOVA to synthesize them.</p>
    <form id="researchForm" style="display:flex;gap:8px;margin:20px 0"><input id="researchQuery" required minlength="3" maxlength="500" placeholder="What do you want to research?" style="flex:1;min-width:0;padding:13px;background:#FFFCF6;border:1px solid var(--line);border-radius:8px;color:#302D28"><select id="researchLimit" style="padding:10px;background:#FFFCF6;border:1px solid var(--line);border-radius:8px;color:#302D28"><option value="5">5 results</option><option value="10">10 results</option></select><button class="hero-cta" type="submit">Search ↗</button></form>
    <div id="researchStatus" role="status" style="font-size:10px;color:#777166;margin:10px 0">Research search needs NOVA_SEARCH_BASE_URL pointing to a trusted SearXNG instance.</div>
    <div id="researchResults" style="display:grid;gap:10px"></div>
    <div id="researchSummary" style="white-space:pre-wrap;line-height:1.7;font-size:11px;color:#514C43;margin-top:14px"></div>
    <div class="panel-heading" style="margin-top:28px"><div><span class="eyebrow muted">YOUR RESEARCH</span><h3>Recent searches</h3></div><button id="refreshResearch" class="hero-cta" type="button">↻ Refresh</button></div>
    <div id="researchHistory" style="display:grid;gap:7px;margin-top:10px">Loading history…</div>
  </section>`}
async function wireResearch(){
  const results=document.getElementById('researchResults'),status=document.getElementById('researchStatus'),summary=document.getElementById('researchSummary'),history=document.getElementById('researchHistory');
  let activeResearch=null;
  async function request(path,options={}){const response=await fetch(API_BASE+path,{...options,headers:{'Content-Type':'application/json',...(authToken()?{Authorization:'Bearer '+authToken()}:{}),...(options.headers||{})}});const data=await response.json().catch(()=>({detail:'Unreadable API response'}));if(!response.ok)throw new Error(data.detail||'Request failed');return data}
  function renderResults(items){results.replaceChildren();if(!items.length){results.textContent='No usable search results were returned.';return}items.forEach(item=>{const card=document.createElement('article');card.style.cssText='padding:14px;border:1px solid rgba(174,180,220,.14);border-radius:9px;background:#F3F0E9';const link=document.createElement('a');link.href=item.url;link.target='_blank';link.rel='noopener noreferrer';link.textContent=item.title;link.style.cssText='color:#E45F16;font-weight:600;font-size:12px';const snippet=document.createElement('p');snippet.textContent=item.snippet||'No snippet supplied.';snippet.style.cssText='color:#777166;font-size:10px;line-height:1.7;margin:8px 0';const source=document.createElement('small');source.textContent=item.source;source.style.color='#938A7B';card.append(link,snippet,source);results.append(card)})}
  async function loadHistory(){try{const data=await request('/api/v1/research/history');history.replaceChildren();if(!data.research.length){history.textContent='No saved research yet.';return}data.research.forEach(item=>{const button=document.createElement('button');button.type='button';button.textContent=item.query+' · '+new Date(item.created_at).toLocaleDateString();button.style.cssText='text-align:left;padding:10px;border:1px solid rgba(174,180,220,.12);border-radius:8px;background:transparent;color:#514C43;font-size:10px';button.addEventListener('click',async()=>{try{const record=await request('/api/v1/research/'+encodeURIComponent(item.id));activeResearch=item.id;document.getElementById('researchQuery').value=record.query;renderResults(record.results);summary.textContent='';status.textContent=record.results.length+' saved sources loaded.';addSummaryButton()}catch(error){status.textContent=error.message}});history.append(button)})}catch(error){history.textContent='History unavailable: '+error.message}}
  function addSummaryButton(){let button=document.getElementById('researchSummarize');if(button)return;button=document.createElement('button');button.id='researchSummarize';button.type='button';button.className='hero-cta';button.textContent='✳ Synthesize with NOVA';button.style.marginTop='12px';button.addEventListener('click',async()=>{if(!activeResearch)return;button.disabled=true;summary.textContent='NOVA is synthesizing the sources…';try{const data=await request('/api/v1/research/'+encodeURIComponent(activeResearch)+'/summarize',{method:'POST'});summary.textContent=data.summary+'\\n\\nMODEL · '+data.model}catch(error){summary.textContent='Synthesis unavailable: '+error.message}finally{button.disabled=false}});results.after(button)}
  document.getElementById('researchForm').addEventListener('submit',async event=>{event.preventDefault();const button=event.currentTarget.querySelector('button[type=submit]');button.disabled=true;status.textContent='Searching…';summary.textContent='';try{const data=await request('/api/v1/research/search',{method:'POST',body:JSON.stringify({query:document.getElementById('researchQuery').value.trim(),limit:Number(document.getElementById('researchLimit').value)})});activeResearch=data.id;renderResults(data.results);status.textContent=data.result_count+' sources saved for this research.';addSummaryButton();await loadHistory()}catch(error){status.textContent='Search failed: '+error.message;results.replaceChildren()}finally{button.disabled=false}});
  document.getElementById('refreshResearch').addEventListener('click',loadHistory);await loadHistory();
}


function memoryMarkup(){return `
  <section class="recent-panel" style="padding:22px;max-width:1000px">
    <div class="panel-heading"><div><span class="eyebrow muted">YOUR PRIVATE CONTEXT</span><h3>Memory Library</h3><p class="subheading">Save what NOVA should remember. You decide what stays.</p></div><span class="status-pending">USER CONTROLLED</span></div>
    <form id="memoryForm" style="display:grid;gap:10px;margin:20px 0;padding:15px;border:1px solid rgba(174,180,220,.14);border-radius:10px;background:#F3F0E9">
      <input id="memoryTitle" required maxlength="120" placeholder="Memory title" style="padding:11px;background:#FFFCF6;border:1px solid var(--line);border-radius:8px;color:#302D28">
      <textarea id="memoryContent" required maxlength="5000" rows="3" placeholder="What should NOVA remember?" style="padding:11px;background:#FFFCF6;border:1px solid var(--line);border-radius:8px;color:#302D28;resize:vertical"></textarea>
      <div style="display:flex;gap:8px;flex-wrap:wrap"><select id="memoryCategory" style="flex:1;min-width:130px;padding:10px;background:#FFFCF6;border:1px solid var(--line);border-radius:8px;color:#302D28"><option value="general">General</option><option value="preference">Preference</option><option value="project">Project</option><option value="work">Work</option><option value="goal">Goal</option><option value="instruction">Instruction</option></select><input id="memoryTags" maxlength="300" placeholder="Tags, comma separated" style="flex:2;min-width:160px;padding:10px;background:#FFFCF6;border:1px solid var(--line);border-radius:8px;color:#302D28"><button id="memorySave" class="hero-cta" type="submit">＋ Save memory</button><button id="memoryCancel" type="button" style="padding:9px 12px;border:1px solid var(--line);border-radius:8px;background:transparent;color:#777166;display:none">Cancel</button></div>
      <small id="memoryFormStatus" role="status" style="color:#777166"></small>
    </form>
    <div style="display:flex;gap:8px;flex-wrap:wrap;margin:15px 0"><input id="memorySearch" placeholder="Search your memories…" style="flex:1;min-width:170px;padding:11px;background:#FFFCF6;border:1px solid var(--line);border-radius:8px;color:#302D28"><select id="memoryFilter" style="padding:10px;background:#FFFCF6;border:1px solid var(--line);border-radius:8px;color:#302D28"><option value="">All categories</option><option value="general">General</option><option value="preference">Preference</option><option value="project">Project</option><option value="work">Work</option><option value="goal">Goal</option><option value="instruction">Instruction</option></select><button id="memoryRefresh" class="hero-cta" type="button">↻ Refresh</button></div>
    <div id="memoryStatus" role="status" style="font-size:10px;color:#777166;margin:8px 0">Memories are private to your account. Save only information you want NOVA to use.</div>
    <div id="memoryList" style="display:grid;gap:10px"></div>
    <p style="font-size:9px;color:#938A7B;line-height:1.7;margin-top:18px">Saved memories may be included as context in your NOVA conversations. They are not automatically inferred from every chat. Delete a memory to stop including it in future chat context.</p>
  </section>`}
async function wireMemory(){
  const list=document.getElementById('memoryList'),status=document.getElementById('memoryStatus'),formStatus=document.getElementById('memoryFormStatus');
  const title=document.getElementById('memoryTitle'),content=document.getElementById('memoryContent'),category=document.getElementById('memoryCategory'),tags=document.getElementById('memoryTags'),save=document.getElementById('memorySave'),cancel=document.getElementById('memoryCancel');
  let editingId=null;
  async function request(path,options={}){const response=await fetch(API_BASE+path,{...options,headers:{'Content-Type':'application/json',...(authToken()?{Authorization:'Bearer '+authToken()}:{}),...(options.headers||{})}});const data=await response.json().catch(()=>({detail:'Unreadable API response'}));if(!response.ok)throw new Error(data.detail||'Request failed');return data}
  function resetForm(){editingId=null;title.value='';content.value='';category.value='general';tags.value='';save.textContent='＋ Save memory';cancel.style.display='none';formStatus.textContent=''}
  function node(tag,text,style){const el=document.createElement(tag);el.textContent=text;if(style)el.style.cssText=style;return el}
  async function load(){status.textContent='Loading memories…';try{const params=new URLSearchParams();if(document.getElementById('memorySearch').value.trim())params.set('q',document.getElementById('memorySearch').value.trim());if(categoryValue())params.set('category',categoryValue());const data=await request('/api/v1/memory?'+params.toString());list.replaceChildren();if(!data.memories.length){list.append(node('p','No memories found. Add one above.','color:#777166;font-size:11px'));status.textContent='0 memories';return}data.memories.forEach(item=>{const card=node('article','', 'padding:14px;border:1px solid rgba(174,180,220,.14);border-radius:10px;background:#F3F0E9');const top=node('div','', 'display:flex;justify-content:space-between;gap:10px;align-items:start');const heading=node('div','', 'min-width:0');heading.append(node('b',item.title,'display:block;color:#514C43;font-size:12px'),node('small',item.category.toUpperCase()+(item.is_pinned?' · PINNED':''),'display:block;color:#E45F16;font-size:8px;letter-spacing:1px;margin-top:5px'));top.append(heading);const body=node('p',item.content,'white-space:pre-wrap;color:#514C43;font-size:11px;line-height:1.7;margin:12px 0');const meta=node('small',(item.tags.length?'#'+item.tags.join('  #')+' · ':'')+'Updated '+new Date(item.updated_at).toLocaleDateString(),'display:block;color:#938A7B;font-size:9px');const actions=node('div','', 'display:flex;gap:7px;flex-wrap:wrap;margin-top:12px');const edit=node('button','Edit','padding:7px 10px;border:1px solid var(--line);border-radius:7px;background:transparent;color:#514C43;font-size:10px');edit.type='button';edit.addEventListener('click',()=>{editingId=item.id;title.value=item.title;content.value=item.content;category.value=item.category;tags.value=item.tags.join(', ');save.textContent='Save changes';cancel.style.display='inline-block';formStatus.textContent='Editing '+item.title;document.getElementById('memoryForm').scrollIntoView({behavior:'smooth',block:'center'})});const pin=node('button',item.is_pinned?'Unpin':'Pin','padding:7px 10px;border:1px solid var(--line);border-radius:7px;background:transparent;color:#514C43;font-size:10px');pin.type='button';pin.addEventListener('click',async()=>{try{await request('/api/v1/memory/'+encodeURIComponent(item.id)+'/pin?pinned='+(!item.is_pinned),{method:'PATCH'});await load()}catch(e){status.textContent=e.message}});const del=node('button','Delete','padding:7px 10px;border:1px solid rgba(255,130,150,.3);border-radius:7px;background:transparent;color:#f0a0ad;font-size:10px');del.type='button';del.addEventListener('click',async()=>{if(!confirm('Delete this saved memory?'))return;try{await request('/api/v1/memory/'+encodeURIComponent(item.id),{method:'DELETE'});if(editingId===item.id)resetForm();await load()}catch(e){status.textContent=e.message}});actions.append(edit,pin,del);card.append(top,body,meta,actions);list.append(card)});status.textContent=data.memories.length+' memories shown · private to your account'}catch(error){list.replaceChildren();status.textContent='Could not load memories: '+error.message}}
  function categoryValue(){return document.getElementById('memoryFilter').value}
  document.getElementById('memoryForm').addEventListener('submit',async event=>{event.preventDefault();save.disabled=true;formStatus.textContent='Saving…';try{const body=JSON.stringify({title:title.value,content:content.value,category:category.value,tags:tags.value.split(',').map(x=>x.trim()).filter(Boolean)});await request(editingId?'/api/v1/memory/'+encodeURIComponent(editingId):'/api/v1/memory',{method:editingId?'PUT':'POST',body});formStatus.textContent=editingId?'Memory updated.':'Memory saved.';resetForm();await load()}catch(error){formStatus.textContent='Save failed: '+error.message}finally{save.disabled=false}});
  cancel.addEventListener('click',resetForm);document.getElementById('memoryRefresh').addEventListener('click',load);document.getElementById('memoryFilter').addEventListener('change',load);
  let searchDelay;document.getElementById('memorySearch').addEventListener('input',()=>{clearTimeout(searchDelay);searchDelay=setTimeout(load,250)});
  await load();
}

function placeholderMarkup(view,icon){return `<section class="recent-panel" style="max-width:760px;min-height:330px;display:grid;place-items:center;text-align:center"><div><div class="empty-symbol" style="font-size:36px">${icon}</div><h3 style="font:600 18px var(--display);margin:10px 0">Coming into focus</h3><p style="max-width:390px;color:#777166;font-size:11px;line-height:1.7">The ${views[view].title.toLowerCase()} interface is being prepared. This section will become active when its backend capability is implemented.</p><span class="status-pending" style="font-size:9px;letter-spacing:1px">NOT CONNECTED YET</span></div></section>`}
function wireChat(){
  const apiBase=API_BASE;
  const form=document.getElementById('chatForm');
  const input=document.getElementById('chatInput');
  const messages=document.getElementById('messages');
  const status=document.getElementById('chatStatus');
  const title=document.getElementById('conversationTitle');
  let activeConversation=activeConversationId;
  let lastAssistantReply='';
  function addBubble(role,text,model){
    const bubble=document.createElement('div');
    bubble.className='message-bubble '+(role==='user'?'user-message':'assistant-message');
    bubble.textContent=text;
    messages.appendChild(bubble);
    if(model){
      const label=document.createElement('small');
      label.className='message-model';label.textContent='MODEL · '+model;
      bubble.appendChild(label);
    }
  }
  async function api(path,options={}){
    const response=await fetch(apiBase+path,{...options,headers:{'Content-Type':'application/json',...(authToken()?{Authorization:'Bearer '+authToken()}:{}),...(options.headers||{})}});
    const data=await response.json().catch(()=>({detail:'The API returned an unreadable response.'}));
    if(!response.ok)throw new Error(data.detail||'Request failed');
    return data;
  }
  async function loadHistory(){await loadSidebarHistory();}
  async function openConversation(id){
    try{
      const data=await api('/api/v1/conversations/'+encodeURIComponent(id));
      activeConversation=id;activeConversationId=id;
      title.textContent=data.conversation.title||'Conversation';
      messages.replaceChildren();
      data.messages.forEach(item=>addBubble(item.role,item.content,item.model));
      await loadHistory();
      messages.scrollTop=messages.scrollHeight;
    }catch(error){notify('Could not load conversation: '+error.message);}
  }
  async function createConversation(){
    try{
      const data=await api('/api/v1/conversations',{method:'POST',body:JSON.stringify({})});
      activeConversation=data.id;activeConversationId=data.id;
      title.textContent=data.title||'New conversation';messages.replaceChildren();
      await loadHistory();input.focus();
    }catch(error){notify('Could not create chat: '+error.message);}
  }
  document.getElementById('newConversation').addEventListener('click',()=>{
    activeConversation=null;activeConversationId=null;createConversation();
  });
  document.getElementById('voiceInput')?.addEventListener('click',()=>{
    const SpeechRecognition=window.SpeechRecognition||window.webkitSpeechRecognition;
    if(!SpeechRecognition){notify('Voice input is not supported by this browser.');return;}
    const recognition=new SpeechRecognition();recognition.lang='sw-TZ';recognition.interimResults=false;
    status.textContent='Listening…';
    recognition.onresult=event=>{input.value=event.results[0][0].transcript;input.focus();status.textContent='Voice captured. Review your message, then send.';};
    recognition.onerror=()=>{status.textContent='Voice input failed. Check microphone permission.';notify('Voice input failed. Check microphone permission.');};
    recognition.onend=()=>{if(status.textContent==='Listening…')status.textContent='';};
    recognition.start();
  });
  document.getElementById('speakReply')?.addEventListener('click',()=>{
    if(!lastAssistantReply){notify('There is no NOVA reply to read yet.');return;}
    if(!('speechSynthesis' in window)){notify('Speech output is not supported by this browser.');return;}
    window.speechSynthesis.cancel();
    const utterance=new SpeechSynthesisUtterance(lastAssistantReply);utterance.lang='sw-TZ';
    status.textContent='Reading the latest NOVA reply aloud…';
    utterance.onend=()=>{status.textContent='';};
    utterance.onerror=()=>{status.textContent='Speech playback could not start.';};
    window.speechSynthesis.speak(utterance);
  });
  form.addEventListener('submit',async event=>{
    event.preventDefault();
    const value=input.value.trim();if(!value)return;
    input.disabled=true;status.textContent='Sending your message…';
    try{
      if(!activeConversation){
        const created=await api('/api/v1/conversations',{method:'POST',body:JSON.stringify({})});
        activeConversation=created.id;activeConversationId=created.id;
        title.textContent=created.title||'New conversation';
      }
      const result=await api('/api/v1/conversations/'+encodeURIComponent(activeConversation)+'/messages',{method:'POST',body:JSON.stringify({message:value})});
      if(!messages.children.length)messages.replaceChildren();
      addBubble('user',value);addBubble('assistant',result.reply,result.model);
      lastAssistantReply=result.reply;input.value='';status.textContent='';
      await loadHistory();
    }catch(error){status.textContent='NOVA could not respond: '+error.message;notify('NOVA could not respond: '+error.message);}
    finally{input.disabled=false;input.focus();messages.scrollTop=messages.scrollHeight;}
  });
  loadHistory().then(()=>{
    if(pendingConversationId){
      const requestedId=pendingConversationId;pendingConversationId=null;
      openConversation(requestedId);
    }
  });
}
document.addEventListener('click',event=>{
  const target=event.target.closest('[data-view]');
  if(target){event.preventDefault();showView(target.dataset.view)}
});
document.getElementById('mobileMenu')?.addEventListener('click',()=>{
  const isOpen=sidebar.classList.toggle('open');
  document.getElementById('sidebarBackdrop')?.classList.toggle('visible',isOpen);
  document.getElementById('mobileMenu')?.setAttribute('aria-expanded',String(isOpen));
});
document.getElementById('sidebarClose')?.addEventListener('click',closeNavigationDrawer);
document.getElementById('sidebarBackdrop')?.addEventListener('click',closeNavigationDrawer);
document.getElementById('sidebarNewChat')?.addEventListener('click',()=>{
  pendingConversationId=null;activeConversationId=null;
  closeNavigationDrawer();showView('chat');
  document.getElementById('newConversation')?.click();
});
document.addEventListener('keydown',event=>{if(event.key==='Escape')closeNavigationDrawer();});
document.querySelector('.profile')?.addEventListener('click',async()=>{
  try{await apiRequest('/api/v1/auth/logout',{method:'POST'});}catch(_){}
  sessionStorage.removeItem('nova_access_token');renderAuth();
});

const globalSearch=document.getElementById('globalSearch');
const searchableViews=Object.entries(views).filter(([key])=>key!=='admin');
function runGlobalSearch(value){
  const query=value.trim().toLowerCase();
  if(!query)return;
  const match=searchableViews.find(([key,item])=>key.includes(query)||item.title.toLowerCase().includes(query));
  if(match){showView(match[0]);globalSearch.value='';}
  else notify('No matching NOVA tool found.');
}
globalSearch?.addEventListener('keydown',event=>{
  if(event.key==='Enter'){event.preventDefault();runGlobalSearch(globalSearch.value);}
  if(event.key==='Escape'){globalSearch.value='';globalSearch.blur();}
});
document.addEventListener('keydown',event=>{
  if((event.ctrlKey||event.metaKey)&&event.key.toLowerCase()==='k'){
    event.preventDefault();globalSearch?.focus();globalSearch?.select();
  }
});

bootAuth();
