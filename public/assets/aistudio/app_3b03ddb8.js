const $=s=>document.querySelector(s);
const NAMES=['Do','Do♯','Re','Re♯','Mi','Fa','Fa♯','Sol','Sol♯','La','La♯','Si'];
const nn=m=>NAMES[((m%12)+12)%12]+(Math.floor(m/12)-1);
const hz=m=>Math.round(S.a4*Math.pow(2,(m-69)/12)*10)/10;

// 3 Bandas reales: Zona Cómoda (loC..hiC) + Puente Grave (lo..loC) + Puente Agudo (hiC..hi)
const DEF_V=[
  {short:'Bajos',n:'Barítonos / Bajos',loC:45,hiC:61,lo:40,hi:64,sh:0,lMsg:'Bajo profundo (Puente grave): aire ligero sin hundir barbilla',hMsg:'Barítono (Puente agudo): aligera peso de pecho al pasar Re4'},
  {short:'Tenor',n:'Tenores',loC:48,hiC:65,lo:47,hi:69,sh:0,lMsg:'Tenor (Extensión grave): resonancia frontal sin apretar',hMsg:'Tenor (Puente agudo): redondea hacia /u/–/o/, cero empuje'},
  {short:'Mezzo',n:'Mezzos / Contraltos',loC:57,hiC:73,lo:53,hi:77,sh:12,lMsg:'Contralto verdadera (Puente grave): pecho ligero adelante',hMsg:'Mezzosoprano (Puente agudo): aligera a voz mixta; contraltos descansen si hay tensión'},
  {short:'Sopra.',n:'Sopranos',loC:60,hiC:77,lo:59,hi:84,sh:12,lMsg:'Soprano (Extensión grave): entrada suave en mezcla',hMsg:'Soprano (Puente agudo): boca vertical, aire ágil, cero tensión'}
];
const V=DEF_V.map(v=>({...v}));

const P=[
  {n:'1 · Encendido (brrr)',style:'legato',goal:'Despertar las cuerdas sin choque bajando desde tu centro cómodo.',how:'Haz vibrar los labios («brrr»). Si te cuesta, apoya dos dedos en las mejillas o usa «vvv».',avoid:'No empujes aire en exceso ni aprietes el cuello al bajar.',dGoal:'Aire fluido en 2 tiempos con labios sueltos («brrr» o «vvv»).',dHow:'Vigilar hombros relajados y que nadie empuje volumen abajo.',dAvoid:'Gesto amplio descendente, sin golpes rígidos.',ev:[[[7],1],[[5],1],[[4],1],[[2],1],[[0],2]],sy:['BRRR','BRRR','BRRR','BRRR','BRRR'],tail:2},
  {n:'2 · Resonancia (ming‑oh)',style:'legato',goal:'Conectar la vibración nasal frontal con una vocal abierta y redonda.',how:'Empieza en «ming» sintiendo cosquilleo nasal y abre suave hacia «oh» sin mover la lengua.',avoid:'Evita que el sonido caiga hacia la garganta al abrir.',dGoal:'Mantener la colocación frontal de «ming» al abrir a «oh».',dHow:'Escuchar que Mezzos y Bajos no oscurezcan demasiado la «oh».',dAvoid:'Gesto hacia adelante proyectando en la máscara.',ev:[[[0],1],[[2],1],[[4],1],[[2],1],[[0],2]],sy:['MING','OH','MING','OH','MING'],tail:2},
  {n:'3 · Vocales (uu‑oo‑aa)',style:'sustain',goal:'Unificar el color de todo el coro al pasar de vocal cerrada a abierta.',how:'Canta ligado «uu – oo – aa – oo – uu» manteniendo espacio vertical por dentro.',avoid:'No abras la sonrisa de lado en la «aa».',dGoal:'Buscar un color de coro homogéneo en todas las cuerdas.',dHow:'Corregir si la «aa» suena plana o abierta en exceso.',dAvoid:'Brazos sostenidos indicando línea larga y continua.',ev:[[[0],1.5],[[4],1.5],[[7],1.5],[[4],1.5],[[0],2]],sy:['UU','OO','AA','OO','UU'],tail:2},
  {n:'4 · Staccato (ha‑ha)',style:'stac',goal:'Activar el cierre elástico de las cuerdas y la agilidad del diafragma.',how:'Sílabas cortas y elásticas («ha-ha-ha») dejando entrar aire suave entre notas.',avoid:'No cortes el aire cerrando la garganta con golpes duros.',dGoal:'Rebote abdominal ligero («ha-ha-ha») como risa silenciosa.',dHow:'Cuidar que todo el coro ataque y suelte al mismo tiempo.',dAvoid:'Gesto corto de muñeca marcando cada ataque.',ev:[[[0],1,.38],[[4],1,.38],[[7],1,.38],[[4],1,.38],[[0],1,.55]],sy:['HA','HA','HA','HA','HA'],tail:3},
  {n:'5 · Agilidad (vi‑va)',style:'legato',goal:'Soltar la mandíbula manteniendo la voz adelantada en la máscara.',how:'Usa la «v» para proyectar adelante en toda la escala: «vi‑va‑vi‑va».',avoid:'No tenses la mandíbula ni subas la barbilla arriba.',dGoal:'Dicción ágil en la «v» y mandíbula suelta en la «a».',dHow:'Vigilar que no suban la barbilla al llegar al 5º grado.',dAvoid:'Pulso claro y ágil hacia el centro de la frase.',ev:[[[0],1],[[2],1],[[4],1],[[5],1],[[7],1],[[5],1],[[4],1],[[2],1],[[0],2]],sy:['VI','VA','VI','VA','VI','VA','VI','VA','VI'],tail:2},
  {n:'6 · Octava suave (/u/)',style:'legato',goal:'Unir pecho y cabeza sin quiebre brusco al subir la octava.',how:'Aligera el volumen al saltar arriba con «nu» suave hacia arriba.',avoid:'Nunca grites ni arrastres peso de pecho al agudo.',dGoal:'Pedir al coro aligerar volumen al subir (voz de cabeza / CT).',dHow:'Atender avisos de Puente; nadie debe gritar arriba.',dAvoid:'Mano izquierda pidiendo suavidad arriba.',ev:[[[0],1],[[4],1],[[7],1],[[12],2],[[7],1],[[4],1],[[0],2]],sy:['NU','NU','NU','NO','NU','NU','NU'],tail:3},
  {n:'7 · Empaste coral (1‑3‑5)',style:'sustain',goal:'Afinar 3ª mayor y menor dentro de la armonía coral.',how:'Escucha el piano y ajusta lento en 1 → 3ª M → 5ª → 3ª m → 1.',avoid:'No cantes fuerte; funde tu timbre con el acorde.',dGoal:'Volumen piano (p) para escuchar la afinación justa.',dHow:'Vigilar afinación de la 3ª Mayor frente a la 3ª menor.',dAvoid:'Dirección contenida pidiendo escucha activa.',ev:[[[0],2],[[4],2],[[7],2],[[3],2],[[0],2]],sy:['UU','OO','AA','OO','MM'],tail:2},
  {n:'8 · Lengua suelta (rrr)',style:'legato',goal:'Liberar lengua y mandíbula con vibración semiocluida.',how:'Haz vibrar la punta de la lengua («rrr») contra el paladar.',avoid:'Si te cuesta o tensas el cuello, cambia a «brrr» de labios.',dGoal:'Pedir vibración ligera de lengua sin empujar garganta.',dHow:'Vigilar mandíbula relajada al subir.',dAvoid:'Gesto suave pidiendo ligereza.',ev:[[[0],1],[[4],1],[[7],1],[[4],1],[[0],2]],sy:['RRR','RRR','RRR','RRR','RRR'],tail:2},
  {n:'9 · Cruce de puente (ng)',style:'legato',goal:'Cruzar el passaggio suavemente usando resonancia nasal.',how:'Desliza en «ng» hacia la octava y vuelve bajando volumen arriba.',avoid:'No aumentes el volumen en la nota aguda.',dGoal:'Explicar que el puente se cruza aligerando el aire.',dHow:'Escuchar transición uniforme sin quiebres bruscos.',dAvoid:'Gesto ascendente ligero y redondo.',ev:[[[0],1],[[7],1],[[12],2],[[7],1],[[0],2]],sy:['NG','NG','NG','NG','NG'],tail:3},
  {n:'10 · Vocal redonda (ah‑oh)',style:'legato',goal:'Redondear la vocal al subir para evitar voz plana o abierta.',how:'Empieza en «ah» y redondea gradualmente a «oh» al subir.',avoid:'No abras la boca horizontalmente en el agudo.',dGoal:'Color redondo y cubierto al acercarse al puente agudo.',dHow:'Vigilar especialmente Mezzos y Tenores en el 5º grado.',dAvoid:'Gesto circular indicando redondez vocal.',ev:[[[0],1],[[2],1],[[4],1],[[5],1],[[7],1],[[5],1],[[4],1],[[2],1],[[0],2]],sy:['AH','AH','OH','OH','OH','OH','OH','AH','AH'],tail:2},
  {n:'11 · Regulación de aire',style:'sustain',goal:'Controlar el flujo constante en notas largas sin desafinar.',how:'Sostén cada nota regulando de suave a medio manteniendo la afinación.',avoid:'No aprietes el abdomen al bajar el volumen.',dGoal:'Pedir apoyo constante para que no baje la afinación al hacer piano.',dHow:'Escuchar estabilidad del centro tonal en notas largas.',dAvoid:'Brazos amplios regulando el aire.',ev:[[[0],3],[[4],3],[[7],3],[[4],3],[[0],4]],sy:['UU','OO','UU','OO','UU'],tail:3}
];

const ROUTINES=[
  {id:'exp',n:'Calentamiento rápido',col:'#3b82f6',ico:'<polygon points="13 2 3 14 12 14 11 22 21 10 12 10 13 2"/>',desc:'Encendido SOVT, resonancia y agilidad en zona cómoda.',tags:['SOVT','Resonancia','Agilidad'],steps:[{p:0,bpm:88,steps:7,mode:'ud',lbl:'1. Encendido (brrr)'},{p:1,bpm:92,steps:7,mode:'ud',lbl:'2. Resonancia (ming-oh)'},{p:4,bpm:98,steps:7,mode:'ud',lbl:'3. Agilidad (vi-va)'}]},
  {id:'con',n:'Ensayo completo / Concierto',col:'#0d9488',ico:'<path d="M9 18V5l12-2v13"/><circle cx="6" cy="18" r="3"/><circle cx="18" cy="16" r="3"/>',desc:'Secuencia coral completa hasta el puente y el empaste armónico.',tags:['Completo','5 Fases','Empaste'],steps:[{p:0,bpm:86,steps:7,mode:'ud',lbl:'1. SOVT descendente'},{p:2,bpm:88,steps:7,mode:'ud',lbl:'2. Unificación vocal'},{p:3,bpm:104,steps:7,mode:'ud',lbl:'3. Staccato diafragma'},{p:5,bpm:92,steps:7,mode:'ud',lbl:'4. Octava suave'},{p:6,bpm:74,steps:5,mode:'ud',lbl:'5. Empaste coral'}]},
  {id:'car',n:'Camino al ensayo (SOVT)',col:'#db2777',ico:'<circle cx="12" cy="12" r="9"/><path d="M8 14s1.5 2 4 2 4-2 4-2"/>',desc:'Ejercicios semiocluidos seguros sin fatigar la voz.',tags:['Sin fatiga','Registro medio'],steps:[{p:0,bpm:88,steps:9,mode:'ud',lbl:'1. Labios (brrr)'},{p:1,bpm:90,steps:9,mode:'ud',lbl:'2. Resonancia (ming-oh)'},{p:2,bpm:90,steps:7,mode:'ud',lbl:'3. Vocales puras'}]},
  {id:'agi',n:'Agilidad y cruce de puente',col:'#d97706',ico:'<polyline points="22 12 18 12 15 21 9 3 6 12 2 12"/>',desc:'Diafragma elástico y transición ligera hacia el registro agudo.',tags:['Staccato','Passaggio'],steps:[{p:3,bpm:110,steps:9,mode:'ud',lbl:'1. Staccato ligero'},{p:4,bpm:106,steps:7,mode:'ud',lbl:'2. Escala vi-va'},{p:5,bpm:96,steps:7,mode:'ud',lbl:'3. Octava en /u/'}]}
];

function calcRoutineMins(r){
  let sec=30;r.steps.forEach(s=>{const patB=P[s.p].ev.reduce((a,e)=>a+e[1],0)+(P[s.p].tail||2);sec+=s.steps*(4+patB)*(60/s.bpm)});
  return Math.max(1,Math.round(sec/60))+' min';
}

const S={
  root:50,start:50,playing:false,dir:1,mode:'ud',step:1,bpm:92,p:0,t:null,runId:0,lockPitch:false,
  lit:[[],[],[],[]],timers:[],tb:'pia',bus:null,guide:'m',pre:null,role:'solo',
  a4:440,theme:'auto',cad:true,hap:true,acc:true,tab:'stud',rout:null,rIdx:0,rCnt:0,
  mods:{piano:false,satb:false,ctrl:false},coach:false,coachMode:'cr',tuneNote:53,pedOpen:false,
  satbOn:[true,true,true,true],bridge:false,dirMsg:'',dirCls:''
};
const LO=36,HI=84,W=36,KH=124,keys={},pos={},ptrRel=new Map(),ST=[];
let ctx,master,wet,waves,guard,lastF=null,nf=0,wl=null,litPrev=new Set(),rkPrev=[];
let mic=null,micToken=0,coachListen=false,coachSamples=[];
let animId=0,animSt={active:false,tp:0,t0:0,tSing:0,bt:.65,po:0,tot:8,ev:[],sh:0,cr:false};
let tunerHist=[],rTest=null,toastTm=null,tunerDemoTm=null,coachDemoTm=null,tunerSmooth=0,previewRoutine=null;

const ext=()=>{const f=P[S.p].ev.flatMap(e=>e[0]);return[Math.min(...f),Math.max(...f)]};
const effLo=v=>S.bridge?v.lo:v.loC;
const effHi=v=>S.bridge?v.hi:v.hiC;
const fits=(v,r)=>{const[a,b]=ext();return r+v.sh+a>=effLo(v)&&r+v.sh+b<=effHi(v)};
function zoneOf(v,r){
  if(!fits(v,r))return 'out';
  const[a,b]=ext();
  if(r+v.sh+a<v.loC)return 'lowBridge';
  if(r+v.sh+b>v.hiC)return 'hiBridge';
  return 'ok';
}
const anyFit=r=>{
  if(S.role==='dir'||S.mods.satb)return V.some((v,i)=>S.satbOn[i]&&fits(v,r));
  if(S.role==='solo')return S.guide==='w'?(fits(V[2],r)||fits(V[3],r)):(fits(V[0],r)||fits(V[1],r));
  return fits(V[+S.role],r);
};
function comfortRoot(){
  const[a,b]=ext();let v=V[1];
  if(S.role==='dir'||S.mods.satb){const idx=S.satbOn.findIndex(Boolean);v=V[idx>=0?idx:1]}
  else if(S.role==='solo')v=S.guide==='w'?V[2]:V[1];else v=V[+S.role];
  const loR=v.loC-v.sh-a,hiR=v.hiC-v.sh-b;
  if(loR>hiR)return Math.max(LO,Math.min(HI,v.lo-v.sh-a));
  return Math.max(LO,Math.min(HI,loR+Math.round((hiR-loR)*.35)));
}
const activeSh=()=>{
  if(S.role==='dir'||S.mods.satb){
    const men=(S.satbOn[0]&&fits(V[0],S.root))||(S.satbOn[1]&&fits(V[1],S.root));
    const wom=(S.satbOn[2]&&fits(V[2],S.root))||(S.satbOn[3]&&fits(V[3],S.root));
    if(S.guide==='w'&&wom)return 12;if(S.guide==='m'&&men)return 0;
    if(S.guide==='b')return men?0:12;return wom&&!men?12:0;
  }
  return S.role==='solo'?(S.guide==='w'?12:0):V[+S.role].sh;
};
const isB=m=>[1,3,6,8,10].includes(m%12);
const cl=m=>pos[Math.max(LO,Math.min(HI,m))];
const iOS=/iP(hone|ad|od)/.test(navigator.userAgent)||(navigator.platform==='MacIntel'&&navigator.maxTouchPoints>1);
const buzz=(ms=10)=>{try{if(S.hap&&navigator.vibrate)navigator.vibrate(ms)}catch(e){}};
function msg(t){const el=$('#toast');clearTimeout(toastTm);if(!t){el.classList.remove('on');return}el.textContent=t;el.classList.add('on');toastTm=setTimeout(()=>el.classList.remove('on'),4500)}
window.addEventListener('error',ev=>{if(ev&&ev.message==='Script error.')return;try{msg('Audio listo.')}catch(e){}});
window.addEventListener('unhandledrejection',()=>{});

const KEY='coral-v9';
function save(){try{localStorage.setItem(KEY,JSON.stringify({bpm:S.bpm,p:S.p,tb:S.tb,step:S.step,mode:S.mode,rg:V.map(v=>[v.lo,v.hi]),rv:$('#rv').value,gd:S.guide,ap:$('#ap').checked,cad:S.cad,hap:S.hap,acc:S.acc,role:S.role,a4:S.a4,theme:S.theme,mods:S.mods,ped:S.pedOpen,satbOn:S.satbOn,bridge:S.bridge,onb:1}))}catch(e){}}
function load(){try{
  const d=JSON.parse(localStorage.getItem(KEY)||'null');if(!d){$('#onb').hidden=false;return}
  if(d.bpm>=56&&d.bpm<=152)S.bpm=d.bpm;if(P[d.p])S.p=d.p;
  if(['pia','ep','voc'].includes(d.tb))S.tb=d.tb;if(d.rv==='dry'||d.rv==='room')$('#rv').value=d.rv;
  if(d.step===1||d.step===2)S.step=d.step;if(['up','down','ud'].includes(d.mode))S.mode=d.mode;
  if(Array.isArray(d.rg))d.rg.forEach((r,i)=>{if(V[i]&&r&&r[0]>=LO&&r[1]<=88&&r[0]<r[1]){V[i].lo=r[0];V[i].hi=r[1]}});
  if(['m','w','b'].includes(d.gd))S.guide=d.gd;if(['solo','dir','0','1','2','3'].includes(String(d.role)))S.role=String(d.role);
  if([440,442,432].includes(d.a4))S.a4=d.a4;if(['auto','light','dark'].includes(d.theme))S.theme=d.theme;
  if(d.mods)S.mods={piano:!!d.mods.piano,satb:!!d.mods.satb,ctrl:!!d.mods.ctrl};
  if(Array.isArray(d.satbOn)&&d.satbOn.some(Boolean))S.satbOn=d.satbOn.map(Boolean);
  S.bridge=!!d.bridge;S.cad=d.cad!==false;S.hap=d.hap!==false;S.acc=d.acc!==false;S.pedOpen=!!d.ped;
  $('#ap').checked=d.ap!==false;$('#cad').checked=S.cad;$('#hap').checked=S.hap;
  if(!d.onb)$('#onb').hidden=false;
}catch(e){}}                                                         
function setRev(){if(wet)wet.gain.value=$('#rv').value==='room'?.18:0}
function ac(){
  const AC=window.AudioContext||window.webkitAudioContext;if(!AC)throw new Error('sin audio');
  if(!ctx){
    ctx=new AC();
    ctx.onstatechange=()=>{if(ctx&&ctx.state==='interrupted'&&S.playing)halt('Audio interrumpido.',true)};
    const hp=ctx.createBiquadFilter();hp.type='highpass';hp.frequency.value=85;hp.Q.value=.6;
    const bodyCut=ctx.createBiquadFilter();bodyCut.type='lowshelf';bodyCut.frequency.value=160;bodyCut.gain.value=-2.5;
    const smooth=ctx.createBiquadFilter();smooth.type='lowpass';smooth.frequency.value=5200;smooth.Q.value=.6;
    guard=ctx.createDynamicsCompressor();
    guard.threshold.value=-6;guard.knee.value=10;guard.ratio.value=3;guard.attack.value=.040;guard.release.value=.25;
    master=ctx.createGain();master.gain.value=.38;
    master.connect(hp);hp.connect(bodyCut);bodyCut.connect(smooth);smooth.connect(guard);guard.connect(ctx.destination);
    const cv=ctx.createConvolver();cv.normalize=false;
    const len=Math.floor(ctx.sampleRate*1.25),ir=ctx.createBuffer(2,len,ctx.sampleRate),pre=Math.floor(ctx.sampleRate*.020);
    for(let ch=0;ch<2;ch++){
      const d=ir.getChannelData(ch);let lp=0,sumSq=0;
      for(let i=pre;i<len;i++){
        const env=Math.pow(1-(i-pre)/(len-pre),3.2)*(1-Math.exp(-(i-pre)/220));
        lp=lp*.76+(Math.random()*2-1)*.24;d[i]=lp*env;sumSq+=d[i]*d[i];
      }
      const scale=sumSq>0?.11/Math.sqrt(sumSq/len):0;
      for(let i=pre;i<len;i++)d[i]*=scale;
    }
    cv.buffer=ir;wet=ctx.createGain();smooth.connect(cv);cv.connect(wet);wet.connect(guard);setRev();
    const mk=a=>ctx.createPeriodicWave(new Float32Array(a.length+1),Float32Array.from([0,...a]),{disableNormalization:false});
    waves={
      pia:[mk([1,.48,.24,.12,.06,.03]),mk([.78,.85,.36,.16,.07,.02])],
      ep:[mk([1,.14,.03,.01]),mk([.85,1,.14,.03])],
      voc:[mk([1,.38,.44,.14,.07,.02]),mk([.76,1,.36,.24,.09,.03])]
    };
  }
  if(ctx.state!=='running'){try{const p=ctx.resume();if(p&&p.catch)p.catch(()=>{})}catch(e){}}
}

function playVoiceNode(m,t,d,v,dest,isPad){
  const g=ctx.createGain(),f=S.a4*Math.pow(2,(m-69)/12);
  const lp=ctx.createBiquadFilter();lp.type='lowpass';lp.Q.value=.7;
  const startCut=isPad?680:(S.tb==='ep'?1400:(S.tb==='voc'?1100:Math.min(3400,Math.max(750,f*5.2))));
  const endCut=isPad?360:(S.tb==='ep'?480:(S.tb==='voc'?780:Math.max(280,f*1.5)));
  lp.frequency.setValueAtTime(startCut,t);lp.frequency.exponentialRampToValueAtTime(endCut,t+Math.min(.75,d*.8));
  const tbKey=isPad?'ep':S.tb,wv=waves[tbKey][f<250?1:0];
  const o1=ctx.createOscillator(),o2=ctx.createOscillator(),g1=ctx.createGain(),g2=ctx.createGain();
  g1.gain.value=.5;g2.gain.value=.5;o1.setPeriodicWave(wv);o2.setPeriodicWave(wv);
  o1.frequency.setValueAtTime(f,t);o2.frequency.setValueAtTime(f,t);
  o1.detune.setValueAtTime(-1.8,t);o2.detune.setValueAtTime(1.8,t);
  const nodes=[o1,o2];
  if(tbKey==='voc'&&!isPad){
    const lfo=ctx.createOscillator(),lg=ctx.createGain();
    lfo.frequency.value=5.2;lg.gain.setValueAtTime(0,t);lg.gain.linearRampToValueAtTime(5.5,t+.32);
    lfo.connect(lg);lg.connect(o1.detune);lg.connect(o2.detune);lfo.start(t);lfo.stop(t+d+.3);nodes.push(lfo);
  }
  const att=isPad?.055:(tbKey==='voc'?.06:.012);
  g.gain.setValueAtTime(.0001,t);g.gain.linearRampToValueAtTime(v,t+att);
  if(tbKey==='pia'&&!isPad)g.gain.exponentialRampToValueAtTime(v*.38,t+Math.min(d,1.0));
  else g.gain.setValueAtTime(v*.80,t+Math.max(att+.02,d-.06));
  g.gain.exponentialRampToValueAtTime(.0004,t+d+.25);
  o1.connect(g1);o2.connect(g2);g1.connect(lp);g2.connect(lp);lp.connect(g);g.connect(dest);
  o1.start(t);o2.start(t+.002);o1.stop(t+d+.30);o2.stop(t+d+.30);return nodes;
}
function tone(m,t,d,v,dest,isPad){playVoiceNode(m,t,d,v,dest,isPad)}
function hold(ns){
  ac();const t=ctx.currentTime,g=ctx.createGain(),os=[];let done=false;
  g.gain.setValueAtTime(.0001,t);g.gain.linearRampToValueAtTime(.22/Math.sqrt(ns.length),t+.02);g.connect(master);
  ns.forEach(m=>os.push(...playVoiceNode(m,t,6,1,g,false)));
  return()=>{
    if(done)return;done=true;
    const n=ctx.currentTime;g.gain.cancelScheduledValues(n);g.gain.setValueAtTime(Math.max(g.gain.value,.0005),n);g.gain.exponentialRampToValueAtTime(.0001,n+.18);
    os.forEach(o=>{try{o.stop(n+.22)}catch(e){}});
  };
}
const releaseAll=()=>{ptrRel.forEach(r=>r());ptrRel.clear()};
function cancelPat(){
  clearTimeout(S.t);S.timers.forEach(clearTimeout);S.timers=[];animSt.active=false;coachListen=false;
  if(S.bus&&ctx){
    const b=S.bus,n=ctx.currentTime;S.bus=null;
    try{b.gain.cancelScheduledValues(n);b.gain.setValueAtTime(Math.max(.0001,b.gain.value),n);b.gain.linearRampToValueAtTime(0,n+.05)}catch(e){}
    setTimeout(()=>{try{b.disconnect()}catch(e){}},320);
  }
  S.lit=[[],[],[],[]];paintLit();setCue('Toca para empezar','idle');setDots(-1);drawMel();
}
function setDots(idx){document.querySelectorAll('#beatDots i').forEach((d,i)=>d.classList.toggle('on',idx>=0&&i<=idx))}
function setCue(txt,mode){
  $('#cueSub').textContent=txt;
  const h=$('#halo');h.classList.toggle('breath',mode==='breath');h.classList.toggle('sing',mode==='sing');h.classList.toggle('listen',mode==='listen');
}
function updateMedia(){
  if(!('mediaSession' in navigator))return;
  try{
    navigator.mediaSession.metadata=new MediaMetadata({title:P[S.p].n,artist:`VocalCor · ${nn(S.root+activeSh())}`,album:S.rout?S.rout.n:'Ejercicios'});
    navigator.mediaSession.playbackState=S.playing?'playing':'paused';
    navigator.mediaSession.setActionHandler('play',()=>{if(!S.playing)toggle()});
    navigator.mediaSession.setActionHandler('pause',()=>{if(S.playing)halt('',true)});
    navigator.mediaSession.setActionHandler('nexttrack',()=>go(1));
    navigator.mediaSession.setActionHandler('previoustrack',()=>go(-1));
  }catch(e){}
}

function playPat(){
  try{ac()}catch(e){msg('Audio web no disponible.');return -1}
  wake();cancelPat();const id=++S.runId;
  const act=V.map((v,i)=>S.satbOn[i]&&fits(v,S.root)),men=act[0]||act[1],wom=act[2]||act[3],lay=[];
  if(S.role==='dir'||S.mods.satb){
    if(S.guide==='b'){if(men)lay.push(0);if(wom)lay.push(12)}
    else{const want=S.guide==='m'?0:12,have=want?wom:men;lay.push(have?want:(want?0:12))}
  }else lay.push(activeSh());

  const bus=ctx.createGain();bus.connect(master);S.bus=bus;
  const bt=60/S.bpm,lead=ctx.state==='running'?.06:.24,pre=S.pre;S.pre=null;
  const patObj=P[S.p],patB=patObj.ev.reduce((a,e)=>a+e[1],0),tailB=patObj.tail||2;
  const tp=ctx.currentTime+lead,polyDiv=Math.sqrt(Math.max(1,lay.length));
  let poB=0;
  if(pre!=null){
    poB=4;
    if(S.cad){
      const sh=lay[0];let b0=pre+sh;while(b0<48)b0+=12;let b1=S.root+sh;while(b1<48)b1+=12;
      [0,7].forEach(iv=>tone(b0+iv,tp,bt*.9,.08,bus,true));[-5,2,5].forEach(iv=>tone(b1+iv,tp+bt,bt*.9,.08,bus,true));
      [0,7,12].forEach(iv=>tone(b1+iv,tp+2*bt,bt*1.5,.09,bus,true));
    }else lay.forEach(sh=>{tone(pre+sh,tp,bt*.9,.18/polyDiv,bus,false);tone(S.root+sh,tp+2*bt,bt*1.5,.20/polyDiv,bus,false)});
    S.timers.push(setTimeout(()=>{if(id===S.runId){setCue('Respira… 1','breath');setDots(0);S.lit=V.map((v,i)=>(S.satbOn[i]&&fits(v,S.root))?[S.root+v.sh]:[]);paintLit()}},(lead+2*bt)*1000));
    S.timers.push(setTimeout(()=>{if(id===S.runId){setCue('Respira… 2','breath');setDots(1)}},(lead+3*bt)*1000));
  }else{
    poB=2;const sh=lay[0];let base=S.root+sh-12;while(base<48)base+=12;
    [0,7].forEach(iv=>tone(base+iv,tp,bt*1.6,.09,bus,true));
    S.timers.push(setTimeout(()=>{if(id===S.runId){setCue('Respira… 1','breath');setDots(0)}},lead*1000));
    S.timers.push(setTimeout(()=>{if(id===S.runId){setCue('Respira… 2','breath');setDots(1)}},(lead+bt)*1000));
  }
  const po=poB*bt,t0=tp+po;let off=0;const evList=[],sy=patObj.sy||[],isCR=S.coach&&S.coachMode==='cr';
  if(S.acc){let base=S.root+lay[0]-12;while(base<48)base+=12;[0,7].forEach(iv=>tone(base+iv,t0,patB*bt*.95,isCR?.05:.06,bus,true))}
  patObj.ev.forEach(([ns,b,stac],idx)=>{
    const dur=(stac||b*.90)*bt;
    lay.forEach(sh=>ns.forEach(n=>tone(S.root+sh+n,t0+off*bt,dur,(.20/Math.sqrt(ns.length))/polyDiv,bus,false)));
    const lit=V.map((v,i)=>act[i]?ns.map(n=>S.root+v.sh+n):[]);
    S.timers.push(setTimeout(()=>{if(id!==S.runId)return;setDots(-1);S.lit=lit;paintLit();if(sy[idx])$('#sylBig').textContent=sy[idx];setCue(isCR?'Escucha':'Canta','sing')},(lead+po+off*bt)*1000));
    evList.push({ns,st:off,dur:b,syl:sy[idx]||''});off+=b;
  });
  if(S.coach&&!isCR){
    S.timers.push(setTimeout(()=>{if(id===S.runId){coachSamples=[];coachListen=true;$('#coachBar').className='coach-bar';$('#coachTxt').textContent='Escuchando tu voz…'}},(lead+po)*1000));
    S.timers.push(setTimeout(()=>{if(id===S.runId){coachListen=false;summarizeCoach()}},(lead+po+off*bt)*1000));
  }
  let totalAfterB=off+tailB,tSing=t0;
  if(isCR){
    const breathB=2,tBreath=t0+off*bt;tSing=tBreath+breathB*bt;
    S.timers.push(setTimeout(()=>{if(id===S.runId){S.lit=[[],[],[],[]];paintLit();setCue('Respira… 1','breath');setDots(0)}},(lead+po+off*bt)*1000));
    S.timers.push(setTimeout(()=>{if(id===S.runId){setCue('Respira… 2','breath');setDots(1)}},(lead+po+(off+1)*bt)*1000));
    let base=S.root+lay[0]-12;while(base<48)base+=12;tone(base,tSing,bt*.8,.05,bus,true);
    evList.forEach((ev,idx)=>{S.timers.push(setTimeout(()=>{if(id===S.runId){setDots(-1);if(sy[idx])$('#sylBig').textContent=sy[idx];setCue('¡Canta!','listen')}},(lead+po+(off+breathB+ev.st)*bt)*1000))});
    S.timers.push(setTimeout(()=>{if(id===S.runId){coachSamples=[];coachListen=true;$('#coachBar').className='coach-bar';$('#coachTxt').textContent='Tu turno: sigue la línea'}},(lead+po+(off+breathB)*bt)*1000));
    S.timers.push(setTimeout(()=>{if(id===S.runId){coachListen=false;summarizeCoach();$('#sylBig').textContent=sy[0]||'BRRR';setCue(S.playing?'Siguiente…':'Toca para empezar','idle')}},(lead+po+(off+breathB+off)*bt)*1000));
    totalAfterB=off+breathB+off+tailB;
  }else{
    S.timers.push(setTimeout(()=>{if(id===S.runId){S.lit=[[],[],[],[]];paintLit();$('#sylBig').textContent=sy[0]||'BRRR';setCue(S.playing?'Siguiente…':'Toca para empezar','idle')}},(lead+po+off*bt)*1000));
  }
  S.timers.push(setTimeout(()=>{if(id===S.runId){animSt.active=false;drawMel()}},(lead+po+totalAfterB*bt)*1000));
  animSt={active:true,tp,t0,tSing,bt,po,ev:evList,tot:off,sh:lay[0]||0,cr:isCR};
  startAnims();updateMedia();return(lead+po+totalAfterB*bt)*1000;
}function summarizeCoach(){
  if(!coachSamples.length){$('#coachBar').className='coach-bar';$('#coachTxt').textContent='No detecté voz clara (canta más cerca)';return}
  const okCnt=coachSamples.filter(s=>Math.abs(s.diff)<=.35).length,pct=Math.round((okCnt/coachSamples.length)*100);
  const avgDiff=coachSamples.reduce((a,s)=>a+s.diff,0)/coachSamples.length;
  let hint='¡Excelente afinación!';
  if(pct<80)hint=Math.abs(avgDiff)>.6?(avgDiff>0?'Tendencia a quedar agudo':'Tendencia a quedar un poco bajo'):'Buen camino, aire estable';
  $('#coachBar').className='coach-bar '+(pct>=75?'ok':'up');$('#coachTxt').textContent=`Frase: ${pct}% afinado · ${hint}`;
}

function startAnims(){
  cancelAnimationFrame(animId);
  const step=()=>{drawMel();if(animSt.active&&ctx&&ctx.state==='running')animId=requestAnimationFrame(step)};
  animId=requestAnimationFrame(step);
}
function drawMel(){
  const cv=$('#mel');if(!cv)return;const w=cv.clientWidth;if(!w)return;
  const dpr=Math.min(window.devicePixelRatio||1,2),h=122;
  if(cv.width!==Math.round(w*dpr)){cv.width=Math.round(w*dpr);cv.height=Math.round(h*dpr)}
  const g=cv.getContext('2d');g.setTransform(dpr,0,0,dpr,0,0);g.clearRect(0,0,w,h);
  const cs=getComputedStyle(document.documentElement),col=cs.getPropertyValue('--vc').trim()||cs.getPropertyValue('--acc').trim();
  const cMut=cs.getPropertyValue('--mut').trim(),cLn=cs.getPropertyValue('--lns').trim(),cInk=cs.getPropertyValue('--ink').trim(),cOk=cs.getPropertyValue('--ok').trim(),cAmb=cs.getPropertyValue('--amb').trim();

  g.strokeStyle=cLn;g.lineWidth=1;[.22,.5,.78].forEach(r=>{g.beginPath();g.moveTo(12,h*r);g.lineTo(w-12,h*r);g.stroke()});
  const patObj=P[S.p],evs=patObj.ev,sy=patObj.sy||[],tot=evs.reduce((a,e)=>a+e[1],0),stStyle=patObj.style||'legato';
  const allN=evs.flatMap(e=>e[0]),minN=Math.min(0,...allN),maxN=Math.max(7,...allN),span=Math.max(5,maxN-minN);
  const padX=26,uw=w-padX*2,pts=[];let off=0,peakIdx=0;
  evs.forEach(([ns,b],i)=>{
    const avg=ns.reduce((a,x)=>a+x,0)/ns.length;
    if(avg>evs[peakIdx][0][0])peakIdx=i;
    const x=padX+((off+b*.5)/tot)*uw,y=h-28-((avg-minN)/span)*(h-56),wSeg=Math.max(16,(b/tot)*uw-6);
    pts.push({x,y,wSeg,st:off,dur:b,syl:sy[i]||'',avg});off+=b;
  });
  if(stStyle==='legato'&&pts.length>1){
    const grad=g.createLinearGradient(0,12,0,h-20);grad.addColorStop(0,col);grad.addColorStop(1,'transparent');
    g.save();g.globalAlpha=.14;g.fillStyle=grad;g.beginPath();g.moveTo(pts[0].x,h-20);
    pts.forEach((p,i)=>{if(i===0)g.lineTo(p.x,p.y);else{const prev=pts[i-1],cx=(prev.x+p.x)/2;g.bezierCurveTo(cx,prev.y,cx,p.y,p.x,p.y)}});
    g.lineTo(pts[pts.length-1].x,h-20);g.closePath();g.fill();g.restore();
    g.strokeStyle=col;g.globalAlpha=.45;g.lineWidth=3;g.lineCap='round';g.beginPath();
    pts.forEach((p,i)=>{if(i===0)g.moveTo(p.x,p.y);else{const prev=pts[i-1],cx=(prev.x+p.x)/2;g.bezierCurveTo(cx,prev.y,cx,p.y,p.x,p.y)}});
    g.stroke();g.globalAlpha=1;
  }
  let curB=-99,inSing=false;
  if(animSt.active&&ctx){
    const now=ctx.currentTime;
    if(animSt.cr&&now>=animSt.tSing){curB=(now-animSt.tSing)/animSt.bt;inSing=true}
    else if(!animSt.cr&&now>=animSt.t0){curB=(now-animSt.t0)/animSt.bt;inSing=S.coach}
    else if(now>=animSt.t0){curB=(now-animSt.t0)/animSt.bt}
  }
  const sh=animSt.active?animSt.sh:activeSh();
  pts.forEach((p,i)=>{
    const act=animSt.active&&curB>=p.st&&curB<p.st+p.dur;
    if(act){const prog=(curB-p.st)/p.dur;g.strokeStyle=inSing?cOk:col;g.globalAlpha=Math.max(0,.65*(1-prog));g.lineWidth=2.5;g.beginPath();g.arc(p.x,p.y,10+prog*12,0,Math.PI*2);g.stroke();g.globalAlpha=1}
    if(stStyle==='sustain'){
      g.fillStyle=act?(inSing?cOk:col):cs.getPropertyValue('--sf').trim();g.strokeStyle=inSing?cOk:col;g.lineWidth=2.5;
      g.beginPath();g.roundRect?g.roundRect(p.x-p.wSeg/2,p.y-6,p.wSeg,12,6):g.rect(p.x-p.wSeg/2,p.y-6,p.wSeg,12);g.fill();if(!act)g.stroke();
    }else{
      const r=stStyle==='stac'?(act?7.5:4.8):(act?9.5:6.5);
      g.fillStyle=act?(inSing?cOk:col):cs.getPropertyValue('--sf').trim();g.strokeStyle=inSing?cOk:col;g.lineWidth=act?0:2.2;
      g.beginPath();g.arc(p.x,p.y,r,0,Math.PI*2);g.fill();if(!act)g.stroke();
    }
    if(i===0||i===peakIdx||act){
      g.fillStyle=act?cInk:cMut;g.font='700 9px system-ui,sans-serif';g.textAlign='center';
      g.fillText(nn(Math.round(S.root+sh+p.avg)),p.x,Math.max(11,p.y-11));
    }
    g.fillStyle=act?cInk:cMut;g.font=(act?'700 10.5px':'600 9.5px')+' system-ui,sans-serif';g.textAlign='center';g.fillText(p.syl,p.x,h-6);
  });
  if(coachSamples.length>1){
    g.lineWidth=3;g.lineCap='round';g.lineJoin='round';
    for(let i=1;i<coachSamples.length;i++){
      const s0=coachSamples[i-1],s1=coachSamples[i];if(s1.beat-s0.beat>1.2)continue;
      const x0=padX+(s0.beat/tot)*uw,x1=padX+(s1.beat/tot)*uw;
      const y0=Math.max(8,Math.min(h-20,h-28-((s0.rel-minN)/span)*(h-56))),y1=Math.max(8,Math.min(h-20,h-28-((s1.rel-minN)/span)*(h-56)));
      g.strokeStyle=Math.abs(s1.diff)<=.35?cOk:cAmb;g.beginPath();g.moveTo(x0,y0);g.lineTo(x1,y1);g.stroke();
    }
  }
  if(animSt.active&&ctx&&ctx.currentTime<animSt.t0){
    const pct=Math.max(0,Math.min(1,(ctx.currentTime-animSt.tp)/Math.max(.1,animSt.po)));
    g.fillStyle=col;g.fillRect(0,h-3,w*pct,3);
  }
}

async function wake(){try{if('wakeLock' in navigator&&!wl){wl=await navigator.wakeLock.request('screen');wl.addEventListener('release',()=>{wl=null})}}catch(e){}}
document.addEventListener('visibilitychange',()=>{if(document.hidden){releaseAll();micOff();if(S.playing)halt('Pausado al salir.',true)}else{wake();if(ctx&&ctx.state!=='running'){try{ctx.resume()}catch(e){}}}});
window.addEventListener('blur',releaseAll);window.addEventListener('pagehide',releaseAll);
if(iOS)document.addEventListener('pointerdown',()=>{try{const a=new Audio('data:audio/wav;base64,UklGRiQAAABXQVZFZm10IBAAAAABAAEAESsAABErAAABAAgAZGF0YQAAAAA=');a.loop=true;const p=a.play();if(p&&p.catch)p.catch(()=>{})}catch(e){}},{once:true});
document.addEventListener('pointerdown',()=>{try{ac()}catch(e){}},{once:true});

function computeDirAlert(prevAct,newAct,revDown){
  if(revDown){S.dirMsg='⬇ Tope alcanzado · Comienza el descenso';S.dirCls='warn';return}
  const hiBr=V.find((v,i)=>S.satbOn[i]&&newAct[i]&&zoneOf(v,S.root)==='hiBridge');
  const loBr=V.find((v,i)=>S.satbOn[i]&&newAct[i]&&zoneOf(v,S.root)==='lowBridge');
  if(hiBr){S.dirMsg=`🌉 ${hiBr.hMsg}`;S.dirCls='warn';return}
  if(loBr){S.dirMsg=`🌉 ${loBr.lMsg}`;S.dirCls='warn';return}
  const stopped=V.filter((_,i)=>S.satbOn[i]&&prevAct[i]&&!newAct[i]).map(v=>v.short);
  const entered=V.filter((_,i)=>S.satbOn[i]&&!prevAct[i]&&newAct[i]).map(v=>v.short);
  const still=V.filter((_,i)=>S.satbOn[i]&&newAct[i]).map(v=>v.short);
  const nextR=S.root+S.dir*S.step;
  if(!S.bridge&&!anyFit(nextR)&&still.length){S.dirMsg='✓ Tope cómodo · Toca «+ Puente» para extensión completa';S.dirCls='enter';return}
  if(stopped.length){S.dirMsg=`✋ ${stopped.join(' y ')} descansan · Siguen: ${still.join(', ')}`;S.dirCls='stop'}
  else if(entered.length){S.dirMsg=`▶ Entran ${entered.join(' y ')}`;S.dirCls='enter'}
  else if(still.length===1){S.dirMsg=`🎯 Ensayo seccional: Solo ${still[0]}`;S.dirCls=''}
  else{S.dirMsg=`● Zona cómoda: ${still.join(', ')}`;S.dirCls=''}
}

function run(){if(!S.playing)return;const d=playPat(),myId=S.runId;if(d<0)return halt('',true);S.t=setTimeout(()=>{if(S.playing&&S.runId===myId)adv()},d)}
function halt(m,hard){S.playing=false;++S.runId;clearTimeout(S.t);if(hard)cancelPat();if(m)msg(m);paint();updateMedia()}
function adv(){
  if(!S.playing)return;
  if(S.rout){
    S.rCnt++;const step=S.rout.steps[S.rIdx];
    if(S.rCnt>=step.steps){
      S.rIdx++;if(S.rIdx>=S.rout.steps.length){const nm=S.rout.n;stopRoutine();return halt(`Rutina «${nm}» completada.`,true)}
      applyRoutineStep(S.rout.steps[S.rIdx],S.root);paint();run();return;
    }
  }
  if(S.lockPitch){S.pre=null;paint();run();return}
  const prevAct=V.map((v,i)=>S.satbOn[i]&&fits(v,S.root));
  let n=S.root+S.dir*S.step,revDown=false;
  if(S.dir>0&&!anyFit(n)){
    if(S.mode!=='ud')return halt('Recorrido terminado: fin de registro.');
    S.dir=-1;n=S.root-S.step;revDown=true;if(n<S.start)return halt('Recorrido terminado.');
  }else if(S.dir<0&&(!anyFit(n)||(S.mode==='ud'&&n<S.start)))return halt('Recorrido terminado.');
  const prev=S.root;S.root=n;if($('#ap').checked)S.pre=prev;
  const newAct=V.map((v,i)=>S.satbOn[i]&&fits(v,S.root));
  computeDirAlert(prevAct,newAct,revDown);paint();run();
}
function toggle(){buzz();if(S.playing)return halt('',true);if(!anyFit(S.root))return msg('Ninguna voz activa alcanza esta nota.');S.playing=true;S.start=S.root;S.dir=S.mode==='down'?-1:1;const act=V.map((v,i)=>S.satbOn[i]&&fits(v,S.root));computeDirAlert(act,act,false);paint();run()}
function once(){buzz();if(!anyFit(S.root))return msg('Ninguna voz activa alcanza esta nota.');clearTimeout(S.t);S.playing=false;paint();playPat()}
function setRoot(r,pre){
  const prevAct=V.map((v,i)=>S.satbOn[i]&&fits(v,S.root));S.root=Math.max(LO,Math.min(HI,r));
  if(pre!=null&&pre!==S.root&&$('#ap').checked)S.pre=pre;
  computeDirAlert(prevAct,V.map((v,i)=>S.satbOn[i]&&fits(v,S.root)),false);
  if(S.playing){clearTimeout(S.t);paint();run()}else once();
}
function go(d){buzz();const n=S.root+d*S.step;if(!anyFit(n))return msg(d>0?'Fin de rango superior. Activa «+ Puente» si desean subir más.':'Fin de rango inferior. Activa «+ Puente» para graves.');setRoot(n,S.root)}
function openRoutinePreview(r){
  buzz();previewRoutine=r;$('#routListView').hidden=true;$('#routPreview').hidden=false;
  $('#rpTitle').textContent=r.n;$('#rpMeta').textContent=`Duración estimada: ~${calcRoutineMins(r)} · ${r.steps.length} fases`;
  $('#rpDesc').textContent=r.desc;
  $('#rpSteps').innerHTML=r.steps.map((st,i)=>`<div class="rp-step"><div class="rp-num">${i+1}</div><div><b>${st.lbl}</b><small>${P[st.p].goal}</small></div></div>`).join('');
}
function closeRoutinePreview(){$('#routPreview').hidden=true;$('#routListView').hidden=false;previewRoutine=null}
function applyRoutineStep(st,prevRoot){
  S.p=st.p;S.bpm=st.bpm;S.mode=st.mode;S.dir=st.mode==='down'?-1:1;S.rCnt=0;S.lockPitch=false;
  const[a,b]=ext();let v=V[1];
  if(S.role==='dir'||S.mods.satb){const idx=S.satbOn.findIndex(Boolean);v=V[idx>=0?idx:1]}
  else if(S.role==='solo')v=S.guide==='w'?V[2]:V[1];else v=V[+S.role];
  const loR=effLo(v)-v.sh-a,hiR=effHi(v)-v.sh-b;
  let nextR=prevRoot!=null?prevRoot:comfortRoot();
  if(nextR<loR)nextR=loR;if(nextR>hiR)nextR=hiR;
  S.root=Math.max(LO,Math.min(HI,nextR));S.start=S.root;
  if(prevRoot!=null&&prevRoot!==S.root&&$('#ap').checked)S.pre=prevRoot;
}
function startRoutine(r){
  buzz(14);closeRoutinePreview();S.rout=r;S.rIdx=0;S.rCnt=0;applyRoutineStep(r.steps[0],null);
  switchTab('stud');S.playing=true;
  const act=V.map((v,i)=>S.satbOn[i]&&fits(v,S.root));computeDirAlert(act,act,false);paint();run();
}
function stopRoutine(){S.rout=null;S.rIdx=0;S.rCnt=0;paint()}

function flash(sh){
  const cm=$('#cm'),cw=$('#cw');
  if(cm)cm.classList.toggle('now',sh===0);if(cw)cw.classList.toggle('now',sh===12);
}
function giveNote(customMidi){
  const m=customMidi!=null?customMidi:(S.root+activeSh());
  try{ac()}catch(e){msg('Audio web no disponible.');return 0}
  clearTimeout(S.t);S.playing=false;cancelPat();paint();wake();
  const id=++S.runId,bus=ctx.createGain();bus.connect(master);S.bus=bus;const t0=ctx.currentTime+.08;
  if(customMidi==null&&(S.role==='dir'||S.mods.satb)&&S.guide==='b'){
    [0,12].forEach((sh,k)=>{
      tone(S.root+sh,t0+k*1.6,1.4,.22,bus,false);
      S.timers.push(setTimeout(()=>{if(id===S.runId){S.lit=[[],[],[],[]];S.lit[sh?2:0]=[S.root+sh];paintLit();flash(sh)}},(.08+k*1.6)*1000));
    });
    S.timers.push(setTimeout(()=>{if(id===S.runId){S.lit=[[],[],[],[]];paintLit();flash(-1)}},3300));return 3300;
  }
  tone(m,t0,1.6,.22,bus,false);
  S.timers.push(setTimeout(()=>{if(id===S.runId){S.lit=[[],[],[],[]];S.lit[m>=60?2:0]=[m];paintLit();flash(m>=60?12:0)}},80));
  S.timers.push(setTimeout(()=>{if(id===S.runId){S.lit=[[],[],[],[]];paintLit();flash(-1)}},1750));return 1750;
}

function pitch(b,sr){
  const n=2048;let e=0;for(let i=0;i<n;i++)e+=b[i]*b[i];
  const rms=Math.sqrt(e/n);if(rms<.006)return{f:-1,rms};
  const lo=Math.floor(sr/1000),hi=Math.min(Math.floor(sr/65),b.length-n-2),nsdf=new Float32Array(hi+2);let mx=0;
  for(let L=lo;L<=hi+1;L++){
    let acf=0,eL=0;for(let i=0;i<n;i++){const x=b[i],y=b[i+L];acf+=x*y;eL+=y*y}
    const den=e+eL,v=den>0?(2*acf)/den:0;nsdf[L]=v;if(v>mx)mx=v;
  }
  if(mx<.55)return{f:-1,rms};const thr=mx*.88;
  for(let L=lo+1;L<=hi;L++){
    if(nsdf[L]>=thr&&nsdf[L]>nsdf[L-1]&&nsdf[L]>=nsdf[L+1]){
      const y1=nsdf[L-1],y2=nsdf[L],y3=nsdf[L+1],d=y1-2*y2+y3,sh=d?.5*(y1-y3)/d:0;return{f:sr/(L+sh),rms};
    }
  }
  return{f:-1,rms};
}

function stopDemo(){if(tunerDemoTm){clearInterval(tunerDemoTm);tunerDemoTm=null;$('#tDemo').textContent='Probar demo'}}
function micOff(){
  micToken++;stopDemo();coachListen=false;
  if(coachDemoTm){clearInterval(coachDemoTm);coachDemoTm=null}
  if(rTest){rTest=null;$('#rtestBox').hidden=true}
  if(mic){const m=mic;mic=null;cancelAnimationFrame(m.raf);clearTimeout(m.to);clearTimeout(m.ls);try{m.st.getTracks().forEach(t=>t.stop())}catch(e){}try{m.src&&m.src.disconnect()}catch(e){}}
  S.coach=false;$('#coachToggle').setAttribute('aria-pressed','false');$('#mCoach').checked=false;$('#coachBar').hidden=true;
  $('#mic span').textContent='Micrófono';$('#mic').classList.add('pri');$('#vuFill').style.width='0%';$('#micStateTxt').textContent='En espera';
  $('#vd').className='vd';$('#vd').innerHTML='<b>Pulsa Micrófono</b><span>Comprueba altura y octava.</span>';
  tunerHist=[];coachSamples=[];tunerSmooth=0;drawTuner(null,false,null);drawMel();
}

function drawTuner(cents,active,noteStr){
  const cv=$('#tcv');if(!cv)return;const w=cv.clientWidth;if(!w)return;
  const dpr=Math.min(window.devicePixelRatio||1,2),h=200;
  if(cv.width!==Math.round(w*dpr)){cv.width=Math.round(w*dpr);cv.height=Math.round(h*dpr)}
  const g=cv.getContext('2d');g.setTransform(dpr,0,0,dpr,0,0);g.clearRect(0,0,w,h);
  const cs=getComputedStyle(document.documentElement),cMut=cs.getPropertyValue('--mut').trim(),cInk=cs.getPropertyValue('--ink').trim(),cAcc=cs.getPropertyValue('--acc').trim(),cOk=cs.getPropertyValue('--ok').trim(),cWarn=cs.getPropertyValue('--warn').trim(),cLn=cs.getPropertyValue('--lns').trim();
  if(active&&cents!=null)tunerSmooth+=(cents-tunerSmooth)*.35;else tunerSmooth=0;
  const cx=w/2,cy=104,rad=76,a0=Math.PI*1.12,a1=Math.PI*1.88,midA=Math.PI*1.5,span=(a1-a0)/2;
  g.lineCap='round';g.strokeStyle=cLn;g.lineWidth=10;g.beginPath();g.arc(cx,cy,rad,a0,a1);g.stroke();
  g.strokeStyle=cOk;g.globalAlpha=.28;g.lineWidth=10;g.beginPath();g.arc(cx,cy,rad,midA-span*.32,midA+span*.32);g.stroke();g.globalAlpha=1;
  for(let c=-50;c<=50;c+=25){
    const ang=midA+(c/50)*span;g.strokeStyle=c===0?cOk:cMut;g.lineWidth=c===0?2.5:1.5;
    g.beginPath();g.moveTo(cx+Math.cos(ang)*(rad-11),cy+Math.sin(ang)*(rad-11));g.lineTo(cx+Math.cos(ang)*(rad+9),cy+Math.sin(ang)*(rad+9));g.stroke();
  }
  if(active&&cents!=null){
    const clC=Math.max(-55,Math.min(55,tunerSmooth)),ang=midA+(clC/50)*span,col=Math.abs(cents)<=22?cOk:(Math.abs(cents)<=38?cAcc:cWarn);
    g.strokeStyle=col;g.lineWidth=4;g.beginPath();g.moveTo(cx,cy-18);g.lineTo(cx+Math.cos(ang)*(rad-4),cy+Math.sin(ang)*(rad-4));g.stroke();
    g.fillStyle=col;g.beginPath();g.arc(cx+Math.cos(ang)*rad,cy+Math.sin(ang)*rad,7,0,Math.PI*2);g.fill();
  }
  g.textAlign='center';g.fillStyle=active?(Math.abs(cents)<=22?cOk:cInk):cMut;
  g.font='700 28px system-ui,sans-serif';g.fillText(active&&noteStr?noteStr:'—',cx,cy-20);
  g.font='600 12px system-ui,sans-serif';g.fillStyle=cMut;g.fillText(active&&cents!=null?`${cents>=0?'+':''}${Math.round(cents)} cents`:'Afinador listo',cx,cy-1);
  const ty=158,th=32;g.strokeStyle=cLn;g.lineWidth=1;g.setLineDash([3,4]);g.beginPath();g.moveTo(14,ty);g.lineTo(w-14,ty);g.stroke();g.setLineDash([]);
  tunerHist.push(active&&cents!=null?Math.max(-55,Math.min(55,tunerSmooth)):null);if(tunerHist.length>65)tunerHist.shift();
  const dx=(w-28)/64;g.lineWidth=2.8;g.beginPath();let dn=false;
  tunerHist.forEach((v,i)=>{if(v==null){dn=false;return}const x=14+i*dx,y=ty-(v/55)*(th/2);if(!dn){g.moveTo(x,y);dn=true}else g.lineTo(x,y)});
  g.strokeStyle=active&&Math.abs(cents)<=22?cOk:cAcc;g.stroke();
}

function verdict(f){
  const vd=$('#vd'),exp=S.tuneNote;
  if(f==null){drawTuner(null,false,null);vd.className='vd';vd.innerHTML=`<b>Canta ${nn(exp)}</b><span>Te escucho en vivo…</span>`;return}
  const d=69+12*Math.log2(f/S.a4),diff=d-exp,oct=Math.round(diff/12),rest=diff-oct*12,cents=Math.round((d-Math.round(d))*100),sung=nn(Math.round(d));
  drawTuner(rest*100,true,sung);let cls='vd',txt;
  if(Math.abs(diff)<=.55){cls+=' ok';txt=`✓ Afinación correcta (${cents>=0?'+':''}${cents} cents)`}
  else if(oct!==0&&Math.abs(rest)<=.55){cls+=' bad';const o=Math.abs(oct)===1?'Una octava':Math.abs(oct)+' octavas';txt=oct>0?`▼ ${o} arriba: canta más grave`:`▲ ${o} abajo: canta más agudo`}
  else{const q=Math.round(diff);txt=Math.abs(q)<=6?`${q>0?'▼':'▲'} ${Math.abs(q)} semitono${Math.abs(q)===1?'':'s'} ${q>0?'arriba':'abajo'}`:'Nota alejada'}
  vd.className=cls;vd.innerHTML=`<b>${txt}</b><span>Cantas ${sung} (${Math.round(f)} Hz) · Objetivo ${nn(exp)}</span>`;
}
async function openMicStream(aec){
  if(location.protocol==='content:'||location.protocol==='file:')throw{custom:'Archivo local ('+location.protocol+'). Ábrelo desde HTTPS (Netlify / GitHub Pages) o localhost.'};
  if(!navigator.mediaDevices||!navigator.mediaDevices.getUserMedia)throw{custom:window.isSecureContext?'Navegador sin soporte getUserMedia.':'Requiere HTTPS o localhost.'};
  try{return await navigator.mediaDevices.getUserMedia({audio:{echoCancellation:!!aec,noiseSuppression:!!aec,autoGainControl:false}})}
  catch(e){if(e&&(e.name==='OverconstrainedError'||e.name==='ConstraintNotSatisfiedError'||e.name==='TypeError'))return await navigator.mediaDevices.getUserMedia({audio:true});throw e}
}
async function micErrorMsg(e){
  if(e&&e.custom)return e.custom;const n=e&&e.name;let st='';
  try{st=(await navigator.permissions.query({name:'microphone'})).state}catch(x){}
  if(n==='NotFoundError')return 'No hay ningún micrófono conectado.';
  if(n==='NotReadableError'||n==='AbortError')return 'Otra app está usando el micrófono.';
  if(window.self!==window.top&&(n==='NotAllowedError'||n==='SecurityError'))return 'Este visor bloquea el micrófono. Abre en Navegador (HTTPS).';
  if(st==='denied'||n==='NotAllowedError')return 'Permiso denegado: habilita el micrófono en el candado del navegador y recarga.';
  return 'No se pudo abrir el micrófono ('+(n||'error')+').';
}
function processCoachFrame(f){
  if(!coachListen||!animSt.active||!ctx)return;
  const curB=animSt.cr?(ctx.currentTime-animSt.tSing)/animSt.bt:(ctx.currentTime-animSt.t0)/animSt.bt;
  if(curB<0||curB>animSt.tot)return;
  const ev=animSt.ev.find(e=>curB>=e.st&&curB<e.st+e.dur);if(!ev)return;
  const d0=69+12*Math.log2(f/S.a4);let target;
  if(S.guide==='b'&&(S.role==='dir'||S.mods.satb)){
    const tM=S.root+ev.ns[0],tW=S.root+12+ev.ns[0];
    target=Math.abs(d0-tM-12*Math.round((d0-tM)/12))<=Math.abs(d0-tW-12*Math.round((d0-tW)/12))?tM:tW;
  }else target=S.root+animSt.sh+ev.ns[0];
  const diff=d0-target,oct=Math.round(diff/12),rest=diff-oct*12;
  coachSamples.push({beat:curB,rel:d0-(S.root+animSt.sh),diff});if(coachSamples.length>220)coachSamples.shift();
  const bar=$('#coachBar'),txt=$('#coachTxt');
  if(Math.abs(diff)<=.35){bar.className='coach-bar ok';txt.textContent=`✓ Bien (${nn(Math.round(d0))})`}
  else if(oct!==0&&Math.abs(rest)<=.45){bar.className='coach-bar oct';txt.textContent=oct>0?`▼ Canta ${Math.abs(oct)} octava abajo`:`▲ Canta ${Math.abs(oct)} octava arriba`}
  else if(diff<-.35){bar.className='coach-bar up';txt.textContent=`▲ Sube un poco (${nn(Math.round(d0))})`}
  else{bar.className='coach-bar dn';txt.textContent=`▼ Baja un poco (${nn(Math.round(d0))})`}
}
function attachAnalyser(st,onPitch){
  ac();const an=ctx.createAnalyser();an.fftSize=4096;mic.src=ctx.createMediaStreamSource(st);mic.src.connect(an);
  const buf=new Float32Array(4096),hist=[];let last=0;
  const tick=t=>{
    if(!mic)return;
    if(t-last>=55){
      last=t;an.getFloatTimeDomainData(buf);const res=pitch(buf,ctx.sampleRate);
      $('#vuFill').style.width=Math.min(100,Math.round(res.rms*850))+'%';
      if(res.f>0){hist.push(res.f);if(hist.length>5)hist.shift();onPitch([...hist].sort((a,b)=>a-b)[hist.length>>1])}
      else{hist.length=0;onPitch(null)}
    }
    mic.raf=requestAnimationFrame(tick);
  };
  mic.raf=requestAnimationFrame(tick);
}

async function toggleCoach(){
  buzz();if(S.coach){micOff();return}
  if(S.coachMode==='demo'){
    S.coach=true;$('#coachToggle').setAttribute('aria-pressed','true');$('#mCoach').checked=true;$('#coachBar').hidden=false;
    $('#coachTxt').textContent='Demo lista: pulsa Empezar o Repetir';
    if(coachDemoTm)clearInterval(coachDemoTm);
    coachDemoTm=setInterval(()=>{
      if(!coachListen||!animSt.active||!ctx)return;
      const curB=animSt.cr?(ctx.currentTime-animSt.tSing)/animSt.bt:(ctx.currentTime-animSt.t0)/animSt.bt;
      const ev=animSt.ev.find(e=>curB>=e.st&&curB<e.st+e.dur);if(!ev)return;
      processCoachFrame(S.a4*Math.pow(2,(S.root+animSt.sh+ev.ns[0]+Math.sin(curB*3)*.12-69)/12));
    },60);return;
  }
  const tok=++micToken;let st;try{st=await openMicStream(S.coachMode==='sim')}catch(e){msg(await micErrorMsg(e));$('#mCoach').checked=false;return}
  if(tok!==micToken){st.getTracks().forEach(t=>t.stop());return}
  mic={st,raf:0,src:null,to:setTimeout(micOff,300000),ls:0};
  S.coach=true;$('#coachToggle').setAttribute('aria-pressed','true');$('#mCoach').checked=true;$('#coachBar').hidden=false;
  $('#coachBar').className='coach-bar';$('#coachTxt').textContent='Evaluación lista: pulsa Empezar';
  attachAnalyser(st,med=>{if(med)processCoachFrame(med)});
}

let micBusy=false;
async function micCheck(){if(micBusy)return;micBusy=true;try{await micCheck0()}finally{micBusy=false}}
async function micCheck0(){
  if(mic&&!S.coach)return micOff();micOff();
  const tok=++micToken;let st;
  try{st=await openMicStream(false)}
  catch(e){const m=await micErrorMsg(e);msg(m);$('#vd').className='vd bad';$('#vd').innerHTML=`<b>Micrófono no disponible</b><span>${m}</span>`;$('#micStateTxt').textContent='Bloqueado';return}
  if(tok!==micToken){st.getTracks().forEach(t=>t.stop());return}
  const wait=$('#tuneRef').checked?giveNote(S.tuneNote):0;tunerHist=[];mic={st,raf:0,src:null,to:setTimeout(micOff,wait+45000),ls:0};
  $('#mic span').textContent='Detener';$('#mic').classList.remove('pri');$('#micStateTxt').textContent='Activo';
  $('#vd').className='vd';$('#vd').innerHTML=wait?`<b>Escucha ${nn(S.tuneNote)}…</b><span>Enseguida medimos tu voz</span>`:`<b>Canta ${nn(S.tuneNote)}</b><span>Micrófono activo…</span>`;
  let listenOn=wait===0;if(wait)mic.ls=setTimeout(()=>{listenOn=true;if(mic)$('#vd').innerHTML=`<b>Canta ${nn(S.tuneNote)}</b><span>Te escucho ahora…</span>`},wait+120);
  attachAnalyser(st,med=>{if(listenOn)verdict(med)});
}
function toggleDemo(){
  if(tunerDemoTm){micOff();return}micOff();const exp=S.tuneNote;let step=0;tunerHist=[];
  $('#tDemo').textContent='Detener demo';$('#micStateTxt').textContent='Demo';
  tunerDemoTm=setInterval(()=>{
    step++;const semOff=step<32?12+Math.sin(step*.3)*.12:(step<65?-0.35+Math.sin(step*.25)*.08:Math.sin(step*.2)*.06);
    $('#vuFill').style.width=(45+Math.round(Math.sin(step*.4)*18))+'%';verdict(S.a4*Math.pow(2,(exp+semOff-69)/12));if(step>130)micOff();
  },60);
}

const VOICE_PROFILES=[
  {id:'0',name:'Bajo profundo',lo0:39,c0:49,hi0:64},{id:'0b',name:'Barítono',lo0:43,c0:53,hi0:67},
  {id:'1',name:'Tenor',lo0:48,c0:57,hi0:69},{id:'2',name:'Contralto verdadera',lo0:52,c0:60,hi0:74},
  {id:'2b',name:'Mezzosoprano',lo0:56,c0:64,hi0:78},{id:'3',name:'Soprano',lo0:60,c0:68,hi0:82}
];
function classifyVoice(lo,comf,hi){
  let best=VOICE_PROFILES[0],bestErr=1e9;
  VOICE_PROFILES.forEach(vp=>{const err=.45*Math.abs(lo-vp.lo0)+.40*Math.abs(comf-vp.c0)+.15*Math.abs(hi-vp.hi0);if(err<bestErr){bestErr=err;best=vp}});
  const roleIdx=best.id[0];return{vp:best,roleIdx,satbIdx:+roleIdx};
}
async function startRangeTest(){
  micOff();$('#rtestRes').hidden=true;const tok=++micToken;let st;
  try{st=await openMicStream(false)}catch(e){const m=await micErrorMsg(e);msg(m);$('#vd').className='vd bad';$('#vd').innerHTML=`<b>Micrófono no disponible</b><span>${m}</span>`;return}
  if(tok!==micToken){st.getTracks().forEach(t=>t.stop());return}
  rTest={step:1,lo:null,comf:null,hi:null,last:null};$('#rtestBox').hidden=false;updateRangeTestUI();
  mic={st,raf:0,src:null,to:setTimeout(micOff,65000),ls:0};$('#micStateTxt').textContent='Test vocal';
  attachAnalyser(st,med=>{if(!rTest)return;if(med){const m=Math.round(69+12*Math.log2(med/S.a4));rTest.last=m;$('#rtLive').textContent=`Detectado: ${nn(m)}`}});
}
function updateRangeTestUI(){
  $('#rp1').className=rTest.step>=1?'on':'';$('#rp2').className=rTest.step>=2?'on':'';$('#rp3').className=rTest.step>=3?'on':'';
  if(rTest.step===1){$('#rtStepTitle').textContent='Paso 1 de 3 · Piso grave de pecho';$('#rtStepDesc').textContent='Baja suavemente con «Aa» hasta tu nota más grave resonante.'}
  else if(rTest.step===2){$('#rtStepTitle').textContent='Paso 2 de 3 · Tu zona más cómoda';$('#rtStepDesc').textContent=`Grave (${nn(rTest.lo)}) guardada. Canta un «Oo» natural sin esfuerzo.`}
  else{$('#rtStepTitle').textContent='Paso 3 de 3 · Agudo cómodo (sin forzar)';$('#rtStepDesc').textContent=`Centro (${nn(rTest.comf)}) guardado. Sube hasta tu nota aguda cómoda.`}
  $('#rtLive').textContent='Escuchando…';
}
function captureRangeStep(){
  if(!rTest||rTest.last==null)return msg('Canta primero una nota sostenida.');buzz(14);
  if(rTest.step===1){rTest.lo=rTest.last;rTest.step=2;rTest.last=null;updateRangeTestUI()}
  else if(rTest.step===2){rTest.comf=rTest.last;rTest.step=3;rTest.last=null;updateRangeTestUI()}
  else{
    rTest.hi=Math.max(rTest.lo+6,rTest.last);const{lo,comf,hi}=rTest,res=classifyVoice(lo,comf,hi),vi=res.satbIdx;
    V[vi].lo=Math.max(LO,Math.min(lo,DEF_V[vi].lo));V[vi].hi=Math.min(84,Math.max(hi,DEF_V[vi].hi));
    const html=`<b>Tu perfil: ${res.vp.name}</b><span>Cuerda coral: <b>${V[vi].n}</b> (Grave ${nn(lo)} · Centro ${nn(comf)} · Agudo ${nn(hi)})</span>`;
    micOff();$('#rtestRes').hidden=false;$('#rtestRes').innerHTML=html;setRole(res.roleIdx,false);msg(`Perfil: ${res.vp.name} → ${V[vi].n}`);
  }
}
function switchTab(t){
  S.tab=t;document.querySelectorAll('.view').forEach(v=>v.classList.toggle('act',v.id==='v-'+t));
  document.querySelectorAll('.bnav button').forEach(b=>b.setAttribute('aria-current',b.dataset.tab===t?'page':'false'));
  requestAnimationFrame(()=>{
    if(t==='tune'){drawTuner(null,false,null);$('#tTarget').textContent=nn(S.tuneNote);$('#tWho').textContent=`${hz(S.tuneNote)} Hz`}
    if(t==='stud'){drawMel();if(S.mods.piano)follow()}
  });
}
function setRole(r,applyDefaults=false){
  S.role=r;$('#roleSel').value=r;const rootEl=document.documentElement;
  if(r==='dir'){rootEl.style.setProperty('--vc','var(--acc)');if(applyDefaults){S.mods.satb=true;S.mods.piano=false;S.mods.ctrl=false;S.satbOn=[true,true,true,true]}}
  else if(r==='solo'){rootEl.style.setProperty('--vc','var(--acc)');if(applyDefaults){S.mods.satb=false;S.mods.piano=false;S.mods.ctrl=false}}
  else{
    const vi=+r;S.guide=vi>=2?'w':'m';rootEl.style.setProperty('--vc',`var(--c${vi})`);
    if(applyDefaults){S.mods.satb=false;S.mods.piano=false;S.mods.ctrl=false}
  }
  if(!anyFit(S.root))S.root=comfortRoot();
  S.tuneNote=S.root+activeSh();
  const act=V.map((v,i)=>S.satbOn[i]&&fits(v,S.root));computeDirAlert(act,act,false);
  save();paint();
}
function applyTheme(){const r=document.documentElement;if(S.theme==='auto')r.removeAttribute('data-theme');else r.setAttribute('data-theme',S.theme)}
function toggleBridge(val){
  buzz();S.bridge=val!=null?!!val:!S.bridge;
  if(!S.bridge&&!anyFit(S.root))S.root=comfortRoot();
  const act=V.map((v,i)=>S.satbOn[i]&&fits(v,S.root));computeDirAlert(act,act,false);
  msg(S.bridge?'Puente activado: incluye graves profundos y agudos completos.':'Modo Cómodo: limitado al registro sin tensión.');
  save();paint();
}

load();applyTheme();
if(!localStorage.getItem(KEY))S.root=comfortRoot();
(function build(){
  $('#rlist').innerHTML=ROUTINES.map(r=>`
    <button class="rcard" data-rid="${r.id}">
      <div class="rico" style="background:${r.col}"><svg class="ic ic-lg" viewBox="0 0 24 24">${r.ico}</svg></div>
      <div class="rcard-body"><h3>${r.n} <span style="color:var(--mut);font-weight:600;font-size:.78rem">· ~${calcRoutineMins(r)}</span></h3><p>${r.desc}</p><div class="rtags">${r.tags.map(t=>`<span class="rtag">${t}</span>`).join('')}</div></div>
      <svg class="ic" viewBox="0 0 24 24" style="color:var(--mut)"><polyline points="9 18 15 12 9 6"/></svg>
    </button>`).join('');
  document.querySelectorAll('[data-rid]').forEach(b=>b.onclick=()=>openRoutinePreview(ROUTINES.find(x=>x.id===b.dataset.rid)));

  $('#satbGrid').innerHTML=V.map((v,i)=>`
    <button class="scard l${i}" data-vi="${i}" aria-pressed="true">
      <span class="scard-top">${v.short}</span>
      <span class="sstat" id="ss${i}">Listo</span>
      <span class="vbar"><i id="vb${i}"></i></span>
    </button>`).join('');
  document.querySelectorAll('[data-vi]').forEach(b=>b.onclick=()=>{
    const i=+b.dataset.vi;if(S.satbOn[i]&&S.satbOn.filter(Boolean).length<=1)return msg('Debe quedar al menos una cuerda activa.');
    buzz();S.satbOn[i]=!S.satbOn[i];if(!anyFit(S.root))S.root=comfortRoot();
    const act=V.map((v,k)=>S.satbOn[k]&&fits(v,S.root));computeDirAlert(act,act,false);save();paint();
  });

  const kb=$('#kb');let wi=0;
  for(let m=LO;m<=HI;m++){
    const bl=isB(m),k=document.createElement('div');k.className='k '+(bl?'b':'w');
    let l,w;if(bl){l=wi*W-W*.31;w=W*.62}else{l=wi*W;w=W;k.textContent=nn(m);wi++}
    k.style.left=l+'px';k.style.width=w+'px';pos[m]={l,w};k.setAttribute('aria-label',nn(m));keys[m]=k;
    k.onpointerdown=e=>{buzz(8);k.classList.add('dn');try{const rel=hold([m]);ptrRel.set(e.pointerId,()=>{k.classList.remove('dn');rel()})}catch(err){k.classList.remove('dn');msg('Audio web no disponible.')}};
    k.oncontextmenu=e=>e.preventDefault();kb.appendChild(k);
  }
  kb.style.width=wi*W+'px';kb.style.height=(KH+8+4*12)+'px';
  V.forEach((v,i)=>{kb.insertAdjacentHTML('beforeend',`<div class="sl l${i}" style="top:${KH+8+i*12}px"><i class="rb"></i><i class="ex"></i></div>`);const e=kb.lastElementChild;ST[i]={rb:e.firstChild,ex:e.lastChild}});
  P.forEach((p,i)=>$('#pat').add(new Option(p.n,i)));
  [['m','Voz grave'],['w','Voz aguda'],['b','Ambas']].forEach(([k,t])=>{const b=document.createElement('button');b.textContent=t;b.dataset.k=k;b.onclick=()=>{buzz();S.guide=k;paint();save()};$('#gd').appendChild(b)});

  const rg=$('#rg'),opts=()=>{let o='';for(let m=LO;m<=84;m++)o+=`<option value="${m}">${nn(m)}</option>`;return o};
  V.forEach((v,i)=>{
    rg.insertAdjacentHTML('beforeend',`<span class="chip l${i}"><span class="chip-h">${v.short}</span></span><select id="lo${i}" aria-label="${v.n}, nota más grave">${opts()}</select><select id="hi${i}" aria-label="${v.n}, nota más aguda">${opts()}</select>`);
    const lo=$('#lo'+i),hi=$('#hi'+i);lo.value=v.lo;hi.value=v.hi;
    lo.onchange=()=>{v.lo=+lo.value;if(v.lo>=v.hi){v.hi=Math.min(84,v.lo+1);hi.value=v.hi}paint()};
    hi.onchange=()=>{v.hi=+hi.value;if(v.hi<=v.lo){v.lo=Math.max(LO,v.hi-1);lo.value=v.lo}paint()};
  });
  $('#pat').value=S.p;$('#bpm').value=S.bpm;$('#bpmv').textContent=S.bpm+' BPM';$('#step').value=S.step;$('#modeSel').value=S.mode;$('#tb').value=S.tb;$('#a4').value=S.a4;$('#roleSel').value=S.role;$('#themeSel').value=S.theme;
  if(S.role!=='dir'&&S.role!=='solo')document.documentElement.style.setProperty('--vc',`var(--c${S.role})`);
})();

window.addEventListener('pointerup',e=>{const r=ptrRel.get(e.pointerId);if(r){r();ptrRel.delete(e.pointerId)}});
window.addEventListener('pointercancel',e=>{const r=ptrRel.get(e.pointerId);if(r){r();ptrRel.delete(e.pointerId)}});
if(typeof ResizeObserver!=='undefined'){
  new ResizeObserver(()=>{drawMel();if(S.tab==='tune'&&!mic&&!tunerDemoTm)drawTuner(null,false,null)}).observe($('#mel'));
  new ResizeObserver(()=>{if(S.tab==='tune'&&!mic&&!tunerDemoTm)drawTuner(null,false,null)}).observe($('#tcv'));
}

document.querySelectorAll('.bnav button').forEach(b=>b.onclick=()=>{buzz();switchTab(b.dataset.tab)});
document.querySelectorAll('[data-pick]').forEach(b=>b.onclick=()=>{buzz(12);setRole(b.dataset.pick,true);$('#onb').hidden=true});
$('#onbSkip').onclick=()=>{setRole('solo',true);$('#onb').hidden=true};
$('#onbTest').onclick=()=>{$('#onb').hidden=true;switchTab('tune');startRangeTest()};
$('#rolePill').onclick=()=>$('#onb').hidden=false;$('#reOnb').onclick=()=>$('#onb').hidden=false;
$('#heroQuick').onclick=()=>switchTab('stud');
$('#rBackBtn').onclick=closeRoutinePreview;$('#rStartBtn').onclick=()=>{if(previewRoutine)startRoutine(previewRoutine)};
$('#bridgeBtn').onclick=()=>toggleBridge();$('#bridgeChk').onchange=e=>toggleBridge(e.target.checked);
$('#pedToggle').onclick=()=>{S.pedOpen=!S.pedOpen;save();paint()};
$('#soloM').onclick=()=>{buzz();S.guide='m';S.tuneNote=S.root;if(!anyFit(S.root))S.root=comfortRoot();save();paint()};
$('#soloW').onclick=()=>{buzz();S.guide='w';S.tuneNote=S.root+12;if(!anyFit(S.root))S.root=comfortRoot();save();paint()};
$('#revBtn').onclick=()=>{buzz();S.dir=-1;if(S.playing){S.dirMsg='⬇ Bajando en la siguiente frase';S.dirCls='warn';paint()}else{S.mode='down';toggle()}};
$('#modBtn').onclick=()=>{$('#modSheet').hidden=false};$('#modClose').onclick=()=>{$('#modSheet').hidden=true};
$('#modSheet').onclick=e=>{if(e.target.id==='modSheet')$('#modSheet').hidden=true};
$('#mCoach').onchange=e=>{if(e.target.checked!==S.coach)toggleCoach();$('#modSheet').hidden=true};
$('#mPiano').onchange=e=>{S.mods.piano=e.target.checked;save();paint();if(S.mods.piano)setTimeout(follow,40)};
$('#mSatb').onchange=e=>{S.mods.satb=e.target.checked;const act=V.map((v,i)=>S.satbOn[i]&&fits(v,S.root));computeDirAlert(act,act,false);save();paint()};
$('#mCtrl').onchange=e=>{S.mods.ctrl=e.target.checked;save();paint()};$('#mAcc').onchange=e=>{S.acc=e.target.checked;save()};
$('#coachToggle').onclick=toggleCoach;$('#coachModeSel').onchange=e=>{const w=S.coach;S.coachMode=e.target.value;if(w){micOff();toggleCoach()}};
$('#halo').onclick=toggle;$('#play').onclick=toggle;$('#once').onclick=once;$('#giv').onclick=()=>{giveNote()};
$('#lockBtn').onclick=()=>{buzz();S.lockPitch=!S.lockPitch;paint();if(S.lockPitch)msg('Tono fijado.')};
$('#rNext').onclick=()=>{if(S.rout){S.rCnt=999;clearTimeout(S.t);adv()}};
$('#rStop').onclick=()=>{stopRoutine();halt('',true)};
$('#mic').onclick=micCheck;$('#tPlay').onclick=()=>{giveNote(S.tuneNote)};$('#tDemo').onclick=toggleDemo;
$('#tPrev').onclick=()=>{buzz();S.tuneNote=Math.max(LO,S.tuneNote-1);$('#tTarget').textContent=nn(S.tuneNote);$('#tWho').textContent=`${hz(S.tuneNote)} Hz`;if(mic||tunerDemoTm)verdict(null)};
$('#tNext').onclick=()=>{buzz();S.tuneNote=Math.min(HI,S.tuneNote+1);$('#tTarget').textContent=nn(S.tuneNote);$('#tWho').textContent=`${hz(S.tuneNote)} Hz`;if(mic||tunerDemoTm)verdict(null)};
$('#tRangeBtn').onclick=startRangeTest;$('#rtCap').onclick=captureRangeStep;$('#rtCancel').onclick=micOff;
$('#next').onclick=()=>go(1);$('#prev').onclick=()=>go(-1);
$('#step').onchange=e=>{S.step=+e.target.value};$('#modeSel').onchange=e=>{S.mode=e.target.value};
$('#tb').onchange=e=>{S.tb=e.target.value;if(!S.playing)once()};$('#rv').onchange=setRev;
$('#a4').onchange=e=>{S.a4=+e.target.value;paint();if(!S.playing)once()};
$('#roleSel').onchange=e=>setRole(e.target.value,false);$('#themeSel').onchange=e=>{S.theme=e.target.value;applyTheme()};
$('#cad').onchange=e=>{S.cad=e.target.checked};$('#ap').onchange=e=>{S.ap=e.target.checked};$('#hap').onchange=e=>{S.hap=e.target.checked};
$('#resetRg').onclick=()=>{DEF_V.forEach((d,i)=>{V[i].lo=d.lo;V[i].hi=d.hi;$('#lo'+i).value=d.lo;$('#hi'+i).value=d.hi});save();paint();msg('Rangos restaurados.')};
$('#bpm').oninput=e=>{S.bpm=+e.target.value;$('#bpmv').textContent=S.bpm+' BPM'};
$('#pat').onchange=e=>{S.p=+e.target.value;S.root=comfortRoot();if(S.playing){clearTimeout(S.t);paint();run()}else{cancelPat();paint()}};
document.addEventListener('change',save);

function follow(){const sc=$('#pia');if(!sc||!S.mods.piano)return;const x=cl(S.root+7).l-sc.clientWidth/2;sc.scrollTo({left:Math.max(0,x),behavior:S.playing?'auto':'smooth'})}
function paintLit(){const lit=new Set(S.lit.flat());litPrev.forEach(m=>{if(!lit.has(m)&&keys[m])keys[m].classList.remove('lit')});lit.forEach(m=>{if(!litPrev.has(m)&&keys[m])keys[m].classList.add('lit')});litPrev=lit}

function paint(){
  const[a,b]=ext(),act=V.map((v,i)=>S.satbOn[i]&&fits(v,S.root)),solo=S.role!=='dir'&&S.role!=='solo',vi=solo?+S.role:-1;
  const isDir=S.role==='dir'||S.mods.satb;
  $('#roleTxt').textContent=S.role==='dir'?'Director':(S.role==='solo'?'Coralista':V[vi].short);
  $('#topSub').textContent=(S.bridge?'Extensión con Puente':'Zona Cómoda')+(isDir?' · SATB':'');
  $('#bridgeBtn').setAttribute('aria-pressed',S.bridge);$('#bridgeBtn').textContent=S.bridge?'🌉 Puente ON':'+ Puente';$('#bridgeChk').checked=S.bridge;
  $('#mod-piano').hidden=!S.mods.piano;$('#mod-satb').hidden=!isDir;$('#mod-ctrl').hidden=!S.mods.ctrl;
  $('#mPiano').checked=S.mods.piano;$('#mSatb').checked=isDir;$('#mCtrl').checked=S.mods.ctrl;$('#mAcc').checked=S.acc;$('#mCoach').checked=S.coach;

  let alertTxt=S.dirMsg,alertCls=S.dirCls;
  if(!isDir&&solo){
    const z=zoneOf(V[vi],S.root);
    if(z==='hiBridge'){alertTxt=`🌉 ${V[vi].hMsg}`;alertCls='warn'}
    else if(z==='lowBridge'){alertTxt=`🌉 ${V[vi].lMsg}`;alertCls='warn'}
    else if(!S.bridge&&!anyFit(S.root+S.dir*S.step)){alertTxt='✓ Tope cómodo · Pulsa «+ Puente» si desean seguir';alertCls='enter'}
    else{alertTxt='';alertCls=''}
  }
  $('#dirAlert').hidden=!alertTxt;
  if(alertTxt){if(!alertTxt&&isDir){computeDirAlert(act,act,false);alertTxt=S.dirMsg;alertCls=S.dirCls}$('#dirAlert').className='dir-alert'+(alertCls?' '+alertCls:'');$('#dirAlertTxt').textContent=alertTxt}

  $('#heroVoice').textContent=solo?`Tu voz: ${V[vi].n}`:(isDir?'Perfil: Director (SATB)':'Perfil: Coralista');
  $('#heroRange').textContent=solo?`Cómodo ${nn(V[vi].loC)}–${nn(V[vi].hiC)} · Puente ${nn(V[vi].lo)}–${nn(V[vi].hi)}`:(S.bridge?'Extensión completa activa':'Zona cómoda segura activa');
  $('#exSelectCard').hidden=!!S.rout;$('#rbar').hidden=!S.rout;
  if(S.rout){const st=S.rout.steps[S.rIdx];$('#rbarT').textContent=`${S.rout.n} · ${S.rIdx+1}/${S.rout.steps.length}`;$('#rbarS').textContent=`${st.lbl} (${S.rCnt+1}/${st.steps})`}

  const patObj=P[S.p];
  $('#pedT1').textContent=isDir?'Al coro':'Objetivo';$('#pedT2').textContent=isDir?'Vigilar':'Cómo hacerlo';$('#pedT3').textContent=isDir?'Gesto':'Qué evitar';
  $('#pedGoal').textContent=isDir?patObj.dGoal:patObj.goal;$('#pedHow').textContent=isDir?patObj.dHow:patObj.how;$('#pedAvoid').textContent=isDir?patObj.dAvoid:patObj.avoid;
  $('#pedCard').hidden=!S.pedOpen;$('#pedToggle').setAttribute('aria-expanded',S.pedOpen);
  $('#soloOctaveRow').hidden=!(S.role==='solo'&&!isDir);$('#soloM').setAttribute('aria-pressed',S.guide!=='w');$('#soloW').setAttribute('aria-pressed',S.guide==='w');

  const sh=activeSh();
  $('#pitchNote').textContent=(isDir&&S.guide==='b')?`${nn(S.root)} · ${nn(S.root+12)}`:nn(S.root+sh);
  if(!animSt.active)$('#sylBig').textContent=(patObj.sy&&patObj.sy[0])||'BRRR';
  $('#pat').value=S.p;$('#bpm').value=S.bpm;$('#bpmv').textContent=S.bpm+' BPM';$('#lockBtn').setAttribute('aria-pressed',S.lockPitch);
  $('#step').value=S.step;$('#modeSel').value=S.mode;
  const playBtn=$('#play');playBtn.setAttribute('aria-pressed',S.playing);
  playBtn.innerHTML=S.playing?'<svg class="ic" viewBox="0 0 24 24"><rect x="6" y="6" width="12" height="12" rx="2" fill="currentColor" stroke="none"/></svg><span>Parar</span>':'<svg class="ic" viewBox="0 0 24 24"><polygon points="6 4 20 12 6 20 6 4" fill="currentColor" stroke="none"/></svg><span>Empezar</span>';
  document.querySelectorAll('#gd button').forEach(x=>x.setAttribute('aria-pressed',x.dataset.k===S.guide));

  V.forEach((v,i)=>{
    const card=document.querySelector(`.scard[data-vi="${i}"]`),stEl=$('#ss'+i),vbEl=$('#vb'+i);
    if(card){
      const enabled=S.satbOn[i],z=zoneOf(v,S.root),singing=enabled&&z!=='out',inBr=singing&&(z==='hiBridge'||z==='lowBridge');
      card.setAttribute('aria-pressed',enabled);
      card.classList.toggle('on',singing&&!inBr);card.classList.toggle('bridge',inBr);
      card.classList.toggle('out',enabled&&!singing);card.classList.toggle('muted',!enabled);
      stEl.textContent=!enabled?'Silenc.':(!singing?'Descansa':(z==='hiBridge'?'Puente ↑':(z==='lowBridge'?'Puente ↓':nn(S.root+v.sh+b))));
      const topN=S.root+v.sh+b;
      vbEl.style.width=(singing?Math.max(12,Math.min(100,Math.round(((topN-effLo(v))/Math.max(1,effHi(v)-effLo(v)))*100))):0)+'%';
    }
    const r=S.root+v.sh,L=cl(effLo(v)),H=cl(effHi(v)),E1=cl(r+a),E2=cl(r+b);
    ST[i].rb.style.left=L.l+'px';ST[i].rb.style.width=(H.l+H.w-L.l)+'px';ST[i].ex.style.left=E1.l+'px';ST[i].ex.style.width=(E2.l+E2.w-E1.l)+'px';ST[i].ex.classList.toggle('out',!act[i]);
  });
  rkPrev.forEach(m=>keys[m]&&keys[m].classList.remove('r','rm','rw'));rkPrev=[S.root,S.root+12];
  if(keys[S.root])keys[S.root].classList.add('r','rm');if(keys[S.root+12])keys[S.root+12].classList.add('r','rw');
  if(lastF!==S.root){lastF=S.root;follow()}
  drawMel();
}
paint();drawTuner(null,false,null);
(()=>{const s=$('#splash');if(!s)return;if(window.matchMedia&&matchMedia('(prefers-reduced-motion:reduce)').matches)return s.remove();const hide=()=>{s.classList.add('out');setTimeout(()=>s.remove(),500)};s.onclick=hide;setTimeout(hide,1400)})();
if('serviceWorker' in navigator&&/^https?:$/.test(location.protocol))navigator.serviceWorker.register('sw.js').then(r=>r.update()).catch(()=>{});