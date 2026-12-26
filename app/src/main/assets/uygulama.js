/* Uygulama içi güncelleme, yedek ve geri tuşu */
{
const $=i=>document.getElementById(i),K=window.AndroidKabuk,ADRES='https://raw.githubusercontent.com/kamilrdnn/berber-randevu/main/update.json';
const hafiza=(k,v)=>{try{return v===undefined?localStorage.getItem(k):localStorage.setItem(k,v)}catch{return null}};
const el=(t,m)=>{const e=document.createElement(t);e.textContent=m;e.style.margin='0';if(t==='p')e.style.whiteSpace='pre-line';return e};
function kutu(bas,satir,dugme){$('kutuIc').replaceChildren(el('h2',bas),...satir.filter(Boolean).map(s=>el('p',s)));const d=document.createElement('div');d.className='sat';
 for(const[t,f,c]of dugme){const b=el('button',t);b.className=c||'';b.onclick=()=>{$('kutu').close();f?.()};d.append(b)}$('kutuIc').append(d);if(!$('kutu').open)$('kutu').showModal()}
let zam=0;const de=t=>{$('bilgi').textContent=t;$('bilgi').hidden=false;clearTimeout(zam);zam=setTimeout(()=>$('bilgi').hidden=true,4000)};

const kod=K?K.surumKodu():0;$('surumYazi').textContent=K?'Yüklü sürüm: '+K.surum():'Güncelleme yalnızca Android uygulamasında çalışır.';
let sorulan=0,son=0;
window.guncellemeBak=async elle=>{
 if(!K||(!elle&&Date.now()-son<600000))return;if(elle)de('Yeni sürüm aranıyor…');
 try{const y=await fetch(ADRES+'?t='+Date.now(),{cache:'no-store',signal:AbortSignal.timeout?.(12000)});if(!y.ok)throw 0;const v=await y.json();son=Date.now();
  if(!(v.versionCode>kod)){if(elle)de('En son sürümü kullanıyorsun.');return}
  if(!elle&&(sorulan===v.versionCode||document.querySelector('dialog[open]'))){son=0;return}
  sorulan=v.versionCode;hafiza('notlar',JSON.stringify({kod:v.versionCode,ad:String(v.versionName),not:String(v.notes||'')}));
  kutu('Güncelleme var',['Sürüm '+v.versionName+(v.size?' ('+(v.size/1048576).toFixed(1).replace('.',',')+' MB)':''),v.notes,'Kayıtların korunur.'],[['Güncelle',()=>{K.guncelle(String(v.apkUrl));de('İndiriliyor, bitince kurulum ekranı açılacak.')},'ana'],['Sonra']])
 }catch{if(elle)de('Sürüm bilgisi alınamadı. İnternetini kontrol et.')}};
$('guncelBak').onclick=()=>guncellemeBak(true);

/* güncellemeden sonraki ilk açılışta nelerin değiştiğini göster */
let n=null;try{n=JSON.parse(hafiza('notlar'))}catch{}
if(K&&n&&n.kod===kod&&hafiza('gosterilen')!==String(kod)){hafiza('gosterilen',kod);kutu('Güncellendi: '+n.ad,[n.not],[['Tamam',null,'ana']])}else setTimeout(()=>guncellemeBak(false),2000);

const yazSon=()=>{const t=hafiza('yedekSon');$('yedekSon').textContent=t?'Son yedek: '+new Date(+t).toLocaleString('tr-TR',{dateStyle:'medium',timeStyle:'short'}):'Henüz yedek alınmadı.'};yazSon();
$('yedekAl').onclick=async()=>{try{const t=await yedek.al(),d=new Date();if(!K)return de('Yedek yalnızca Android uygulamasında alınır.');
 K.paylas('berber-yedek-'+d.getFullYear()+'-'+String(d.getMonth()+1).padStart(2,'0')+'-'+String(d.getDate()).padStart(2,'0')+'.json',t);hafiza('yedekSon',Date.now());yazSon()}catch(e){console.error(e);de('Yedek alınamadı.')}};
$('yedekYukle').onclick=()=>$('yedekDosya').click();
$('yedekDosya').onchange=async e=>{const f=e.target.files[0];e.target.value='';if(!f)return;let y;try{y=yedek.coz(await f.text())}catch{return de('Bu dosya geçerli bir yedek değil.')}
 kutu('Yedek geri yüklensin mi?',['Yedek tarihi: '+new Date(y.tarih).toLocaleString('tr-TR'),y.k.filter(x=>x[0].startsWith('aylar/')).length+' randevu, '+y.k.filter(x=>x[0].startsWith('musteriler/')).length+' müşteri.','Telefondaki mevcut kayıtların tümü silinip yerine yedek yazılır.'],[['Geri yükle',async()=>{try{await yedek.yukle(y.k);location.reload()}catch(x){console.error(x);de('Geri yüklenemedi, mevcut kayıtlar değişmedi.')}},'ana'],['Vazgeç']])};

window.geriTusu=()=>{const d=[...document.querySelectorAll('dialog[open]')].pop();if(d){d.close();return true}if($('s-takvim').hidden){document.querySelector('nav [data-s=takvim]').click();return true}return false};
}
