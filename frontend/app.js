const pageContent = document.getElementById('pageContent');
const crumb = document.getElementById('crumb');
const toast = document.getElementById('toast');
const navItems = [...document.querySelectorAll('.nav-item')];
const sidebar = document.getElementById('sidebar');
let toastTimer;
const views = {
  home: {title:'Overview'},
  chat: {title:'AI Chat'},
  workbench: {title:'Workbench'},
  documents: {title:'Documents'},
  code: {title:'Code Studio'},
  research: {title:'Research'},
  memory: {title:'Memory'},
  settings: {title:'Settings'}
};
function notify(message){toast.textContent=message;toast.classList.add('show');clearTimeout(toastTimer);toastTimer=setTimeout(()=>toast.classList.remove('show'),2600)}
function showView(view){
  const data=views[view]||views.home;
  navItems.forEach(item=>item.classList.toggle('active',item.dataset.view===view));
  crumb.textContent=data.title;
  sidebar.classList.remove('open');
  if(view==='home'){location.reload();return}
  const descriptions={
    chat:'A focused space for ideas, questions, and problem solving.',
    workbench:'Bring your tasks and tools together in one focused workspace.',
    documents:'Understand your files and turn information into useful answers.',
    code:'Explore code, troubleshoot problems, and shape better software.',
    research:'Explore a topic and organize the questions worth asking.',
    memory:'Your preferences and saved context will live here, under your control.',
    settings:'Manage your workspace, privacy, and connected services.'
  };
  const icons={chat:'✳',workbench:'▦',documents:'▤',code:'⌘',research:'◎',memory:'◈',settings:'⚙'};
  pageContent.innerHTML=`
    <div class="eyebrow"><span class="live-dot"></span> NOVA WORKSPACE</div>
    <div class="welcome-row" style="margin-top:12px"><div><h1>${data.title}<span>.</span></h1><p class="subheading">${descriptions[view]}</p></div></div>
    ${view==='chat'?chatMarkup():view==='workbench'?workbenchMarkup():placeholderMarkup(view,icons[view])}
    <footer class="footer"><span>© 2026 NOVA AI</span><span>BUILT FOR WHAT'S NEXT <i>✦</i></span></footer>`;
  if(view==='chat')wireChat();
}
function chatMarkup(){return `
  <section class="recent-panel" style="min-height:510px;display:flex;flex-direction:column">
    <div class="panel-heading"><div><span class="eyebrow muted">PRIVATE SESSION</span><h3>New conversation</h3></div><span class="status-pending" style="font-size:9px">API CONNECTED</span></div>
    <div id="messages" style="flex:1;display:flex;flex-direction:column;gap:15px;padding:25px 5px;max-width:760px;width:100%;margin:0 auto">
      <div style="text-align:center;margin:auto"><div class="empty-symbol" style="font-size:35px">✳</div><b style="font:600 18px var(--display)">Where should we begin?</b><p style="color:#898ba4;font-size:11px">Ask a question or tell NOVA what you're working on.</p></div>
    </div>
    <form id="chatForm" style="max-width:760px;width:100%;margin:0 auto;background:#171827;border:1px solid rgba(174,180,220,.18);border-radius:12px;padding:10px">
      <textarea id="chatInput" rows="2" placeholder="Message NOVA..." aria-label="Message NOVA" style="width:100%;resize:vertical;background:transparent;border:0;outline:0;color:#f2f2fa;font:12px var(--font);padding:8px"></textarea>
      <div style="display:flex;justify-content:space-between;align-items:center;padding:4px 5px"><span style="font-size:9px;color:#777990">Provider connection required for live AI</span><button class="hero-cta" type="submit">Send message ↗</button></div>
    </form>
  </section>`}
function workbenchMarkup(){return `<div class="capability-grid" style="grid-template-columns:repeat(2,minmax(0,1fr));max-width:720px">${[['documents','▤','Document workspace','Review and understand files.'],['code','⌘','Code workspace','Plan and review software.'],['research','◎','Research workspace','Explore topics and sources.'],['chat','✳','AI conversation','Think through your next idea.']].map(x=>`<button class="cap-card" data-view="${x[0]}"><span class="cap-icon">${x[1]}</span><span class="cap-arrow">↗</span><b>${x[2]}</b><small>${x[3]}</small><span class="cap-line"></span></button>`).join('')}</div>`}
function placeholderMarkup(view,icon){return `<section class="recent-panel" style="max-width:760px;min-height:330px;display:grid;place-items:center;text-align:center"><div><div class="empty-symbol" style="font-size:36px">${icon}</div><h3 style="font:600 18px var(--display);margin:10px 0">Coming into focus</h3><p style="max-width:390px;color:#898ba4;font-size:11px;line-height:1.7">The ${views[view].title.toLowerCase()} interface is being prepared. This section will become active when its backend capability is implemented.</p><span class="status-pending" style="font-size:9px;letter-spacing:1px">NOT CONNECTED YET</span></div></section>`}
function wireChat(){
  const form=document.getElementById('chatForm');
  const input=document.getElementById('chatInput');
  const messages=document.getElementById('messages');
  form.addEventListener('submit',async e=>{
    e.preventDefault();
    const value=input.value.trim();
    if(!value)return;
    const intro=messages.querySelector('div[style*="text-align:center"]');
    if(intro)intro.remove();
    const bubble=document.createElement('div');
    bubble.textContent=value;
    bubble.style.cssText='align-self:flex-end;max-width:85%;background:#292442;border:1px solid #55477f;border-radius:12px 12px 3px 12px;padding:12px 15px;color:#f4f0ff;font-size:12px;white-space:pre-wrap';
    messages.appendChild(bubble);
    input.value='';
    input.disabled=true;
    const response=document.createElement('div');
    response.style.cssText='align-self:flex-start;max-width:85%;background:#171824;border:1px solid rgba(174,180,220,.12);border-radius:3px 12px 12px 12px;padding:12px 15px;color:#b9b9ca;font-size:11px;line-height:1.6;white-space:pre-wrap';
    response.textContent='NOVA is thinking…';
    messages.appendChild(response);
    messages.scrollTop=messages.scrollHeight;
    try{
      const apiBase=(window.NOVA_API_BASE||'http://127.0.0.1:8000').replace(/\/$/,'');
      const result=await fetch(apiBase+'/api/v1/chat',{
        method:'POST',
        headers:{'Content-Type':'application/json'},
        body:JSON.stringify({message:value})
      });
      const data=await result.json().catch(()=>({detail:'The API returned an unreadable response.'}));
      if(!result.ok)throw new Error(data.detail||'NOVA could not complete this request.');
      response.textContent=data.reply;
      const model=document.createElement('div');
      model.textContent='MODEL · '+data.model;
      model.style.cssText='font-size:8px;letter-spacing:1px;color:#777990;margin-top:7px';
      response.appendChild(model);
    }catch(error){
      response.textContent='NOVA could not respond: '+error.message+'\n\nCheck that the backend is running and an AI provider is configured.';
    }finally{
      input.disabled=false;
      input.focus();
      messages.scrollTop=messages.scrollHeight;
    }
  });
}
