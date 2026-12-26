let lastPage=null;function route(){const h=(location.hash||'#home').slice(1);const p=document.getElementById(h)?.classList.contains('pg')?h:'home';
$$('.pg').forEach(e=>e.classList.toggle('on',e.id===p));$$('nav a').forEach(a=>a.classList.toggle('on',a.hash==='#'+p));
if(p==='home'&&lastPage!=='home')changeHeroPhoto();lastPage=p;window.heroCtl&&heroCtl.on(p==='home');if(p==='dashboard')dash();if(p==='water')wmap();if(h==='features')setTimeout(()=>$('#features').scrollIntoView({behavior:'smooth'}),50);else if(h!=='features')scrollTo(0,0)}
addEventListener('hashchange',()=>route());
