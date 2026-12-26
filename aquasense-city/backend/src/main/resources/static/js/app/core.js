const $=s=>document.querySelector(s),$$=s=>[...document.querySelectorAll(s)];
const cy='#22d3ee',bl='#3b82f6',RM=matchMedia('(prefers-reduced-motion:reduce)').matches,esc=t=>String(t).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));let inited={};
Chart.defaults.borderColor='rgba(120,220,255,.15)';
