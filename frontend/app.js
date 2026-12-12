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
    <div class="panel-heading"><div><span class="eyebrow muted">CONVERSATION SPACE</span><h3 id="conversationTitle">New conversation</h3></div><button id="newConversation" class="hero-cta" type="button">＋ New chat</button></div>
    <div style="display:grid;grid-template-columns:minmax(145px,210px) minmax(0,1fr);gap:16px;flex:1;min-height:390px">
      <aside style="border-right:1px solid rgba(174,180,220,.12);padding:10px 10px 10px 0"><div class="eyebrow muted" style="margin-bottom:12px">HISTORY</div><div id="conversationList" style="display:flex;flex-direction:column;gap:6px"><small style="color:#898ba4">Loading history…</small></div></aside>
      <div style="display:flex;flex-direction:column;min-width:0">
        <div id="messages" style="flex:1;display:flex;flex-direction:column;gap:15px;padding:20px 5px;max-width:760px;width:100%;margin:0 auto;overflow:auto">
          <div style="text-align:center;margin:auto"><div class="empty-symbol" style="font-size:35px">✳</div><b style="font:600 18px var(--display)">Where should we begin?</b><p style="color:#898ba4;font-size:11px">Your conversations will be saved here.</p></div>
        </div>
        <form id="chatForm" style="max-width:760px;width:100%;margin:12px auto 0;background:#171827;border:1px solid rgba(174,180,220,.18);border-radius:12px;padding:10px">
          <textarea id="chatInput" rows="2" placeholder="Message NOVA..." aria-label="Message NOVA" style="width:100%;resize:vertical;background:transparent;border:0;outline:0;color:#f2f2fa;font:12px var(--font);padding:8px"></textarea>
          <div style="display:flex;justify-content:space-between;align-items:center;padding:4px 5px"><span style="font-size:9px;color:#777990">Saved conversation · AI provider required</span><button class="hero-cta" type="submit">Send message ↗</button></div>
        </form>
      </div>
    </div>
  </section>`}
function workbenchMarkup(){return `<div class="capability-grid" style="grid-template-columns:repeat(2,minmax(0,1fr));max-width:720px">${[['documents','▤','Document workspace','Review and understand files.'],['code','⌘','Code workspace','Plan and review software.'],['research','◎','Research workspace','Explore topics and sources.'],['chat','✳','AI conversation','Think through your next idea.']].map(x=>`<button class="cap-card" data-view="${x[0]}"><span class="cap-icon">${x[1]}</span><span class="cap-arrow">↗</span><b>${x[2]}</b><small>${x[3]}</small><span class="cap-line"></span></button>`).join('')}</div>`}
function placeholderMarkup(view,icon){return `<section class="recent-panel" style="max-width:760px;min-height:330px;display:grid;place-items:center;text-align:center"><div><div class="empty-symbol" style="font-size:36px">${icon}</div><h3 style="font:600 18px var(--display);margin:10px 0">Coming into focus</h3><p style="max-width:390px;color:#898ba4;font-size:11px;line-height:1.7">The ${views[view].title.toLowerCase()} interface is being prepared. This section will become active when its backend capability is implemented.</p><span class="status-pending" style="font-size:9px;letter-spacing:1px">NOT CONNECTED YET</span></div></section>`}
function wireChat(){
  const apiBase=(window.NOVA_API_BASE||'http://127.0.0.1:8000').replace(/\/$/,'');
  const form=document.getElementById('chatForm');
  const input=document.getElementById('chatInput');
  const messages=document.getElementById('messages');
  const history=document.getElementById('conversationList');
  const title=document.getElementById('conversationTitle');
  let activeConversation=null;
  function addBubble(role,text,model){
    const bubble=document.createElement('div');
    bubble.textContent=text;
    bubble.style.cssText=role==='user'
      ?'align-self:flex-end;max-width:85%;background:#292442;border:1px solid #55477f;border-radius:12px 12px 3px 12px;padding:12px 15px;color:#f4f0ff;font-size:12px;white-space:pre-wrap'
      :'align-self:flex-start;max-width:85%;background:#171824;border:1px solid rgba(174,180,220,.12);border-radius:3px 12px 12px 12px;padding:12px 15px;color:#b9b9ca;font-size:11px;line-height:1.6;white-space:pre-wrap';
    messages.appendChild(bubble);
    if(model){const label=document.createElement('small');label.textContent='MODEL · '+model;label.style.cssText='display:block;font-size:8px;letter-spacing:1px;color:#777990;margin-top:7px';bubble.appendChild(label)}
  }
  async function api(path,options={}){
    const response=await fetch(apiBase+path,{...options,headers:{'Content-Type':'application/json',...(options.headers||{})}});
    const data=await response.json().catch(()=>({detail:'The API returned an unreadable response.'}));
    if(!response.ok)throw new Error(data.detail||'Request failed');
    return data;
  }
  async function loadHistory(){
    try{
      const data=await api('/api/v1/conversations');
      history.replaceChildren();
      if(!data.conversations.length){const empty=document.createElement('small');empty.textContent='No saved chats yet';empty.style.color='#898ba4';history.appendChild(empty);return}
      data.conversations.forEach(item=>{
        const button=document.createElement('button');
        button.type='button';button.textContent=item.title;
        button.title=item.title;
        button.style.cssText='text-align:left;padding:9px 8px;border:1px solid rgba(174,180,220,.1);border-radius:8px;background:'+(item.id===activeConversation?'#292442':'transparent')+';color:#c9c8d9;font:10px var(--font);overflow:hidden;text-overflow:ellipsis;white-space:nowrap;cursor:pointer';
        button.addEventListener('click',()=>openConversation(item.id));
        history.appendChild(button);
      });
    }catch(error){history.textContent='History unavailable: '+error.message}
  }
  async function openConversation(id){
    try{
      const data=await api('/api/v1/conversations/'+encodeURIComponent(id));
      activeConversation=id;title.textContent=data.conversation.title;
      messages.replaceChildren();
      data.messages.forEach(item=>addBubble(item.role,item.content,item.model));
      await loadHistory();
    }catch(error){notify('Could not load conversation: '+error.message)}
  }
  async function createConversation(){
    try{
      const data=await api('/api/v1/conversations',{method:'POST',body:JSON.stringify({})});
      activeConversation=data.id;title.textContent=data.title;messages.replaceChildren();
      await loadHistory();input.focus();
    }catch(error){notify('Could not create chat: '+error.message)}
  }
  document.getElementById('newConversation').addEventListener('click',createConversation);
  form.addEventListener('submit',async e=>{
    e.preventDefault();
    const value=input.value.trim();if(!value)return;
    input.disabled=true;
    try{
      if(!activeConversation){
        const created=await api('/api/v1/conversations',{method:'POST',body:JSON.stringify({})});
        activeConversation=created.id;title.textContent=created.title;
      }
      const result=await api('/api/v1/conversations/'+encodeURIComponent(activeConversation)+'/messages',{method:'POST',body:JSON.stringify({message:value})});
      if(!messages.children.length)messages.replaceChildren();
      addBubble('user',value);addBubble('assistant',result.reply,result.model);
      input.value='';await loadHistory();
    }catch(error){notify('NOVA could not respond: '+error.message)}
    finally{input.disabled=false;input.focus();messages.scrollTop=messages.scrollHeight}
  });
  loadHistory();
}\n\nCheck that the backend is running and an AI provider is configured.';
    }finally{
      input.disabled=false;
      input.focus();
      messages.scrollTop=messages.scrollHeight;
    }
  });
}
