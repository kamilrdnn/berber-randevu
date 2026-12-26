/* Telefonda kalıcı kayıt (IndexedDB). index.html'in beklediği doc/collection arayüzünü sağlar. */
{
const ac=new Promise((ok,no)=>{const r=indexedDB.open('berber',1);r.onupgradeneeded=()=>r.result.createObjectStore('d');r.onsuccess=()=>ok(r.result);r.onerror=()=>no(r.error)});
/* işlem tamamen diske yazılınca çözülür */
const is=async(kip,f)=>{const d=await ac;return new Promise((ok,no)=>{const t=d.transaction('d',kip,{durability:'strict'}),s=t.objectStore('d');let c;f(s,v=>c=v);t.oncomplete=()=>ok(c);t.onabort=t.onerror=()=>no(t.error||{code:'invalid_argument'})})};
const dinle=new Set(),kol=p=>p.slice(0,p.lastIndexOf('/')),haber=p=>dinle.forEach(l=>(l.p===p||l.p===kol(p)||p==='*')&&l.f()),M={fromCache:false,hasPendingWrites:false};
const an=(p,v)=>({id:p.slice(p.lastIndexOf('/')+1),exists:v!==undefined,data:()=>v,metadata:M});
const abone=(p,oku,n,e)=>{let sira=0;const l={p,f:()=>{const k=++sira;oku().then(s=>k===sira&&dinle.has(l)&&n(s),x=>e?.(x))}};dinle.add(l);l.f();return()=>dinle.delete(l)};
const doc=p=>{const get=async()=>an(p,await is('readonly',(s,c)=>{s.get(p).onsuccess=e=>c(e.target.result)}));return{id:an(p).id,path:p,get,
 set:async d=>{await is('readwrite',s=>s.put(JSON.parse(JSON.stringify(d)),p));haber(p)},
 update:async d=>{await is('readwrite',s=>{s.get(p).onsuccess=e=>e.target.result?s.put({...e.target.result,...d},p):s.transaction.abort()});haber(p)},
 delete:async()=>{await is('readwrite',s=>s.delete(p));haber(p)},
 acquire:async()=>({acquired:true}),onSnapshot:(n,e)=>abone(p,get,n,e)}};
const sorgu=(p,w)=>{const get=async()=>{const l=[];await is('readonly',s=>{s.openCursor(IDBKeyRange.bound(p+'/',p+'/\uffff')).onsuccess=e=>{const c=e.target.result;if(!c)return;if(kol(c.key)===p&&w.every(([f,v])=>c.value[f]===v))l.push(an(c.key,c.value));c.continue()}});return{docs:l,size:l.length,empty:!l.length,metadata:M}};
 return{where:(f,_,v)=>sorgu(p,[...w,[f,v]]),get,onSnapshot:(n,e)=>abone(p,get,n,e),doc:i=>doc(p+'/'+i)}};
window.claude={use:async a=>{if(a!=='db')return null;await ac;return{doc,collection:p=>sorgu(p,[])}}};
window.yedek={
 al:async()=>{const k={};await is('readonly',s=>{s.openCursor().onsuccess=e=>{const c=e.target.result;if(c){k[c.key]=c.value;c.continue()}}});return JSON.stringify({uygulama:'berber-randevu',bicim:1,tarih:new Date().toISOString(),kayitlar:k})},
 coz:t=>{const y=JSON.parse(t),yol=/^(ayar\/genel|musteriler\/[\w-]+|aylar\/\d{4}-\d\d\/randevular\/[\w-]+)$/;if(y?.uygulama!=='berber-randevu'||y.bicim!==1||!y.kayitlar||typeof y.kayitlar!=='object')throw 0;
  const k=Object.entries(y.kayitlar);if(!k.length||k.some(([p,v])=>!yol.test(p)||!v||typeof v!=='object'))throw 0;return{tarih:y.tarih,k}},
 yukle:async k=>{await is('readwrite',s=>{s.clear();for(const[p,v]of k)s.put(v,p)});haber('*')}};
}
