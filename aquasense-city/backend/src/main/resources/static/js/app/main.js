renderAlerts();
$$('.kpi').forEach((k,i)=>{const go=()=>{location.hash=['#water','#demand','#flood','#water','#demand'][i]};k.tabIndex=0;k.setAttribute('role','link');k.onclick=go;k.onkeydown=e=>{if(e.key==='Enter')go()}});

route();
