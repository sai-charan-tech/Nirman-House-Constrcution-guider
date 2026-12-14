"use strict";
(()=>{
const $=s=>document.querySelector(s);
let RM=false;function motion(){RM=document.documentElement.dataset.motion==='off'}motion();document.addEventListener('portfolio-motion',motion);
/* ---------- 3D scene ---------- */
const H=(x,z)=>Math.min((Math.hypot(x+6,z+4)-7.5)*.65,1.6*Math.sin(x*.25)*Math.cos(z*.22)+2.2*Math.exp(-((x-12)**2+(z-8)**2)/60)-4*Math.exp(-((x+6)**2+(z+4)**2)/40)+1.9);
let scene3d=null;
(function(){const box=$('#gl');let R;try{const canvas=document.createElement('canvas');const context=canvas.getContext('webgl2',{antialias:true,alpha:true}) || canvas.getContext('webgl',{antialias:true,alpha:true});if(!context)throw Error('Use the canvas renderer');R=new THREE.WebGLRenderer({canvas,context,antialias:true,alpha:true})}catch(e){return renderPlan(box)}
R.setPixelRatio(Math.min(devicePixelRatio,1.7));box.appendChild(R.domElement);
const S=new THREE.Scene(),C=new THREE.PerspectiveCamera(38,1,.1,200),T=new THREE.Vector3(1,.6,-3);
S.add(new THREE.HemisphereLight(0xcfe6ff,0x203040,.95));const L=new THREE.DirectionalLight(0xffffff,.9);L.position.set(10,20,8);S.add(L);
const G=new THREE.PlaneGeometry(40,40,80,80);G.rotateX(-Math.PI/2);const p=G.attributes.position,col=[],cA=new THREE.Color('#b9a56f'),cB=new THREE.Color('#3d7b57'),cC=new THREE.Color('#9cc79a'),c=new THREE.Color();
for(let i=0;i<p.count;i++){const h=H(p.getX(i),p.getZ(i));p.setY(i,h);const t=Math.min(Math.max((h+1)/4,0),1);t<.4?c.copy(cA).lerp(cB,t/.4):c.copy(cB).lerp(cC,(t-.4)/.6);col.push(c.r,c.g,c.b)}
G.setAttribute('color',new THREE.Float32BufferAttribute(col,3));G.computeVertexNormals();
S.add(new THREE.Mesh(G,new THREE.MeshStandardMaterial({vertexColors:true,flatShading:true,roughness:.95})));
S.add(new THREE.Mesh(G,new THREE.MeshBasicMaterial({wireframe:true,color:0x9fc3e0,transparent:true,opacity:.07})));
const W=new THREE.Mesh(new THREE.CircleGeometry(7.5,60).rotateX(-Math.PI/2),new THREE.MeshStandardMaterial({color:0x3aa0d8,transparent:true,opacity:.75,roughness:.2}));W.position.set(-6,0,-4);S.add(W);
function ring(a,b,color){const g=new THREE.RingGeometry(a,b,72,10).rotateX(-Math.PI/2),q=g.attributes.position;for(let i=0;i<q.count;i++)q.setY(i,Math.max(H(q.getX(i)-6,q.getZ(i)-4),0)+.09);const m=new THREE.Mesh(g,new THREE.MeshBasicMaterial({color,transparent:true,opacity:.4,side:2,depthWrite:false}));m.position.set(-6,0,-4);S.add(m);return m}
const red=ring(7.5,12.5,0xe5484d),yel=ring(12.5,17.5,0xf5b73a);yel.material.opacity=.26;
const PG=new THREE.PlaneGeometry(3,3,6,6).rotateX(-Math.PI/2),pm=new THREE.MeshBasicMaterial({color:0x34b36b,transparent:true,opacity:.6,side:2,depthWrite:false});
S.add(new THREE.Mesh(PG,pm),new THREE.Mesh(PG,new THREE.MeshBasicMaterial({wireframe:true,color:0xffffff,transparent:true,opacity:.55})));
const bg=new THREE.BoxGeometry(2,.55,2).translate(0,.275,0),B=new THREE.Mesh(bg,new THREE.MeshStandardMaterial({color:0xf2f6fb,roughness:.5}));B.add(new THREE.LineSegments(new THREE.EdgesGeometry(bg),new THREE.LineBasicMaterial({color:0x14243a})));S.add(B);
scene3d={place(m,floors,hex){const x=-6+7.5+m/20,q=PG.attributes.position;for(let i=0;i<q.count;i++){const wx=x+(i%7-3)*.5,wz=-4+(Math.floor(i/7)-3)*.5;q.setXYZ(i,wx,Math.max(H(wx,wz),0)+.1,wz)}q.needsUpdate=true;PG.computeBoundingSphere();pm.color.setHex(hex);B.position.set(x,Math.max(H(x,-4),0)+.1,-4);B.scale.y=floors}};
let az=.32,ca=.78,rad=46,drag=0,lx=0,ly=0,vis=true;
function size(){const w=box.clientWidth,h=box.clientHeight;R.setSize(w,h);C.aspect=w/h;C.updateProjectionMatrix();rad=46/Math.min(1,w/h*1.05)}new ResizeObserver(size).observe(box);size();
box.addEventListener('reset-orbit',()=>{az=.32;ca=.78;drag=0});
box.onpointerdown=e=>{drag=1;lx=e.clientX;ly=e.clientY;box.setPointerCapture(e.pointerId)};box.onlostpointercapture=box.onpointercancel=box.onpointerup=()=>drag=0;
box.onkeydown=e=>{if(!e.key.startsWith('Arrow'))return;e.preventDefault();az+=e.key==='ArrowLeft'?-.16:e.key==='ArrowRight'?.16:0;ca=Math.min(1.2,Math.max(.18,ca+(e.key==='ArrowDown'?-.1:e.key==='ArrowUp'?.1:0)))};

box.onpointermove=e=>{if(!drag)return;az-=(e.clientX-lx)*.006;ca=Math.min(1.2,Math.max(.15,ca+(e.clientY-ly)*.004));lx=e.clientX;ly=e.clientY};
new IntersectionObserver(e=>vis=e[0].isIntersecting).observe(box);
(function loop(t){requestAnimationFrame(loop);if(!vis)return;if(!drag&&!RM)az+=.0016;C.position.set(T.x+rad*Math.cos(ca)*Math.sin(az),T.y+rad*Math.sin(ca),T.z+rad*Math.cos(ca)*Math.cos(az));C.lookAt(T);
if(!RM){W.position.y=Math.sin(t/900)*.03;red.material.opacity=.4+.14*Math.sin(t/450)}R.render(S,C)})(0)})();
/* ---------- verdict panel ---------- */
const d=$('#d'),fl=$('#fl'),cbs=[...document.querySelectorAll('.cb input')];let score=70,shown=70;
let counter;function tw(){cancelAnimationFrame(counter);if(RM)shown=score;shown+=(score-shown)/6;if(Math.abs(score-shown)<.5)shown=score;$('#sc').textContent=Math.round(shown);if(shown!==score)counter=requestAnimationFrame(tw)}
function calc(){const m=+d.value;let s=100,red=0,yel=0;const rs=[];
if(m<100){s-=30;red=1;rs.push('Plot is within the buffer distance of a water body.')}else if(m<200){s-=12;yel=1;rs.push('Plot is close to a water body and is within twice the sample buffer.')}
cbs.forEach(c=>{if(c.checked){s-=+c.value;red=1;rs.push(c.dataset.r)}});
if(!rs.length)rs.push('None of the selected checks flagged the sample plot.');
const k=red?'RED':yel?'YELLOW':'GREEN';score=Math.max(0,s);$('#st').textContent=k;$('#st').className='chip '+k;$('#rs').innerHTML=rs.map(r=>'<li>'+r+'</li>').join('');
$('#dv').textContent=m+' m';$('#fv').textContent=fl.value+(fl.value>1?' floors':' floor');
scene3d&&scene3d.place(m,+fl.value,{RED:0xe5484d,YELLOW:0xf5b73a,GREEN:0x34b36b}[k]);tw()}
[d,fl,...cbs].forEach(e=>e.addEventListener('input',calc));calc();


$('#reset-scene').onclick=()=>{d.value=d.defaultValue;fl.value=fl.defaultValue;cbs.forEach(c=>c.checked=false);$('#gl').dispatchEvent(new Event('reset-orbit'));calc()};
function renderPlan(box){window.projectPlan(box,"nirman",controller=>{scene3d=controller})}
})();
