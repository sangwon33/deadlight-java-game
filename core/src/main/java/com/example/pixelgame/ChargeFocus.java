package com.example.pixelgame;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;

/** Local, visual-only windup cues. Nothing survives cancellation or changes the skill timing. */
final class ChargeFocus {
    private static final Color LIGHT=new Color(.64f,.85f,1,1);
    private ChargeFocus(){}
    static void drawBehind(SpriteBatch b,UiTheme ui,Player p,float time){
        if(!p.isAlive()||!p.isChargingSkill())return;
        boolean gentle=GameSettings.current.on(GameSettings.Option.REDUCED_EFFECTS);
        float progress=p.getSkillChargeProgress(),cx=p.getCenterX(),cy=p.getY()+30;
        if(!gentle)for(int i=0;i<5;i++){
            float phase=(time*1.35f+i*.2f)%1,r=33-phase*24;
            float angle=i*(float)Math.PI*.4f+time*.35f,dx=(float)Math.cos(angle),dy=(float)Math.sin(angle);
            float alpha=(float)Math.sin(phase*Math.PI)*(.35f+progress*.35f);
            ui.line(b,cx+dx*r,cy+dy*r*.8f,cx+dx*(r+4),cy+dy*(r+4)*.8f,.9f,LIGHT,alpha);
        }
        // Grounded, narrow arcs avoid covering the sprite or the enemy's warning.
        float radius=24-progress*6;
        for(int i=0;i<24;i++){
            if(i%6>=4)continue;
            float a=i*(float)Math.PI/12,c=(i+1)*(float)Math.PI/12;
            ui.line(b,cx+(float)Math.cos(a)*radius,p.getY()+2+(float)Math.sin(a)*4,
                    cx+(float)Math.cos(c)*radius,p.getY()+2+(float)Math.sin(c)*4,1,LIGHT,(gentle?.3f:.55f)+progress*.12f);
        }
    }
    static void drawFront(SpriteBatch b,UiTheme ui,Player p,float time){
        if(!p.isAlive()||!p.isChargingSkill())return;
        boolean gentle=GameSettings.current.on(GameSettings.Option.REDUCED_EFFECTS);
        float progress=p.getSkillChargeProgress(),x=p.getCenterX()+(p.isFacingRight()?14:-14),y=p.getY()+27;
        float size=1.8f+progress*2.2f;
        ui.line(b,x-size,y,x+size,y,.9f,LIGHT,gentle?.45f:.7f);
        ui.line(b,x,y-size,x,y+size,.9f,LIGHT,gentle?.45f:.7f);
    }
    static void drawLabel(SpriteBatch b,UiTheme ui,BitmapFont font,Player p){
        if(!p.isAlive()||!p.isChargingSkill())return;
        Rectangle bounds=p.getVisualBounds();
        float x=p.getCenterX()-26,y=bounds.y+bounds.height+7,progress=p.getSkillChargeProgress();
        ui.rect(b,x-2,y-2,56,16,UiTheme.SURFACE,.82f);
        ui.centered(b,font,"정신집중",new Rectangle(x,y+2,52,12),.43f,LIGHT);
        for(int i=0;i<4;i++){
            ui.rect(b,x+i*13,y-1,11,2,UiTheme.BORDER,.9f);
            float fill=Math.max(0,Math.min(1,progress*4-i));
            if(fill>0)ui.rect(b,x+i*13,y-1,11*fill,2,LIGHT,.95f);
        }
    }
}
