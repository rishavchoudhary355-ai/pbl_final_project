/* FLOOD */
const reps=[],als=[],dz=$('#drop');let currentFloodFile=null;dz.onclick=()=>$('#file').click();dz.onkeydown=e=>{if(e.key==='Enter'||e.key===' '){e.preventDefault();$('#file').click()}};
['dragover','dragleave','drop'].forEach(e=>dz.addEventListener(e,ev=>{ev.preventDefault();dz.classList.toggle('ov',e==='dragover');if(e==='drop')take(ev.dataTransfer.files[0])}));
$('#file').onchange=e=>{take(e.target.files[0]);e.target.value=''};
function take(f){currentFloodFile=f;const fr=$('#fr');if(!f||!f.type.startsWith('image/')){fr.innerHTML='<span style="color:var(--bad)">Please choose an image file.</span>';return}
if(f.size>10e6){fr.innerHTML='<span style="color:var(--bad)">Image is over 10 MB.</span>';return}
const rd=new FileReader();rd.onload=()=>{const im=$('#img');im.onload=()=>analyse(f.name);im.src=rd.result;$('#pv').style.display='block'};rd.readAsDataURL(f)}
async function analyse(name){
 const fr=$('#fr');$('#scan').style.display=RM?'none':'block';
 fr.innerHTML='<span style="color:var(--cy)" role="status">Scanning image locally…</span>';
 try{
  const im=$('#img'),canvas=document.createElement('canvas'),ctx=canvas.getContext('2d',{willReadFrequently:true});
  const scale=Math.min(1,320/Math.max(im.naturalWidth,im.naturalHeight));canvas.width=Math.max(1,Math.round(im.naturalWidth*scale));canvas.height=Math.max(1,Math.round(im.naturalHeight*scale));ctx.drawImage(im,0,0,canvas.width,canvas.height);
  const data=ctx.getImageData(0,0,canvas.width,canvas.height).data;let water=0,valid=0;
  for(let i=0;i<data.length;i+=16){const r=data[i],g=data[i+1],b=data[i+2],max=Math.max(r,g,b),min=Math.min(r,g,b);if(max-min>18&&b>r*1.12&&b>g*1.02&&b>65)water++;valid++;}
  const ratio=valid?water/valid:0,cls=ratio>.23?'POSSIBLE WATER / FLOODING':ratio>.11?'UNCERTAIN':'NO STRONG WATER-COLOUR SIGNAL',col=ratio>.23?'var(--bad)':ratio>.11?'var(--wa)':'var(--ok)';
  $('#scan').style.display='none';
  fr.innerHTML=`<b>Local image scan <span class="tag">HEURISTIC · NOT AI</span></b><div class="res" style="color:${col};font-size:22px">${cls}</div><p>Blue-colour pixel ratio: <b>${(ratio*100).toFixed(1)}%</b></p><small style="color:var(--mu)">This checks image colours only. It cannot reliably identify floodwater, distinguish sky/paint/reflections, measure water depth, or determine road safety. Verify conditions in person and contact emergency services when needed.</small><p><button class="btn gh" id="saveFloodReport">Save local report</button></p>`;
  const report={id:'LOCAL-'+Date.now(),name,location:$('#loc').value.trim()||'Location not provided',result:cls,ratio:+ratio.toFixed(3),time:new Date().toLocaleString()};
  $('#saveFloodReport').onclick=()=>{if(!demoSession){showAuth('login','Sign in before saving a private flood report.');return;}const reports=JSON.parse(localStorage.getItem(reportKey())||'[]');reports.unshift({...report,owner:demoSession.id});localStorage.setItem(reportKey(),JSON.stringify(reports.slice(0,50)));refreshProfileStats();renderLocalReports();fr.insertAdjacentHTML('beforeend','<p style="color:var(--ok)">Report saved in this browser.</p>');};
 }catch(e){$('#scan').style.display='none';fr.innerHTML='<span style="color:var(--bad)">Could not scan this image in your browser. Try another image.</span>';}
}
function reportKey(){return 'aquasense_reports_'+(demoSession?.id||'guest')}function renderLocalReports(){const reports=JSON.parse(localStorage.getItem(reportKey())||'[]');$('#fh').innerHTML=reports.length?reports.map(r=>`<div><b>${esc(r.result)}</b> · ${esc(r.location)}<br><small style="color:var(--mu)">${esc(r.name)} · ${esc(r.time)}</small></div>`).join(''):'<div style="color:var(--mu)">No saved local reports yet.</div>';}
renderLocalReports();

function addAlert(){const m=$('#am').value.trim();if(!m)return;pushAlert($('#sev').value,null,m);$('#am').value=''}
$('#al').onclick=addAlert;$('#am').onkeydown=e=>{if(e.key==='Enter')addAlert()};
const SV={High:'#ef4444',Medium:'#f97316',Low:'#facc15'};
function incList(){const a=$('#fs').value,v=$('#fv').value,l=DATA.floods.filter(f=>(a==='all'||f.status===a)&&(v==='all'||f.sev===v));$('#inc').innerHTML=l.length?l.map(f=>`<div><span class="dot" style="color:${SV[f.sev]}"></span><b>${f.id}</b> ${esc(f.place)}, ${wardById(f.ward).name} · ${f.sev} · ${f.status}<br><small style="color:var(--mu)">${f.lat}, ${f.lng} · reported ${f.t} · simulated · no photo attached</small> <button class="btn gh" style="padding:3px 12px;font-size:12px" data-inc="${f.id}">View on map</button></div>`).join(''):'<div style="color:var(--mu)">No incidents match.</div>'}
$('#fs').onchange=$('#fv').onchange=incList;$('#inc').onclick=e=>{const id=e.target.dataset.inc;if(id){MAP.focus='inc:'+id;location.hash='#water'}};incList();
