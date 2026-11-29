package com.example.pixelgame;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Disposable;
import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.Random;

/** Presentation-only event audio: separate random source, bounded voices and no combat mutations. */
final class GameAudio implements Disposable {
    enum Cue {
        SWING("swing-light",.58f,.08f), HEAVY_SWING("swing-heavy",.68f,.08f),
        HIT("hit-metal",.82f,.065f), THRUST_HIT("thrust-hit",.86f,.065f), CRITICAL("critical",.40f,.09f),
        HURT("player-hurt",.90f,.16f), CHARGE("charge-loop",.36f,0), THRUST("thrust",.75f,.14f), READY("skill-ready",.56f,.3f),
        JUMP("jump",.43f,.1f), DASH("dash",.54f,.12f), LAND("land",.50f,.16f),
        HEAL("potion-heal",.72f,.16f), POWER("potion-power",.75f,.16f), HASTE("potion-haste",.70f,.16f), BUFF_END("buff-end",.45f,.25f),
        COIN("coin",.45f,.13f), PURCHASE("purchase",.62f,.13f), DENY("deny",.42f,.2f),
        UI_STEP("ui-step",.30f,.055f), UI_CONFIRM("ui-confirm",.45f,.1f), SUPPLY("supply",.56f,.18f),
        SHOT("ranged-shot",.50f,.09f), WARNING("enemy-warning",.55f,.16f), BOSS_WARNING("boss-warning",.80f,.16f),
        JET_WARNING("jet-warning",.52f,.2f), JET_FIRE("jet-fire",.72f,.2f), CRUMBLE("crumble",.56f,.18f),
        ENEMY_DOWN("enemy-down",.54f,.14f), BOSS_DOWN("boss-down",.80f,2f), PLAYER_DOWN("player-down",.75f,1f);
        final String file; final float level, interval;
        Cue(String file,float level,float interval){this.file="audio/added/"+file+".wav";this.level=level;this.interval=interval;}
    }
    private record Voice(Sound sound,long id,float level){}
    private record State(int health,int phase){}
    private final EnumMap<Cue,Sound> sounds=new EnumMap<>(Cue.class);
    private final ArrayDeque<Voice> voices=new ArrayDeque<>();
    private final IdentityHashMap<Object,State> actors=new IdentityHashMap<>();
    private final IdentityHashMap<Object,Integer> mechanisms=new IdentityHashMap<>();
    private final Random variation=new Random(0xdead1129L);
    private final float[] last=new float[Cue.values().length];
    private float time,gain=1,oldVelocity,oldReady,power,haste;
    private int attacks,jumps,dashes; private boolean grounded,charging,waitingReady,victory;
    private long chargeVoice=-1; private Player tracked;
    GameAudio(){
        java.util.Arrays.fill(last,-1000);
        try{for(Cue c:Cue.values())sounds.put(c,Gdx.audio.newSound(Gdx.files.internal(c.file)));}
        catch(RuntimeException error){dispose();throw error;}
    }
    void effects(float value){
        value=MathUtils.clamp(value,0,1);if(Math.abs(value-gain)<.0001f)return;gain=value;
        if(gain==0){stopCharge();for(Voice v:voices)v.sound.stop(v.id);voices.clear();}
        else for(Voice v:voices)v.sound.setVolume(v.id,v.level*gain);
    }
    void play(Cue cue){play(cue,1,1,0);}
    private void play(Cue cue,float volume,float pitch,float pan){
        if(gain<=0||time-last[cue.ordinal()]<cue.interval)return;
        last[cue.ordinal()]=time;Sound sound=sounds.get(cue);if(sound==null)return;
        float level=MathUtils.clamp(cue.level*volume,0,1);
        long id=sound.play(level*gain,pitch,MathUtils.clamp(pan,-.7f,.7f));
        if(id>=0){while(voices.size()>=24){Voice old=voices.removeFirst();old.sound.stop(old.id);}voices.addLast(new Voice(sound,id,level));}
    }
    void hit(boolean thrust,boolean critical,boolean heavy){
        play(thrust?Cue.THRUST_HIT:Cue.HIT,heavy?1.12f:1,heavy?.86f:.96f+variation.nextFloat()*.08f,0);
        if(critical)play(Cue.CRITICAL);
    }
    void victory(){if(!victory){play(Cue.BOSS_DOWN);victory=true;}}
    void stopCharge(){if(chargeVoice>=0){Sound sound=sounds.get(Cue.CHARGE);if(sound!=null)sound.stop(chargeVoice);chargeVoice=-1;}}
    void resetWorld(Player player){
        stopCharge();actors.clear();mechanisms.clear();tracked=player;victory=false;waitingReady=false;
        if(player!=null)remember(player);
    }
    private void remember(Player p){
        oldVelocity=p.getVelocityY();grounded=p.isGrounded();charging=p.isChargingSkill();
        attacks=p.getAttackCount();jumps=p.getJumpCount();dashes=p.getDashCount();oldReady=p.getSkillReadyFlash();
        power=p.getAttackPotionTimer();haste=p.getHastePotionTimer();
    }
    void update(float dt,boolean active,Player p,Iterable<Enemy> enemies,FallenGod boss,
                LamplighterEncounter lamp,SideBossEncounter side,WorldGimmicks world){
        time+=Math.max(0,dt);
        if(p!=tracked)resetWorld(p);
        if(!active||p==null||!p.isAlive()){stopCharge();if(p!=null)remember(p);return;}
        if(p.getAttackCount()!=attacks)play(p.isComboFinisher()?Cue.HEAVY_SWING:Cue.SWING);
        if(p.getJumpCount()!=jumps)play(Cue.JUMP);
        if(p.getDashCount()!=dashes)play(Cue.DASH);
        if(!grounded&&p.isGrounded()&&oldVelocity< -130)play(Cue.LAND);
        if(p.isChargingSkill()&&gain>0){
            Sound charge=sounds.get(Cue.CHARGE);float pitch=.85f+p.getSkillChargeStage()*.12f;
            float volume=Cue.CHARGE.level*(.75f+p.getSkillChargeProgress()*.5f)*gain;
            if(chargeVoice<0)chargeVoice=charge.loop(volume,pitch,0);
            else{charge.setPitch(chargeVoice,pitch);charge.setVolume(chargeVoice,volume);}
        }else stopCharge();
        if(charging&&!p.isChargingSkill()&&p.isSkillActive())play(Cue.THRUST);
        if(p.getSkillCooldown()>0)waitingReady=true;
        if(waitingReady&&p.getSkillReadyFlash()>oldReady+.05f){play(Cue.READY);waitingReady=false;}
        if((power>0&&p.getAttackPotionTimer()==0)||(haste>0&&p.getHastePotionTimer()==0))play(Cue.BUFF_END);
        for(Enemy e:enemies){
            int phase=e.isAttackCueVisible()?1:0;State old=actors.put(e,new State(e.getHealth(),phase));
            if(near(p,e.getCenterX(),e.getBounds().y)){
                if(phase==1&&(old==null||old.phase!=1))play(Cue.WARNING,1,1,pan(p,e.getCenterX()));
                if(old!=null&&old.health>0&&e.getHealth()<=0)play(Cue.ENEMY_DOWN,1,1,pan(p,e.getCenterX()));
            }
        }
        if(boss!=null)boss(boss,boss.getHealth(),boss.isWindingUp()?1:boss.isAttacking()?2:0,boss.getBounds().x,boss.getBounds().y,p);
        if(lamp!=null)boss(lamp.boss,lamp.boss.health(),phase(lamp.boss.phase().name()),lamp.boss.cx(),lamp.boss.body.y,p);
        if(side!=null)boss(side.boss,side.boss.health(),phase(side.boss.phase().name()),side.boss.cx(),side.boss.body.y,p);
        for(WorldGimmicks.Jet jet:world.jets){
            int now=jet.warning()?1:jet.active()?2:0;Integer old=mechanisms.put(jet,now);
            if((old==null||old!=now)&&near(p,jet.x,jet.floor)){if(now==1)play(Cue.JET_WARNING,1,1,pan(p,jet.x));if(now==2)play(Cue.JET_FIRE,1,1,pan(p,jet.x));}
        }
        for(WorldGimmicks.Bridge bridge:world.bridges){
            int now=bridge.respawn>0?2:bridge.stress>0?1:0;Integer old=mechanisms.put(bridge,now);
            if(old!=null&&old!=now&&near(p,bridge.bounds.x,bridge.bounds.y)){if(now==1&&old==0)play(Cue.CRUMBLE,.45f,1.12f,pan(p,bridge.bounds.x));if(now==2)play(Cue.CRUMBLE,1,.85f,pan(p,bridge.bounds.x));}
        }
        for(WorldGimmicks.Wind wind:world.winds){Integer old=mechanisms.put(wind,wind.cooldown>0?1:0);if(old!=null&&old==0&&wind.cooldown>0&&near(p,wind.x,wind.floor))play(Cue.DASH,.8f,.78f,pan(p,wind.x));}
        remember(p);
    }
    private void boss(Object key,int health,int phase,float x,float y,Player p){
        State old=actors.put(key,new State(health,phase));
        if(near(p,x,y)){if(phase==1&&(old==null||old.phase!=1))play(Cue.BOSS_WARNING,1,1,pan(p,x));if(phase==2&&old!=null&&old.phase!=2)play(Cue.HEAVY_SWING,.9f,.75f,pan(p,x));}
        if(old!=null&&old.health>0&&health<=0)victory();
    }
    private static int phase(String phase){return phase.endsWith("_PREP")||phase.equals("LEAP")?1:switch(phase){case "RUSH","THRUST","ROOTS","SWEEP","PLUNGE","NEEDLES","CAST","PULL"->2;default->0;};}
    private static boolean near(Player p,float x,float y){return Math.abs(x-p.getCenterX())<430&&Math.abs(y-p.getY())<260;}
    private static float pan(Player p,float x){return MathUtils.clamp((x-p.getCenterX())/600,-.6f,.6f);}
    @Override public void dispose(){stopCharge();for(Sound sound:sounds.values())sound.dispose();sounds.clear();voices.clear();actors.clear();mechanisms.clear();}
}
