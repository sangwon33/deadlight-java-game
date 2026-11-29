/* Original procedural audio for Deadlight. Node.js only; no downloaded samples. */
const fs=require('fs'),path=require('path');
const root=path.resolve(__dirname,'..'),sr=44100,TAU=2*Math.PI;
const folder=path.join(root,'assets/audio/added');fs.mkdirSync(folder,{recursive:true});
let seed=0xdead1129;
function rand(){seed^=seed<<13;seed^=seed>>>17;seed^=seed<<5;return (seed>>>0)/4294967296*2-1;}
function buffer(seconds){return new Float64Array(Math.round(seconds*sr));}
function noise(a,at,length,amp,cut=1800,attack=.006){
 let low=0,slow=0,k=1-Math.exp(-TAU*cut/sr),s=1-Math.exp(-TAU*90/sr);
 for(let i=0,n=Math.round(length*sr);i<n;i++){let t=i/sr;low+=k*(rand()-low);slow+=s*(low-slow);let e=Math.min(1,t/attack)*Math.pow(Math.max(0,1-t/length),1.7);let j=Math.round(at*sr)+i;if(j>=0&&j<a.length)a[j]+=(low-slow)*e*amp;}
}
function tone(a,at,length,f,amp,decay=6,ratio=1){
 for(let i=0,n=Math.round(length*sr);i<n;i++){let t=i/sr,env=Math.min(1,t/.003)*Math.exp(-decay*t/length)*(1-t/length);let j=Math.round(at*sr)+i;if(j>=0&&j<a.length)a[j]+=Math.sin(TAU*f*t*ratio)*env*amp;}
}
function sweep(a,at,length,f0,f1,amp){
 for(let i=0,n=Math.round(length*sr);i<n;i++){let t=i/sr,q=t/length,j=Math.round(at*sr)+i;if(j>=0&&j<a.length)a[j]+=Math.sin(TAU*(f0*t+(f1-f0)*t*t/(2*length)))*Math.sin(Math.PI*q)**2*amp;}
}
function ring(a,at,f,amp=.3,length=.3){for(let [r,g,d] of [[1,1,5],[2.71,.32,8],[4.09,.12,11]])tone(a,at,length,f,amp*g,d,r);}
function echo(a,delays=[.031,.067,.113],gain=.15){let source=a.slice();for(let d of delays){let lag=Math.round(d*sr);for(let i=lag;i<a.length;i++)a[i]+=source[i-lag]*gain;gain*=.65;}}
const manifest=[];
function wav(file,channels,{peak=.76,loop=false}={}){
 const n=channels[0].length;let max=0,dc=0,sum=0;
 for(const a of channels){if(!loop)for(let i=0;i<n;i++)a[i]*=Math.min(1,i/(sr*.002),(n-1-i)/(sr*.015));for(let v of a)max=Math.max(max,Math.abs(v));}
 const gain=max>0?peak/max:1,b=Buffer.alloc(44+n*channels.length*2);
 b.write('RIFF',0);b.writeUInt32LE(b.length-8,4);b.write('WAVEfmt ',8);b.writeUInt32LE(16,16);b.writeUInt16LE(1,20);b.writeUInt16LE(channels.length,22);b.writeUInt32LE(sr,24);b.writeUInt32LE(sr*channels.length*2,28);b.writeUInt16LE(channels.length*2,32);b.writeUInt16LE(16,34);b.write('data',36);b.writeUInt32LE(b.length-44,40);
 for(let i=0;i<n;i++)for(let c=0;c<channels.length;c++){let v=channels[c][i]*gain;dc+=v;sum+=v*v;b.writeInt16LE(Math.round(Math.max(-1,Math.min(1,v))*32767),44+(i*channels.length+c)*2);}
 fs.mkdirSync(path.dirname(file),{recursive:true});fs.writeFileSync(file,b);manifest.push({file:path.relative(path.join(root,'assets'),file).replaceAll('\\','/'),seconds:n/sr,channels:channels.length,peak,rms:Math.sqrt(sum/(n*channels.length)),dc:dc/(n*channels.length),loop});
}
function softenImpact(a,name){
 // Preserve the authored attack, but remove the repeated high metallic ping.
 // No randomness here: unrelated effects and the boss music stay byte-identical.
 const cut=name==='critical'?1450:name==='thrust-hit'?1350:1150;
 tone(a,.003,.15,name==='thrust-hit'?205:165,name==='critical'?.16:.30,5);
 if(name==='critical'){tone(a,.02,.22,330,.2,5);tone(a,.065,.20,440,.14,5);}
 const k=1-Math.exp(-TAU*cut/sr);let first=0,second=0;
 for(let i=0;i<a.length;i++){first+=k*(a[i]-first);second+=k*(first-second);a[i]=Math.tanh(second*1.8)/1.8;}
}
function softenMotion(a,name){
 // Rounded cloth/air movement instead of a bright hiss or metallic overtone.
 const cut=name==='jump'?700:name==='swing-heavy'?850:1050;
 const k=1-Math.exp(-TAU*cut/sr);let first=0,second=0;
 for(let i=0;i<a.length;i++){
  first+=k*(a[i]-first);second+=k*(first-second);
  a[i]=second*Math.min(1,i/(sr*.012));
 }
}
function effect(name,seconds,make){
 let a=buffer(seconds);make(a);echo(a);
 const impact=['hit-metal','thrust-hit','critical'].includes(name);
 const motion=['swing-light','swing-heavy','jump'].includes(name);
 if(impact)softenImpact(a,name);
 if(motion)softenMotion(a,name);
 // Filtering adds body; leave peak headroom for overlapping combat sounds.
 wav(path.join(folder,name+'.wav'),[a],{peak:impact?.64:motion?.60:.76});
}
effect('swing-light',.26,a=>{noise(a,0,.18,1.8,1100,.025);sweep(a,0,.14,260,105,.16);});
effect('swing-heavy',.38,a=>{noise(a,0,.27,2.2,800,.03);sweep(a,0,.21,200,65,.3);ring(a,.075,145,.05,.26);});
effect('hit-metal',.3,a=>{noise(a,0,.065,2.4,4200,.001);sweep(a,0,.07,190,65,.45);ring(a,0,790,.32,.27);});
effect('thrust-hit',.37,a=>{noise(a,0,.065,2.4,3100,.001);sweep(a,0,.1,260,55,.55);ring(a,.005,620,.38,.32);});
effect('critical',.42,a=>{ring(a,0,1320,.38,.35);ring(a,.035,1980,.18,.3);noise(a,0,.045,.35,6500,.001);});
effect('thrust',.4,a=>{noise(a,0,.25,2.3,2700,.014);sweep(a,0,.18,330,70,.32);ring(a,.04,470,.12,.26);});
effect('ranged-shot',.24,a=>{noise(a,0,.11,1.8,3700,.001);ring(a,0,1210,.2,.14);sweep(a,.015,.09,440,160,.13);});
// Periodic texture: integer-cycle tones and modulation meet at the loop boundary.
{let a=buffer(.8);for(let i=0;i<a.length;i++){let t=i/sr;a[i]=(.55*Math.sin(TAU*110*t)+.2*Math.sin(TAU*275*t)+.08*Math.sin(TAU*495*t))*(.78+.13*Math.cos(TAU*2.5*t));}wav(path.join(folder,'charge-loop.wav'),[a],{peak:.6,loop:true});}
effect('skill-ready',.68,a=>{ring(a,0,587.33,.28,.6);ring(a,.10,880,.2,.52);ring(a,.21,1174.66,.14,.42);});
effect('jump',.2,a=>{noise(a,0,.12,1.4,700,.012);sweep(a,0,.12,95,150,.12);});
effect('dash',.25,a=>{noise(a,0,.19,1.7,2300,.008);sweep(a,0,.15,180,90,.13);});
effect('land',.3,a=>{noise(a,0,.16,2.2,750,.001);sweep(a,0,.12,105,35,.6);noise(a,.028,.12,.5,3600,.001);});
for(let n=0;n<2;n++)effect('step-'+(n?'b':'a'),.17,a=>{noise(a,0,.065,1.7,1100+n*160,.001);noise(a,.022,.07,.45,4000,.001);tone(a,0,.055,95+n*14,.13,9);});
effect('potion-heal',.85,a=>{ring(a,0,1260,.15,.22);for(let i=0;i<5;i++)sweep(a,.035+i*.035,.06,330+i*65,180+i*40,.13);ring(a,.15,440,.28,.6);ring(a,.27,660,.19,.5);});
effect('potion-power',.85,a=>{ring(a,0,1160,.14,.2);noise(a,.08,.24,.5,900,.02);ring(a,.12,146.83,.5,.65);ring(a,.22,220,.25,.6);});
effect('potion-haste',.8,a=>{ring(a,0,1480,.13,.18);noise(a,.04,.4,1.4,3400,.05);ring(a,.17,660,.17,.5);ring(a,.28,880,.15,.45);});
effect('buff-end',.46,a=>{ring(a,0,660,.2,.28);ring(a,.12,440,.18,.28);});
effect('coin',.38,a=>{ring(a,0,1810,.3,.3);ring(a,.035,2390,.15,.25);});
effect('purchase',.55,a=>{ring(a,0,900,.22,.3);ring(a,.12,1350,.24,.35);noise(a,0,.055,.4,1800,.001);});
effect('deny',.23,a=>{noise(a,0,.08,1.4,580,.001);tone(a,0,.14,130,.25,7);});
effect('ui-step',.12,a=>{noise(a,0,.035,.8,1900,.001);ring(a,0,980,.13,.09);});
effect('ui-confirm',.3,a=>{ring(a,0,740,.23,.24);ring(a,.035,1110,.13,.23);noise(a,0,.025,.4,2200,.001);});
effect('enemy-warning',.33,a=>{noise(a,0,.2,1.8,1700,.025);ring(a,.02,360,.25,.27);});
effect('boss-warning',.56,a=>{noise(a,0,.37,1.7,1000,.035);sweep(a,.015,.32,90,155,.45);ring(a,.03,280,.3,.45);});
effect('jet-warning',.45,a=>{noise(a,0,.37,1.8,2900,.07);sweep(a,.07,.23,170,310,.08);});
effect('jet-fire',.65,a=>{noise(a,0,.5,2.7,1900,.005);sweep(a,0,.2,120,35,.5);});
effect('crumble',.55,a=>{for(let i=0;i<6;i++){noise(a,i*.044,.09,1.4-i*.1,1000+i*280,.001);tone(a,i*.044,.07,95+i*23,.15,8);}});
effect('enemy-down',.5,a=>{noise(a,0,.3,1.6,1100,.008);sweep(a,0,.22,180,43,.4);});
// Incoming damage is a dark body/cloth impact, deliberately without the outgoing metallic ring.
effect('player-hurt',.52,a=>{noise(a,0,.12,2.1,420,.002);sweep(a,0,.18,145,38,.75);noise(a,.045,.32,.65,850,.024);tone(a,.025,.24,63,.18,9);});
effect('boss-down',2.4,a=>{sweep(a,0,.65,95,35,.28);for(let [i,f] of [293.665,440,587.33,880].entries())ring(a,i*.16,f,.26-i*.035,1.7);});
effect('player-down',1.4,a=>{ring(a,0,220,.3,1.2);ring(a,.13,146.83,.32,1.1);noise(a,0,.6,.45,800,.02);});
effect('supply',.48,a=>{noise(a,0,.13,1.4,1100,.005);noise(a,.07,.2,.7,2100,.008);ring(a,.13,740,.2,.3);});

// 8 bars, 80 BPM: bowed minor harmony, low heartbeat and restrained metallic accents.
// All tails wrap into the buffer, so the 24-second battle cue loops without a gap.
{const seconds=24,beat=.75,N=Math.round(seconds*sr),L=buffer(seconds),R=buffer(seconds);
 function note(start,length,f,amp,kind,pan=0){
  for(let i=0,n=Math.round(length*sr);i<n;i++){let t=i/sr,q=t/length,e,voice;
   if(kind==='pad'){e=Math.sin(Math.PI*q)**1.5;voice=Math.sin(TAU*f*t)+.22*Math.sin(TAU*f*2*t)+.08*Math.sin(TAU*f*3*t);}
   else if(kind==='pulse'){e=Math.min(1,t/.007)*Math.exp(-t*18);voice=Math.sin(TAU*(f*t-16*t*t))+rand()*.06;}
   else{e=Math.min(1,t/.004)*Math.exp(-q*7)*(1-q);voice=Math.sin(TAU*f*t)+.17*Math.sin(TAU*f*2.71*t);}
   let j=(Math.round(start*sr)+i)%N,v=voice*e*amp;L[j]+=v*(1-pan*.35);R[j]+=v*(1+pan*.35);
  }
 }
 let roots=[73.416,58.27,87.307,65.406],thirds=[1.189207,1.259921,1.259921,1.259921];
 for(let bar=0;bar<4;bar++){let start=bar*6,f=roots[bar];for(let [j,m] of [1,thirds[bar],1.498307].entries())note(start-.3+seconds,6.6,f*m,.075,'pad',(j-1)*.65);}
 for(let i=0;i<32;i++){let f=roots[Math.floor(i/8)];note(i*beat,.55,53,.2,'pulse');note(i*beat+.20,.3,46,.085,'pulse');if(i%2===0)note(i*beat,1.25,f,.09,'bell',-.25);if(i%4===2)note(i*beat+.375,1.3,f*2.9966,.04,'bell',.6);}
 for(let c of [L,R]){let src=c.slice();for(let lag of [.1875,.375,.75]){let n=Math.round(lag*sr),g=lag===.75?.12:.18;for(let i=0;i<N;i++)c[i]+=src[(i-n+N)%N]*g;}}
 wav(path.join(root,'assets/music/boss_ritual.wav'),[L,R],{peak:.64,loop:true});
}
fs.writeFileSync(path.join(folder,'manifest.json'),JSON.stringify({author:'Deadlight project — original procedural synthesis',sampleRate:sr,format:'PCM signed 16-bit WAV',seed:'0xdead1129',assets:manifest},null,2)+'\n');
console.log('Generated '+manifest.length+' original audio assets.');
for(let m of manifest)if(!Number.isFinite(m.rms)||m.rms<.005||Math.abs(m.dc)>.025)throw Error('Invalid audio: '+m.file);
