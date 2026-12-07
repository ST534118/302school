import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/** One-file, asset-free mini RPG. Java 17+, Swing. */
public class LegendOfTheCrystal extends JPanel implements KeyListener {
    static final int W=896,H=704,T=32,VIEW_W=26,VIEW_H=16;
    static final Color BG=new Color(12,17,34), WHITE=new Color(241,235,209), GOLD=new Color(255,214,104);
    static final Color[] PAL={new Color(75,143,76),new Color(66,105,76),new Color(37,93,60),new Color(44,86,159),new Color(182,156,99),new Color(122,113,126),new Color(80,74,103),new Color(155,149,164)};
    final Random rng=new Random();
    final int[][] world=new int[18][30],town=new int[12][16],cave=new int[12][16],castle=new int[12][16];
    BufferedImage buffer=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);
    int area=0,x=4,y=9,dir=0,level=1,xp=0,hp=28,maxHp=28,mp=8,maxMp=8,atk=7,def=2,gold=15,potions=3;
    int steps=0,turn=0,monsterHp=0,monsterMax=0,monsterAtk=0,monsterGold=0,monsterXp=0;
    String monster="",mode="TITLE",message="",afterMessage="EXPLORE",battleInfo="";
    int quiet=5; boolean westSeal=false,eastSeal=false;
    final Set<Integer> held=new HashSet<>();
    boolean crystal=false,openedChest=false,won=false,visitedElder=false,gotTownChest=false;
    static final String SYMBOLS="abcdefghijklmnopqrstuvwxyz0123456789";
    final Font runeFont=new Font(Font.MONOSPACED,Font.BOLD,26);
    final javax.swing.Timer clock=new javax.swing.Timer(80,e->tick());
    String prompt="";
    int typed, length, seconds;
    long deadline, pausedAt;
    boolean casting;
    Font font=new Font("Dialog",Font.BOLD,18),small=new Font("Dialog",Font.BOLD,15),big=new Font("Dialog",Font.BOLD,36);

    public LegendOfTheCrystal(){
        setPreferredSize(new Dimension(W,H));setFocusable(true);addKeyListener(this);setDoubleBuffered(true);
        makeMaps();
        enableInputMethods(false);
        addFocusListener(new FocusAdapter(){
            public void focusLost(FocusEvent e){held.clear();if(clock.isRunning()){pausedAt=System.nanoTime();clock.stop();repaint();}}
            public void focusGained(FocusEvent e){if(pausedAt!=0){deadline+=System.nanoTime()-pausedAt;pausedAt=0;clock.start();repaint();}}
        });
    }
    void makeMaps(){
        for(int yy=0;yy<18;yy++)for(int xx=0;xx<30;xx++){
            int v=0;
            if(xx==0||yy==0||xx==29||yy==17)v=1;
            else if((xx*19+yy*7+xx*yy)%11<3)v=2;
            if(xx>=13&&xx<=15)v=3;
            if(yy==9&&xx>=2&&xx<=27)v=4;
            if(xx==5&&yy>=3&&yy<=13)v=4;
            if(xx==23&&yy>=3&&yy<=15)v=4;
            world[yy][xx]=v;
        }
        for(int yy=8;yy<=10;yy++)for(int xx=13;xx<=15;xx++)world[yy][xx]=4;
        for(int yy=2;yy<=16;yy++){world[yy][10]=0;world[yy][18]=0;}
        world[9][5]=5;world[4][23]=6;world[14][23]=7;
        for(int[][] m:new int[][][]{town,cave,castle}){
            for(int yy=0;yy<m.length;yy++)for(int xx=0;xx<m[0].length;xx++)m[yy][xx]=(yy==0||yy==m.length-1||xx==0||xx==m[0].length-1)?1:4;
        }
        for(int yy=1;yy<11;yy++)for(int xx=1;xx<15;xx++)town[yy][xx]=0;
        for(int xx=3;xx<7;xx++)for(int yy=2;yy<5;yy++)town[yy][xx]=5;
        for(int xx=9;xx<13;xx++)for(int yy=2;yy<5;yy++)town[yy][xx]=5;
        for(int xx=3;xx<7;xx++)for(int yy=7;yy<10;yy++)town[yy][xx]=5;
        town[4][5]=4;town[4][11]=4;town[9][5]=4;town[10][2]=4;
        for(int[][] dungeon:new int[][][]{cave,castle}){
            for(int yy=1;yy<=10;yy++)for(int xx=1;xx<=14;xx++)dungeon[yy][xx]=dungeon==cave?6:7;
            for(int col:new int[]{4,8,11})for(int row=1;row<=10;row++){
                int gap=col==8?9:2;
                if(row!=gap && row!=gap+1)dungeon[row][col]=1;
            }
        }
        town[8][5]=0;

    }
    public static void main(String[]args){SwingUtilities.invokeLater(()->{
        JFrame f=new JFrame("クリスタルの伝説 - 10分で遊べるRPG");
        LegendOfTheCrystal g=new LegendOfTheCrystal();f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        f.setContentPane(g);f.pack();f.setMinimumSize(new Dimension(480,400)); Dimension screen=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds().getSize(); f.setSize(Math.min(f.getWidth(),screen.width),Math.min(f.getHeight(),screen.height));f.setLocationRelativeTo(null);f.setVisible(true);g.requestFocusInWindow();
    });}
    void start(){area=1;x=2;y=9;dir=2;mode="MESSAGE";message="王国の光が失われた。\nまずは村長（村の北西）に話を聞こう。\n足元の南にある階段から外に出られる。";afterMessage="EXPLORE";}
    void say(String s){message=s;afterMessage="EXPLORE";mode="MESSAGE";}
    void movePlayer(int dx,int dy){
        dir=dx<0?1:dx>0?2:dy<0?3:0;
        int nx=x+dx,ny=y+dy;
        int[][] m=map();if(ny<0||ny>=m.length||nx<0||nx>=m[0].length)return;
        if(m[ny][nx]==1||m[ny][nx]==3)return;
        if(area==1&&(m[ny][nx]==5||(ny==5&&(nx==5||nx==11))||(ny==8&&nx==5)))return;
        int oldX=x,oldY=y; x=nx;y=ny;steps++; if(quiet>0)quiet--;
        if(area==0){
            if(world[y][x]==5){area=1;x=2;y=10;say("はじまりの村。\n村長に話し、宿屋で体力を回復できます。");return;}
            if(world[y][x]==6){area=2;x=2;y=10;say("闇の洞窟。最奥に結晶が眠る……。");return;}
            if(world[y][x]==7){if(!crystal){x=oldX;y=oldY;say("城門が闇の力で閉ざされている！\n洞窟の『星の結晶』が必要だ。");}
                else{area=3;x=2;y=10;say("魔王の城。最奥に恐るべき気配がする。\n結晶が淡く輝いている……。");}return;}
        }else{
            if(x==2&&y==10){if(area==1){area=0;x=5;y=10;}else if(area==2){area=0;x=23;y=5;}else{area=0;x=23;y=15;}return;}
            if(area==2&&x==12&&y==3&&!openedChest){openedChest=true;crystal=true;potions+=2;hp=maxHp;mp=maxMp;
                say("宝箱から『星の結晶』を手に入れた！\nやくそうを2個拾い、HP・MPが全回復！\n南東の魔王城へ向かおう。");return;}
            if(area==3&&((x==4&&y<=3&&!westSeal)||(x==8&&y>=9&&!eastSeal))){
                battle("黒曜の番兵",false);return;
            }
            if(area==3&&x==12&&y==3){battle("闇の魔王",true);return;}
        }
        if(quiet==0&&area==2&&rng.nextDouble()<0.14)battle(randomMonster(),false);
        else if(quiet==0&&area==0&&world[y][x]!=4&&rng.nextDouble()<(world[y][x]==2?0.105:0.045))battle(randomMonster(),false);
    }
    int[][] map(){return area==0?world:area==1?town:area==2?cave:castle;}
    String randomMonster(){if(area==2)return rng.nextBoolean()?"どくこうもり":"がいこつ";
        return rng.nextInt(3)==0?"おおかみ":"スライム";}
    void interact(){
        if(area==1){
            if(Math.abs(x-5)+Math.abs(y-5)<=1){visitedElder=true;say(crystal?"村長『結晶を手に入れたのですね！\n魔王城は南東です。お気をつけて！』":"村長『北東にある洞窟の宝を探し、\n南東の魔王城へ向かってください。\n冒険の前に宿屋へ寄るとよいでしょう。』");return;}
            if(Math.abs(x-11)+Math.abs(y-5)<=1){hp=maxHp;mp=maxMp;say("宿屋『旅のお方、お休みください』\nHPとMPが全回復した！");return;}
            if(Math.abs(x-5)+Math.abs(y-8)<=1){if(gold>=8){gold-=8;potions++;say("道具屋『やくそうを1個どうぞ！』\n8Gを支払った。残りの所持金 "+gold+"G");}else say("道具屋『やくそうは8Gです。\nお金が足りないようですね』");return;}
            if(Math.abs(x-12)+Math.abs(y-8)<=1&&!gotTownChest){gotTownChest=true;potions+=2;say("村の隅でやくそうを2個拾った！");return;}
            say("村には宿屋、道具屋、村長がいます。\n建物の入口付近で X または Enter。西南が出口です。");return;
        }
        if(area==2){say("洞窟の奥に宝箱があります。\n矢印キーで進み、敵を倒して突破しよう。");return;}
        if(area==3){say("城の奥へ。魔王が待ち受けています。\n結晶の力を信じて進もう！");return;}
        say("目的地：北東の洞窟 → 南東の魔王城。\n村は中央西寄りです。城には結晶が必要です。");
    }
    void battle(String enemy,boolean boss){
        quiet=6;monster=enemy;monsterMax=boss?86:enemy.equals("黒曜の番兵")?34:enemy.equals("がいこつ")?24:enemy.equals("どくこうもり")?17:enemy.equals("おおかみ")?14:10;
        monsterHp=monsterMax;monsterAtk=boss?11:enemy.equals("黒曜の番兵")?8:enemy.equals("がいこつ")?7:enemy.equals("どくこうもり")?6:5;
        monsterXp=boss?0:enemy.equals("黒曜の番兵")?22:enemy.equals("がいこつ")?18:enemy.equals("どくこうもり")?14:enemy.equals("おおかみ")?10:7;
        monsterGold=boss?150:enemy.equals("がいこつ")?15:enemy.equals("どくこうもり")?12:8;
        length=switch(enemy){case "スライム","おおかみ" -> 20; case "がいこつ","どくこうもり" -> 30; default -> 40;};
        seconds=length==20?35:length==30?45:55;
        mode="BATTLE";prompt="";battleInfo=monster+"が現れた！";
    }
    void beginRound(boolean spell){
        if(spell && mp<3){battleInfo="魔法にはMPが3必要です。";return;}
        casting=spell;if(spell)mp-=3;
        StringBuilder b=new StringBuilder();
        do{
            b.setLength(0);
            for(int i=0;i<length;i++)b.append(SYMBOLS.charAt(rng.nextInt(SYMBOLS.length())));
        }while(b.chars().noneMatch(Character::isDigit)||b.chars().noneMatch(Character::isLetter));
        prompt=b.toString();typed=0;deadline=System.nanoTime()+seconds*1_000_000_000L;
        battleInfo=spell?"魔法を詠唱中":"攻撃の準備";clock.start();
    }
    void finishRound(boolean success,String reason){
        clock.stop();pausedAt=0;prompt="";
        if(success){
            int damage=atk+(casting?18:6)+rng.nextInt(4);
            monsterHp=Math.max(0,monsterHp-damage);
            battleInfo=(casting?"魔法":"攻撃")+"成功！ "+damage+" ダメージ！";
            if(monsterHp==0)winBattle();
        }else{
            int damage=Math.max(1,monsterAtk-def+rng.nextInt(3));
            hp=Math.max(0,hp-damage);battleInfo=reason+"！ "+damage+" ダメージを受けた。";
            if(hp==0)mode="GAMEOVER";
        }
        repaint();
    }
    void tick(){
        if(prompt.isEmpty()||pausedAt!=0)return;
        if(System.nanoTime()>=deadline)finishRound(false,"時間切れ");else repaint();
    }
    void battleKey(KeyEvent e){
        if(prompt.isEmpty()){
            switch(e.getKeyCode()){
                case KeyEvent.VK_ENTER -> beginRound(false);
                case KeyEvent.VK_SPACE -> beginRound(true);
                case KeyEvent.VK_P -> {if(potions>0&&hp<maxHp){int gain=Math.min(25,maxHp-hp);hp+=gain;potions--;battleInfo="やくそうでHPが "+gain+" 回復！";}else battleInfo=hp==maxHp?"HPは満タンです。":"やくそうがありません。";}
                case KeyEvent.VK_ESCAPE -> {if(area==3)battleInfo="城の敵からは逃げられない！";else mode="EXPLORE";}
            }
        }else if(pausedAt==0){
            if(System.nanoTime()>=deadline){finishRound(false,"時間切れ");return;}
            char c=e.getKeyChar();
            if(c==KeyEvent.CHAR_UNDEFINED||Character.isISOControl(c)||e.isControlDown()||e.isAltDown()||e.isMetaDown())return;
            if(c!=prompt.charAt(typed)){finishRound(false,"入力ミス");return;}
            if(++typed==prompt.length())finishRound(true,"");
        }
    }
    void winBattle(){
        if(monster.equals("黒曜の番兵")){if(x==4)westSeal=true;else eastSeal=true;}
        xp+=monsterXp;gold+=monsterGold;
        String s=monster+"を倒した！ "+monsterXp+"EXP / "+monsterGold+"G 獲得。";
        int need=level*20;
        while(xp>=need&&level<6){xp-=need;level++;maxHp+=10;maxMp+=3;atk+=3;def+=1;hp=maxHp;mp=maxMp;
            s+="\nレベル "+level+" になった！ HP・MP全回復！";need=level*20;}
        if(monster.equals("闇の魔王")){won=true;mode="ENDING";return;}
        say(s);
    }
    @Override public void keyPressed(KeyEvent e){
        int k=e.getKeyCode(); boolean fresh=held.add(k); if(!fresh && (!mode.equals("EXPLORE") || !(k>=37&&k<=40 || k==65||k==68||k==83||k==87)))return; boolean ok=k==KeyEvent.VK_ENTER||k==KeyEvent.VK_Z||k==KeyEvent.VK_SPACE;
        if(mode.equals("TITLE")){if(ok)start();repaint();return;}
        if(mode.equals("GAMEOVER")){if(ok){area=1;x=2;y=9;hp=maxHp;mp=maxMp;potions=Math.max(2,potions);quiet=6;say("村の宿で目を覚ました。結晶と経験は無事だ。");}repaint();return;}
        if(mode.equals("ENDING")){if(ok){reset();start();}repaint();return;}
        if(mode.equals("MESSAGE")){if(ok)mode=afterMessage;repaint();return;}
        if(mode.equals("BATTLE")){battleKey(e);repaint();return;}
        if(k==KeyEvent.VK_UP||k==KeyEvent.VK_W)movePlayer(0,-1);
        else if(k==KeyEvent.VK_DOWN||k==KeyEvent.VK_S)movePlayer(0,1);
        else if(k==KeyEvent.VK_LEFT||k==KeyEvent.VK_A)movePlayer(-1,0);
        else if(k==KeyEvent.VK_RIGHT||k==KeyEvent.VK_D)movePlayer(1,0);
        else if(k==KeyEvent.VK_X||ok)interact();
        else if(k==KeyEvent.VK_P){if(hp==maxHp)say("HPは満タンです。");else if(potions==0)say("やくそうがありません。");else{potions--;int gain=Math.min(25,maxHp-hp);hp+=gain;say("やくそうでHPが "+gain+" 回復した！");}}
        else if(k==KeyEvent.VK_H)say("遊び方：矢印/WASDで移動、X/Enterで調べる。\n戦闘はEnterで開始。表示された半角英数字を順番に入力。\n目的：洞窟の結晶を取り、魔王を倒す。");
        repaint();
    }
    void reset(){westSeal=eastSeal=false;quiet=5;x=4;y=9;area=0;level=1;xp=0;hp=maxHp=28;mp=maxMp=8;atk=7;def=2;gold=15;potions=3;steps=0;crystal=false;openedChest=false;gotTownChest=false;visitedElder=false;won=false;}
    @Override public void keyTyped(KeyEvent e){} @Override public void keyReleased(KeyEvent e){held.remove(e.getKeyCode());}
    @Override protected void paintComponent(Graphics g){super.paintComponent(g);Graphics2D a=(Graphics2D)buffer.getGraphics();
        a.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_OFF);
        a.setColor(BG);a.fillRect(0,0,W,H);
        if(mode.equals("TITLE")){title(a);}else if(mode.equals("ENDING")){ending(a);}else if(mode.equals("GAMEOVER")){gameover(a);}else{
            drawWorld(a);drawHud(a);
            if(mode.equals("MESSAGE"))drawMessage(a,message);
            if(mode.equals("BATTLE"))drawBattle(a);
        }
        a.dispose();double scale=Math.min(getWidth()/(double)W,getHeight()/(double)H);int dw=(int)(W*scale),dh=(int)(H*scale);g.setColor(BG);g.fillRect(0,0,getWidth(),getHeight());g.drawImage(buffer,(getWidth()-dw)/2,(getHeight()-dh)/2,dw,dh,null);
    }
    void txt(Graphics2D a,String s,int xx,int yy,Font f,Color c){a.setFont(f);a.setColor(c);a.drawString(s,xx,yy);}
    void box(Graphics2D a,int xx,int yy,int ww,int hh){a.setColor(new Color(9,17,40));a.fillRoundRect(xx,yy,ww,hh,10,10);
        a.setColor(new Color(237,219,168));a.setStroke(new BasicStroke(3));a.drawRoundRect(xx+2,yy+2,ww-4,hh-4,10,10);
        a.setColor(new Color(95,111,151));a.setStroke(new BasicStroke(1));a.drawRoundRect(xx+7,yy+7,ww-14,hh-14,8,8);}
    void title(Graphics2D a){
        for(int i=0;i<90;i++){int sx=(i*139+23)%W,sy=(i*97+11)%H;txt(a,"✦",sx,sy,small,new Color(65+i%5*30,80+i%4*25,145+i%3*25));}
        drawGem(a,W/2,190,4);
        txt(a,"クリスタルの伝説",236,314,big,GOLD);
        txt(a,"THE LEGEND OF THE CRYSTAL",266,357,small,WHITE);
        box(a,219,414,458,104);txt(a,"ENTER / Z / SPACE で冒険を始める",263,465,font,WHITE);
        txt(a,"制作：JAVA SWING   |   画像・音声ファイル不使用",222,581,small,new Color(170,189,211));
    }
    void ending(Graphics2D a){drawGem(a,448,176,4);txt(a,"THE END",339,336,big,GOLD);
        txt(a,"魔王は倒れ、王国に光が戻った。",255,398,font,WHITE);
        txt(a,"あなたの冒険は、語り継がれるだろう。",240,435,font,WHITE);
        txt(a,"クリア時のレベル："+level+"   歩数："+steps,303,493,small,WHITE);
        txt(a,"ENTERで最初から",352,568,small,GOLD);}
    void gameover(Graphics2D a){txt(a,"GAME OVER",306,260,big,new Color(245,115,126));
        txt(a,"勇者は力尽きた……",321,347,font,WHITE);
        txt(a,"ENTERで村の宿から再出発",298,416,font,GOLD);}
    void drawWorld(Graphics2D a){
        int[][]m=map();int mw=m[0].length,mh=m.length;
        int camX=Math.max(0,Math.min(x-VIEW_W/2,mw-VIEW_W));
        int camY=Math.max(0,Math.min(y-VIEW_H/2,mh-VIEW_H));
        if(mw<VIEW_W)camX=-(VIEW_W-mw)/2;
        if(mh<VIEW_H)camY=-(VIEW_H-mh)/2;
        Shape previous=a.getClip();a.clipRect(32,48,VIEW_W*T,VIEW_H*T);
        for(int yy=0;yy<mh;yy++)for(int xx=0;xx<mw;xx++){
            int px=32+(xx-camX)*T,py=48+(yy-camY)*T;
            if(px<0||py<0||px>W-20||py>580)continue;
            tile(a,m[yy][xx],px,py,xx,yy);
        }
        if(area==1){npc(a,5,5,camX,camY,new Color(221,188,79));npc(a,11,5,camX,camY,new Color(230,150,169));npc(a,5,8,camX,camY,new Color(167,174,229));}
        if(area!=0){
            int px=32+(2-camX)*T,py=48+(10-camY)*T;
            a.setColor(BG);a.fillRect(px+2,py+2,28,28);a.setColor(GOLD);
            for(int n=0;n<4;n++)a.fillRect(px+4+n*3,py+6+n*5,23-n*3,2);
        }
        if(area==1&&!gotTownChest)chest(a,12,8,camX,camY);
        if(area==3){if(!westSeal)npc(a,4,2,camX,camY,GOLD);if(!eastSeal)npc(a,8,9,camX,camY,GOLD);}
        if(area==2&&!openedChest)chest(a,12,3,camX,camY);
        if(area==3)bossSprite(a,48+(12-camX)*T,64+(3-camY)*T,1);
        hero(a,32+(x-camX)*T,48+(y-camY)*T);
        a.setClip(previous);a.setColor(new Color(231,219,182));a.setStroke(new BasicStroke(3));a.drawRect(31,47,VIEW_W*T+2,VIEW_H*T+2);
        String name=area==0?"王国フィールド":area==1?"はじまりの村":area==2?"闇の洞窟":"魔王の城";
        txt(a,name,43,36,font,GOLD);txt(a,crystal?"目的：南東の城で魔王を倒す":visitedElder||area!=1?"目的：北東の洞窟で星の結晶を探す":"目的：北西の家の前で村長に話す",420,35,small,WHITE);
    }
    void tile(Graphics2D a,int type,int px,int py,int xx,int yy){
        Color c=PAL[Math.min(type,PAL.length-1)];a.setColor(c);a.fillRect(px,py,T,T);
        int hash=(xx*17+yy*29)%4;
        if(type==0||type==2){a.setColor(type==2?new Color(31,70,45):new Color(94,172,80));
            a.fillRect(px+4+hash*4,py+8,3,8);a.fillRect(px+19,py+20,3,5);
            if(type==2){a.setColor(new Color(24,64,49));a.fillOval(px+4,py+3,23,24);a.setColor(new Color(56,120,63));a.fillRect(px+12,py+7,8,13);}}
        if(type==1){a.setColor(new Color(91,96,106));a.drawRect(px+1,py+1,30,30);a.drawLine(px,py+16,px+31,py+16);}
        if(type==3){a.setColor(new Color(84,150,190));a.fillRect(px+3,py+8,13,3);a.fillRect(px+17,py+20,11,3);}
        if(type==4){a.setColor(new Color(206,184,122));a.fillRect(px+3,py+3,4,4);a.fillRect(px+22,py+16,3,3);}
        if(type==5){a.setColor(new Color(110,65,71));a.fillPolygon(new int[]{px,px+16,px+32},new int[]{py+12,py,py+12},3);
            a.setColor(new Color(230,204,151));a.fillRect(px+5,py+12,22,20);a.setColor(new Color(62,58,75));a.fillRect(px+12,py+21,8,11);}
        if(area>=2 && type>=6){a.setColor(area==2?new Color(68,63,86):new Color(122,116,137));a.drawLine(px,py+31,px+31,py+31);a.drawLine(px+hash*7,py+25,px+hash*7,py+31);return;}
        if(type==6){a.setColor(new Color(47,45,68));a.fillOval(px+3,py+2,27,29);a.setColor(new Color(28,26,48));a.fillOval(px+9,py+8,16,23);}
        if(type==7){a.setColor(new Color(103,103,136));a.fillRect(px+5,py+8,22,23);a.setColor(new Color(62,47,85));a.fillRect(px+12,py+19,9,12);a.setColor(GOLD);a.fillRect(px+9,py+5,14,5);}
    }
    void hero(Graphics2D a,int px,int py){a.setColor(new Color(30,33,56));a.fillRect(px+7,py+24,8,6);a.fillRect(px+19,py+24,8,6);
        a.setColor(new Color(61,92,197));a.fillRect(px+7,py+11,20,15);
        a.setColor(new Color(255,205,159));a.fillRect(px+10,py+6,14,11);
        a.setColor(new Color(240,203,71));a.fillRect(px+7,py+4,20,7);a.fillRect(px+11,py+1,13,5);
        a.setColor(WHITE);a.fillRect(px+12,py+12,3,3);a.fillRect(px+20,py+12,3,3);
    }
    void npc(Graphics2D a,int nx,int ny,int camX,int camY,Color c){int px=32+(nx-camX)*T,py=48+(ny-camY)*T;
        a.setColor(c);a.fillRect(px+7,py+14,18,15);a.setColor(new Color(244,204,163));a.fillOval(px+9,py+3,14,15);a.setColor(new Color(75,59,59));a.fillRect(px+8,py+2,16,5);}
    void chest(Graphics2D a,int nx,int ny,int camX,int camY){int px=32+(nx-camX)*T,py=48+(ny-camY)*T;
        a.setColor(new Color(92,43,32));a.fillRect(px+3,py+12,27,17);a.setColor(GOLD);a.drawRect(px+3,py+12,27,17);a.fillRect(px+15,py+13,5,13);}
    void drawGem(Graphics2D a,int cx,int cy,int scale){int s=10*scale;
        a.setColor(new Color(55,215,244));a.fillPolygon(new int[]{cx,cx+s,cx,cx-s},new int[]{cy-s*2,cy,cy+s*2,cy},4);
        a.setColor(new Color(170,255,250));a.fillPolygon(new int[]{cx,cx,cx-s},new int[]{cy-s*2,cy+s*2,cy},3);
        a.setColor(WHITE);a.fillRect(cx-2,cy-s,5,10);}
    void drawHud(Graphics2D a){box(a,32,580,832,109);
        txt(a,"LV "+level+"    HP "+hp+"/"+maxHp+"    MP "+mp+"/"+maxMp+"    EXP "+xp+"    "+gold+"G",54,616,font,WHITE);
        txt(a,"やくそう×"+potions+"  |  "+(crystal?"★ 星の結晶 取得済":"☆ 星の結晶 未取得"),54,651,small,GOLD);
        if(!mode.equals("BATTLE"))txt(a,"移動：矢印/WASD　調べる：X　薬草：P　ヘルプ：H",430,652,small,WHITE);
    }
    void drawMessage(Graphics2D a,String msg){box(a,74,420,748,155);String[]lines=msg.split("\n");
        for(int i=0;i<lines.length;i++)txt(a,lines[i],103,463+i*30,font,WHITE);
        txt(a,"▼ ENTER",681,549,small,GOLD);}
    void drawBattle(Graphics2D a){a.setColor(new Color(5,8,23,238));a.fillRect(32,48,832,512);
        int ex=430,ey=250;if(monster.equals("闇の魔王"))bossSprite(a,ex,ey,4);
        else{
            String[] art=switch(monster){
                case "スライム" -> new String[]{".....oo.....","....oooo....","..ooooooo...",".oo*oo*ooo..","oooo..ooooo.",".ooooooooo.."};
                case "おおかみ" -> new String[]{"oo......oo","ooo....ooo",".oooooooo.",".o*oooo*o.","..oo..oo..","...oooo..."};
                case "どくこうもり" -> new String[]{"o...........o","ooo..o.o..ooo",".ooooo*ooooo.","..oo***ooo...","....oooo.....",".....oo......"};
                case "がいこつ" -> new String[]{".oooooo.","oo..o..o","ooo.o.oo",".oo..oo.","..oooo..","o..oo..o",".oooooo.","..o..o.."};
                default -> new String[]{"...oo...","..oooo..",".oooooo.",".o****o.","..oooo..","oooooooo","oo.oo.oo","..o..o.."};
            };
            Color body=switch(monster){case "スライム"->new Color(76,174,215);case "おおかみ"->new Color(174,131,99);case "がいこつ"->WHITE;default->new Color(160,109,196);};
            for(int row=0;row<art.length;row++)for(int col=0;col<art[row].length();col++){char pixel=art[row].charAt(col);if(pixel!='.'){a.setColor(pixel=='*'?GOLD:body);a.fillRect(ex+(col-art[0].length()/2)*11,ey+(row-art.length/2)*11,11,11);}}
        }
        txt(a,monster+"   HP "+Math.max(0,monsterHp)+" / "+monsterMax,276,123,font,GOLD);
        box(a,46,362,804,201);
        txt(a,battleInfo,74,398,font,GOLD);
        if(prompt.isEmpty()){
            txt(a,length+"文字　制限 "+seconds+" 秒　｜　半角の小文字・数字を左から入力",74,438,font,WHITE);
            txt(a,"最後まで正解で攻撃。打ち間違い・時間切れでダメージ。",74,472,small,WHITE);
            txt(a,"Enter：攻撃　 Space：魔法（3MP）　 P：やくそう　 Esc：逃げる",74,528,font,GOLD);
        }else{
            long left=Math.max(0,deadline-(pausedAt==0?System.nanoTime():pausedAt));
            txt(a,pausedAt==0?"残り "+((left+999999999)/1000000000)+" 秒":"一時停止",650,398,font,WHITE);
            a.setColor(new Color(60,72,91));a.fillRect(74,417,744,6);a.setColor(GOLD);
            a.fillRect(74,417,(int)(744*Math.min(1,left/(seconds*1e9))),6);
            int spacing=29;
            for(int n=0;n<prompt.length();n++){
                int col=n%20,px=99+col*spacing+(col/5)*12,py=470+(n/20)*40;
                if(n==typed){a.setColor(GOLD);a.fillRect(px-4,py-25,25,32);}
                txt(a,String.valueOf(prompt.charAt(n)),px,py,runeFont,n==typed?BG:n<typed?new Color(121,220,177):WHITE);
            }
            txt(a,"入力 "+typed+" / "+length+"　　空白を入れずに続けて入力",74,542,small,WHITE);
        }
    }
    void bossSprite(Graphics2D a,int xx,int yy,int sz){int s=sz==1?1:sz==4?5:4;
        int cx=xx,cy=yy;
        a.setColor(new Color(106,65,157));a.fillOval(cx-12*s,cy-9*s,24*s,20*s);
        a.setColor(new Color(61,38,99));a.fillPolygon(new int[]{cx-13*s,cx-25*s,cx-10*s},new int[]{cy-2*s,cy-16*s,cy+9*s},3);
        a.fillPolygon(new int[]{cx+13*s,cx+25*s,cx+10*s},new int[]{cy-2*s,cy-16*s,cy+9*s},3);
        a.setColor(new Color(229,81,104));a.fillRect(cx-7*s,cy-2*s,5*s,3*s);a.fillRect(cx+3*s,cy-2*s,5*s,3*s);
        a.setColor(GOLD);a.fillPolygon(new int[]{cx-9*s,cx-5*s,cx-1*s},new int[]{cy-7*s,cy-17*s,cy-7*s},3);
        a.fillPolygon(new int[]{cx+9*s,cx+5*s,cx+1*s},new int[]{cy-7*s,cy-17*s,cy-7*s},3);
    }
}

//test
//test//test//test
