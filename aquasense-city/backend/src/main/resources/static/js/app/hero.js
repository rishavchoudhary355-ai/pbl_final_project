const PHOTO_BASE="img/hero/",COMMONS="https://commons.wikimedia.org/wiki/",
/* Real photographs of Bengaluru and other parts of Karnataka, from Wikimedia Commons (free-licensed; see each file page). Place copies in img/hero/ (scripts/download-hero-photos.ps1) to serve them locally. */
HERO_PHOTOS=[
 ['Vidhan_Souda_Karnataka.jpg','Vidhana Soudha, Bengaluru'],
 ['Glasshouse_and_fountain_at_lalbagh.jpg','Lalbagh Botanical Garden, Bengaluru'],
 ['Bangalore_Palace.jpg','Bangalore Palace, Bengaluru'],
 ['Mysore_Palace_Morning.jpg','Mysore Palace, Mysuru'],
 ['Brindavan_Gardens.JPG','Brindavan Gardens, Krishnarajasagara (Mandya)'],
 ['Hampi_virupaksha_temple.jpg','Virupaksha Temple, Hampi (Vijayanagara)'],
 ['Jog_Falls_05092016.jpg','Jog Falls, Sharavati river (Shivamogga)'],
 ['NW_Ghats_Central_Harangi_Reservoir_Apr24_A7C_10575.jpg','Harangi Reservoir, Kodagu (Western Ghats)'],
 ['Bhagamandala_Birdseye_View_Coorg_Feb24_A7C_09524.jpg','Bhagamandala, Kodagu'],
 ['Shola_Grasslands_and_forests_in_the_Kudremukh_National_Park,_Western_Ghats,_Karnataka.jpg','Kudremukh, Chikkamagaluru (Western Ghats)']
],srcs=k=>{const f=HERO_PHOTOS[k][0];return[PHOTO_BASE+f,COMMONS+'Special:FilePath/'+encodeURIComponent(f)+'?width=1920']};
/* Home hero: crossfading photo slideshow (changes every 6 s, preloads the next photo, skips photos that fail to load, pauses when the tab is hidden, no autoplay under reduced motion) */
const heroShow=(function(){const L=[...document.querySelectorAll('.hero .hs')],dots=$('#heroDots'),cr=$('#heroCredit'),SEC=6000;let i=-1,top=0,timer=null,busy=false;
const memo={},probe=u=>new Promise(r=>{const m=new Image();m.onload=()=>r(true);m.onerror=()=>r(false);m.src=u}),
load=k=>memo[k]||(memo[k]=(async()=>{for(const u of srcs(k))if(await probe(u))return u;return null})());
dots.innerHTML=HERO_PHOTOS.map((_,k)=>`<button type="button" aria-label="Show photo ${k+1}"></button>`).join('');
async function go(n){if(busy)return;busy=true;const N=HERO_PHOTOS.length;for(let t=0;t<N;t++){const k=((n+t)%N+N)%N,u=await load(k);if(u){const nx=L[1-top];nx.style.backgroundImage=`url("${u}")`;nx.classList.add('on');L[top].classList.remove('on');top=1-top;i=k;[...dots.children].forEach((b,j)=>b.classList.toggle('on',j===k));cr.innerHTML=`${esc(HERO_PHOTOS[k][1])} · Photo: <a href="${COMMONS}File:${encodeURIComponent(HERO_PHOTOS[k][0])}" target="_blank" rel="noopener">Wikimedia Commons</a>`;load((k+1)%N);break}}busy=false}
function tick(){if(!document.hidden&&location.hash.slice(1)in{'':1,home:1})go(i+1)}
function start(){stop();if(i<0)go(0);if(!RM)timer=setInterval(tick,SEC)}function stop(){clearInterval(timer);timer=null}
const reset=()=>{if(timer)start()};
$('#heroNext').onclick=()=>{go(i+1);reset()};$('#heroPrev').onclick=()=>{go(i-1);reset()};dots.onclick=e=>{const k=[...dots.children].indexOf(e.target);if(k>=0){go(k);reset()}};
return{start,stop}})();
function changeHeroPhoto(){}
