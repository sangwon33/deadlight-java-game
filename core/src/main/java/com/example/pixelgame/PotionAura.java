package com.example.pixelgame;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;

/** Visual-only energy follows the live player's position and actual potion timers. */
final class PotionAura {
    private static final Color[] COLORS={new Color(1,.19f,.24f,1),new Color(.69f,.36f,1,1),new Color(.25f,.96f,.48f,1)};
    private PotionAura(){}
    private static float strength(Player p,int kind){
        float seconds=kind==0?p.getHealingAuraTimer():kind==1?p.getAttackPotionTimer():p.getHastePotionTimer();
        return Math.min(1,seconds/.3f);
    }
    static void drawBehind(SpriteBatch b,UiTheme ui,Player p,float time){
        if(!p.isAlive())return;
        boolean gentle=GameSettings.current.on(GameSettings.Option.REDUCED_EFFECTS);
        float height=p.isCrouching()?38:p.isDashing()||p.isUsingSkill()&&!p.isChargingSkill()?48:66;
        float cx=p.getCenterX(),cy=p.getY()+height*.48f;
        for(int kind=0;kind<3;kind++){
            float power=strength(p,kind)*(gentle?.35f:1);if(power<=0)continue;
            float shift=kind==1?-3:kind==2?3:0,pulse=gentle?0:(float)Math.sin(time*3+kind)*1.3f;
            for(int layer=6;layer>=1;layer--)ellipse(b,ui,cx+shift,cy,14+layer*2+pulse,height*.37f+layer*2,.026f*power,COLORS[kind]);
        }
    }
    static void drawFront(SpriteBatch b,UiTheme ui,Player p,float time){
        if(!p.isAlive())return;
        boolean gentle=GameSettings.current.on(GameSettings.Option.REDUCED_EFFECTS);
        float cx=p.getCenterX(),floor=p.getY(),height=p.isCrouching()?35:p.isDashing()?45:62;
        for(int kind=0;kind<3;kind++){
            float power=strength(p,kind);if(power<=0)continue;
            Color color=COLORS[kind];
            float use=p.getPotionUseTimer(kind)/Player.POTION_USE_CUE_SECONDS;
            if(use>0&&!gentle){
                float age=1-use,radius=10+age*22;
                for(int i=0;i<24;i++){
                    float a=i*(float)Math.PI/12,c=(i+1)*(float)Math.PI/12;
                    ui.line(b,cx+(float)Math.cos(a)*radius,floor+height*.48f+(float)Math.sin(a)*radius*.65f,
                            cx+(float)Math.cos(c)*radius,floor+height*.48f+(float)Math.sin(c)*radius*.65f,1.1f,color,use*.65f);
                }
            }
            // Elliptical ground ribbons keep simultaneous violet and green effects distinct.
            for(int i=0;i<24;i++){
                float a=(i*15+kind*52)*(float)Math.PI/180,c=(i*15+15+kind*52)*(float)Math.PI/180;
                float rx=kind==2?20:kind==1?26:30;
                ui.line(b,cx+(float)Math.cos(a)*rx,floor+2+(float)Math.sin(a)*4,cx+(float)Math.cos(c)*rx,floor+2+(float)Math.sin(c)*4,.8f,color,power*(gentle?.18f:.38f));
            }
            if(gentle)continue;
            for(int i=0;i<4;i++){
                float t=(time*(kind==2?1.2f:.65f)+i/4f+kind*.19f)%1;
                float y=floor+6+t*(kind==2?height*.6f:height),x=cx+(float)Math.sin(i*2.3f+kind)*20;
                float alpha=power*(1-t)*.75f;
                if(kind==0){
                    // Rising crosses make recovery distinct from a buff's energy.
                    ui.line(b,x-2,y,x+2,y,1,color,alpha);
                    ui.line(b,x,y-2,x,y+2,1,color,alpha);
                }else if(kind==1){
                    ui.line(b,x,y,x+1,y+7,1.1f,color,alpha);
                    ui.diamond(b,x+1,y+8,1.6f,color,alpha);
                }else{
                    // Short rearward wind strokes follow the direction of movement.
                    float sign=p.isFacingRight()?1:-1;
                    x=cx-sign*(8+t*15);
                    ui.line(b,x+sign*4,y,x-sign*5,y+1,.95f,color,alpha);
                }
            }
        }
    }
    static void drawUseCue(SpriteBatch b,UiTheme ui,BitmapFont font,Player p,Texture heal,Texture power,Texture haste){
        if(!p.isAlive())return;
        int kind=p.getLatestPotionKind();float remaining=p.getPotionUseTimer(kind);
        if(remaining<=0)return;
        boolean gentle=GameSettings.current.on(GameSettings.Option.REDUCED_EFFECTS);
        float age=Player.POTION_USE_CUE_SECONDS-remaining;
        float fade=Math.min(1,Math.min(age/.06f,remaining/.15f));
        Rectangle bounds=p.getVisualBounds();
        float x=p.getCenterX()-35,y=bounds.y+bounds.height+6+(p.isChargingSkill()?22:0)+(gentle?0:age*4);
        ui.rect(b,x,y,70,14,UiTheme.SURFACE,.86f*fade);
        ui.line(b,x+1,y,x+69,y,.7f,COLORS[kind],fade*.8f);
        Texture icon=kind==0?heal:kind==1?power:haste;
        float packed=b.getPackedColor();b.setColor(1,1,1,fade);b.draw(icon,x+3,y+1,12,12);b.setPackedColor(packed);
        ui.centered(b,font,kind==0?"회복":kind==1?"공격력 증가":"신속",new Rectangle(x+16,y,52,14),.46f,COLORS[kind]);
    }
    private static void ellipse(SpriteBatch b,UiTheme ui,float x,float y,float rx,float ry,float alpha,Color color){
        for(int i=0;i<32;i++){
            double a=i*Math.PI*2/32,c=(i+1)*Math.PI*2/32;
            ui.triangle(b,x,y,x+(float)Math.cos(a)*rx,y+(float)Math.sin(a)*ry,x+(float)Math.cos(c)*rx,y+(float)Math.sin(c)*ry,color,alpha);
        }
    }
}
