/* DEMAND */
$('#ward').innerHTML=DATA.wards.map(w=>`<option value="${w.id}">${w.name}</option>`).join('');
$('#mon').innerHTML='Jan Feb Mar Apr May Jun Jul Aug Sep Oct Nov Dec'.split(' ').map((m,i)=>`<option value="${i}">${m}</option>`).join('');$('#mon').value=new Date().getMonth();
$('#dow').innerHTML='Mon Tue Wed Thu Fri Sat Sun'.split(' ').map(m=>`<option>${m}</option>`).join('');
$('#ward').onchange=()=>{const w=wardById($('#ward').value),d=DATA.today,x=rec(w,d),y=rec(w,ad(d,-1));$('#pop').value=w.pop;$('#hist').value=x.demand.toFixed(1);$('#prev').value=y.demand.toFixed(1);$('#supply').value=x.supply.toFixed(1);$('#rain').value=x.rain.toFixed(1);$('#temp').value=x.temp.toFixed(0);$('#mon').value=x.m;$('#dow').selectedIndex=(new Date(d+'T00:00:00Z').getUTCDay()+6)%7};
let dc,forecastRun=0;$('#ward').onchange();
/* A result only belongs to the inputs that produced it: drop it (and any reply still on its way) when they change. */
function resetForecast(){forecastRun++;if(dc){dc.destroy();dc=null}$('#go').disabled=false;$('#out').innerHTML='<b>Result <span class="tag">DEMO</span></b><p class="sub">Run a prediction to see results.</p>'}
['ward','pop','hist','prev','supply','rain','temp','mon','dow'].forEach(id=>$('#'+id).addEventListener('change',resetForecast));
$('#go').onclick=async()=>{const v=id=>parseFloat($('#'+id).value),pop=v('pop'),h=v('hist'),pv=v('prev'),supply=v('supply'),rn=v('rain'),tp=v('temp'),out=$('#out');
if(![pop,h,pv,supply,rn,tp].every(Number.isFinite)||pop<=0||h<=0||pv<0||supply<0||rn<0||tp<-10||tp>55){out.innerHTML='<b>Result</b><p style="color:var(--bad)">Enter valid values: population and consumption must be above 0, rainfall cannot be negative.</p>';return}
const run=++forecastRun;$('#go').disabled=true;
out.innerHTML='<b>Result</b><p class="sub">Connecting to the trained water-demand model…</p>';
try{
 const target=new Date();target.setDate(target.getDate()+1);const targetDate=target.getFullYear()+'-'+String(target.getMonth()+1).padStart(2,'0')+'-'+String(target.getDate()).padStart(2,'0');
 const result=await AquaApi.ml.predictDemand({localityCode:$('#ward').value,targetDate:targetDate,populationEstimate:Math.round(pop),rainfallMm:rn,temperatureC:tp,previousDemandMl:pv});
 if(run!==forecastRun)return;
 const pred=Number(result.predictedDemandMl),short=Math.max(0,pred-supply),pct=pred>0?short/pred*100:0,tk=Math.ceil(short*1e6/12000),risk=pct>=35?'CRITICAL':pct>=20?'HIGH':pct>=8?'MODERATE':'LOW',st=risk==='LOW'?['Low','#34d399']:risk==='MODERATE'?['Moderate','#fbbf24']:risk==='HIGH'?['High','#f97316']:['Critical','#f87171'];
 if(dc)dc.destroy();
 out.innerHTML=`<b>ML Model Result <span class="tag">${esc(result.modelName)}</span></b><div class="res">${pred.toFixed(2)} ML/day</div><p>Estimated shortage vs entered supply: <b>${short.toFixed(2)} ML/day</b><br>Indicative tankers (12 kL each): <b>${tk.toLocaleString()}</b><br>Indicative shortage risk: <span class="pill" style="background:${st[1]}">${st[0]}</span></p><canvas id="dc"></canvas><b>AI decision-support insights</b><ul>${(result.decisionInsights||[]).map(x=>`<li>${esc(x)}</li>`).join('')}</ul><small style="color:var(--mu)">${esc(result.note||'Forecast estimate; validate against verified municipal data.')} · Model version ${esc(result.modelVersion)}</small>${short>0?'<p><button class="btn" id="mkal">Create shortage alert</button> <a class="btn gh" href="#water" id="mkmp">Show on map</a></p>':''}`;
 if($('#mkal')){$('#mkal').onclick=()=>pushAlert('Shortage',$('#ward').value,`ML forecast shortage ${short.toFixed(2)} ML/day, about ${tk} tankers (prediction)`,'p'+Date.now());$('#mkmp').onclick=()=>{MAP.focus='ward:'+$('#ward').value}}
 dc=new Chart($('#dc'),{type:'bar',data:{labels:['Historical','Previous','ML forecast'],datasets:[{data:[h,pv,+pred.toFixed(2)],backgroundColor:[bl,'#6b8cff',cy]}]},options:{plugins:{legend:{display:false}}}});
}catch(error){
  if(run!==forecastRun)return;
  const status=error&&error.status,code=error&&error.code;
  const msg=status===401?'Please sign in to use the ML forecast.':code==='MODEL_NOT_TRAINED'?'No demand model has been trained yet (see README, "Train the model").':(error&&error.message)||'The ML prediction could not be completed.';
  const retry=(status===0||status>=500)&&code!=='MODEL_NOT_TRAINED';
  out.innerHTML=`<b>Forecast unavailable</b><p style="color:var(--bad)">${esc(msg)}</p>${retry?'<p><button class="btn gh" type="button" id="retryPredict">Try again</button></p>':''}`;
  if(retry&&$('#retryPredict'))$('#retryPredict').onclick=()=>{out.focus();$('#go').click()};}
finally{if(run===forecastRun)$('#go').disabled=false}
}
