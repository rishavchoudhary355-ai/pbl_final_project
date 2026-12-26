/* DASHBOARD (all values derived from DATA) */
const CH={},OPT=u=>({scales:{y:{title:{display:true,text:u}}}}),mkc=(id,c)=>{CH[id]&&CH[id].destroy();CH[id]=new Chart($(id),c)};
function cnt(e,T,d){const t0=performance.now();(function f(n){const p=RM?1:Math.min(1,(n-t0)/900);e.textContent=(T*(1-Math.pow(1-p,3))).toFixed(d);if(p<1)requestAnimationFrame(f)})(t0)}
function dash(){if(!inited.d){inited.d=1;Chart.defaults.color=getComputedStyle(document.documentElement).getPropertyValue('--mu').trim();Chart.defaults.animation=RM?false:{duration:600};
$('#dw').innerHTML='<option value="all">All localities</option>'+DATA.wards.map(w=>`<option value="${w.id}">${w.name}</option>`).join('');$('#dd').value=DATA.today;$('#dw').onchange=$('#dd').onchange=dash}
const wid=$('#dw').value,d=$('#dd').value||DATA.today,W=wid==='all'?DATA.wards:[wardById(wid)],R=W.map(w=>rec(w,d)),inW=a=>a.filter(x=>wid==='all'||x.ward===wid);
$('#stamp').textContent='Data date '+d+' · synthetic demonstration data';
cnt($('#k1'),W.length,0);cnt($('#k2'),R.reduce((a,r)=>a+r.demand,0),1);cnt($('#k3'),inW(DATA.floods).filter(f=>f.status==='Active').length,0);cnt($('#k4'),inW(DATA.points).length,0);cnt($('#k5'),R.filter(r=>r.short>0).length,0);
const ds=Array.from({length:14},(_,i)=>ad(d,i-13)),S=ds.map(x=>W.reduce((a,w)=>{const r=rec(w,x);a.d+=r.demand;a.s+=r.supply;return a},{d:0,s:0}));
$('#t1').textContent='Demand vs supply, '+(wid==='all'?'all localities':wardById(wid).name)+', 14 days to '+d+' (ML/day)';$('#t3').textContent='Locality-wise demand vs supply on '+d+' (ML/day)';
mkc('#c1',{type:'line',data:{labels:ds.map(x=>x.slice(5)),datasets:[{label:'Demand',data:S.map(o=>+o.d.toFixed(1)),borderColor:cy,tension:.3},{label:'Supply',data:S.map(o=>+o.s.toFixed(1)),borderColor:'#fbbf24',borderDash:[6,4],tension:.3,pointRadius:0}]},options:OPT('ML/day')});
mkc('#c2',{type:'bar',data:{labels:'JFMAMJJASOND'.split(''),datasets:[{label:'mm',data:DATA.R,backgroundColor:DATA.R.map((_,i)=>i===+d.slice(5,7)-1?cy:'#3b6fb6')}]},options:{...OPT('mm / month'),plugins:{legend:{display:false}}}});
const all=DATA.wards.map(w=>rec(w,d));mkc('#c3',{type:'bar',data:{labels:DATA.wards.map(w=>w.name),datasets:[{label:'Demand',data:all.map(r=>+r.demand.toFixed(1)),backgroundColor:cy},{label:'Supply',data:all.map(r=>+r.supply.toFixed(1)),backgroundColor:'#fbbf24'}]},options:OPT('ML/day')});
const fl=inW(DATA.floods),pt=inW(DATA.points);
mkc('#c4',{type:'doughnut',data:{labels:['High','Medium','Low'],datasets:[{data:['High','Medium','Low'].map(v=>fl.filter(f=>f.sev===v).length),backgroundColor:['#ef4444','#f97316','#facc15'],borderWidth:0}]}});
const ST=['Available','Low Availability','Temporarily Unavailable'];mkc('#c5',{type:'doughnut',data:{labels:ST,datasets:[{data:ST.map(v=>pt.filter(p=>p.status===v).length),backgroundColor:['#34d399','#fbbf24','#f87171'],borderWidth:0}]}});renderAlerts()}
