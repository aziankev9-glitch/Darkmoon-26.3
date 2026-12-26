package ru.zhukhly.bank;

import android.app.Dialog;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.InputFilter;
import android.view.*;
import android.widget.*;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

/** Original prison RPG. Local progression; all RUB are fictional bank funds. */
final class PrisonGame {
    static final String KEY="prisonRpgStateV1";
    static final int PAPER=0xffe6decb, MUTED=0xff9fa9a7, ACCENT=0xffe0b56d, PANEL=0xff222b2e, BG=0xff10191d, GREEN=0xff78d3a6;
    private static final long E_PERIOD=300000L,H_PERIOD=600000L;
    private static final String[] ROOM={"Базовая камера","Обустроенная камера","Уютная камера","Личные апартаменты","Винтаж","Сапфировый люкс","Изумрудный люкс","Рубиновая резиденция","VIP · Рыжий кот","VIP · Кино и карты","Кабинет начальника","Тюремная кухня"};
    private static final int[] ROOM_COST={15,55,150,300,600,1200,2500,4000,6500,9000,12000};
    private static final int CAN_PRICE=1000, MAX_CANS=1000000;
    private static final String[] BOSS={"Кремень","Север","Седой"};
    private static final int[] BOSS_LEVEL={1,3,6}, BOSS_HP={85,160,270}, BOSS_PRIZE={7000,25000,70000};
    private static final String[] HAND={"Пустые руки","Чётки","Кружка чая","Кастет","Жухлое молоко"};
    private static final int[] HAND_PRICE={0,0,900,4500,1200};
    private static final String[] TABS={"Камера","Двор","Задания","Боссы","Лавка"};
    private final MainActivity a;
    private final SharedPreferences prefs;
    private final Dialog dialog;
    private State state;
    private LinearLayout shell,content,header;
    private ScrollView scroll;
    private int tab=0,selection=0;
    private boolean closed;
    private final Handler timer=new Handler(Looper.getMainLooper());private TextView healthValue,energyValue,recoveryText,trainButton,workButton,cleanButton;private ProgressBar healthBar,energyBar;
    private final Runnable tick=new Runnable(){public void run(){if(closed)return;if(!state.name.isEmpty()&&dialog.isShowing()){long now=System.currentTimeMillis();if(state.day!=today()||state.energy<100&&now-state.energyAt>=E_PERIOD||state.health<100&&now-state.healthAt>=H_PERIOD)refreshState();updateTimers();}timer.postDelayed(this,1000);}};
    private Bitmap heroes,rooms,rooms2,rooms3;

    static void open(MainActivity a){new PrisonGame(a).open();}
    private PrisonGame(MainActivity activity){
        a=activity;prefs=a.getPreferences(0);state=State.read(prefs.getString(KEY,""));
        int res=a.getResources().getIdentifier("prison_heroes","drawable",a.getPackageName());
        if(res!=0){try{heroes=BitmapFactory.decodeResource(a.getResources(),res);}catch(Exception ignored){}}
        int bgRes=a.getResources().getIdentifier("prison_rooms","drawable",a.getPackageName());if(bgRes!=0){try{rooms=BitmapFactory.decodeResource(a.getResources(),bgRes);}catch(Exception ignored){}}
        int bg2Res=a.getResources().getIdentifier("prison_rooms2","drawable",a.getPackageName());if(bg2Res!=0){try{rooms2=BitmapFactory.decodeResource(a.getResources(),bg2Res);}catch(Exception ignored){}}
        int bg3Res=a.getResources().getIdentifier("prison_rooms3","drawable",a.getPackageName());if(bg3Res!=0){try{rooms3=BitmapFactory.decodeResource(a.getResources(),bg3Res);}catch(Exception ignored){}}
        dialog=new Dialog(a,android.R.style.Theme_Material_NoActionBar);
    }

    static final class State {
        String name=""; int hero=0, xp=0, respect=0, strength=10, energy=100, health=100, room=0, unlockedRoom=0, outfit=0, hand=1, handOwned=1, cans=0;
        boolean boughtOutfit=false, boughtTattoo=false, tattoo=false, radio=false;
        int dailyCount=0, day=0, claimedDay=0, cleared=0, bossHp=85, totalTasks=0;
        long energyAt=System.currentTimeMillis(), healthAt=energyAt, trainAt=0, workAt=0, cleanAt=0;
        int level(){return 1+xp/100;}
        JSONObject json(){
            JSONObject o=new JSONObject();
            try{o.put("name",name).put("hero",hero).put("xp",xp).put("respect",respect).put("strength",strength).put("energy",energy).put("health",health).put("room",room).put("unlockedRoom",unlockedRoom).put("cans",cans).put("outfit",outfit).put("hand",hand).put("handOwned",handOwned).put("boughtOutfit",boughtOutfit).put("boughtTattoo",boughtTattoo).put("tattoo",tattoo).put("radio",radio).put("dailyCount",dailyCount).put("day",day).put("claimedDay",claimedDay).put("cleared",cleared).put("bossHp",bossHp).put("totalTasks",totalTasks).put("energyAt",energyAt).put("healthAt",healthAt).put("trainAt",trainAt).put("workAt",workAt).put("cleanAt",cleanAt);}catch(Exception e){throw new IllegalStateException(e);}
            return o;
        }
        State copy(){return read(json().toString());}
        static int bound(int n,int min,int max){return Math.max(min,Math.min(max,n));}
        static State read(String raw){
            State s=new State();if(raw.isEmpty())return s;
            try{JSONObject o=new JSONObject(raw);s.name=o.optString("name","").trim();if(s.name.length()>24)s.name=s.name.substring(0,24);
                s.hero=bound(o.optInt("hero"),0,1);s.xp=bound(o.optInt("xp"),0,10000000);s.respect=bound(o.optInt("respect"),0,10000000);s.strength=bound(o.optInt("strength",10),10,10000);
                s.energy=bound(o.optInt("energy",100),0,100);s.health=bound(o.optInt("health",100),0,100);s.room=bound(o.optInt("room"),0,ROOM.length-1);s.unlockedRoom=bound(o.optInt("unlockedRoom",s.room),s.room,ROOM.length-1);s.cans=bound(o.optInt("cans"),0,MAX_CANS);s.boughtOutfit=o.optBoolean("boughtOutfit");s.outfit=s.boughtOutfit?bound(o.optInt("outfit"),0,1):0;
                s.boughtTattoo=o.optBoolean("boughtTattoo");s.tattoo=s.boughtTattoo&&o.optBoolean("tattoo");s.radio=o.optBoolean("radio");s.handOwned=(o.optInt("handOwned",1)&15)|1;s.hand=bound(o.optInt("hand",1),0,4);if(s.hand>0&&(s.handOwned&(1<<(s.hand-1)))==0)s.hand=1;
                s.dailyCount=bound(o.optInt("dailyCount"),0,1000000);s.day=o.optInt("day");s.claimedDay=o.optInt("claimedDay");s.cleared=bound(o.optInt("cleared"),0,BOSS.length);
                s.bossHp=s.cleared==BOSS.length?0:bound(o.optInt("bossHp",BOSS_HP[s.cleared]),1,BOSS_HP[s.cleared]);s.totalTasks=bound(o.optInt("totalTasks"),0,10000000);
                long now=System.currentTimeMillis();s.energyAt=o.optLong("energyAt",now);s.healthAt=o.optLong("healthAt",now);s.trainAt=Math.max(0,o.optLong("trainAt"));s.workAt=Math.max(0,o.optLong("workAt"));s.cleanAt=Math.max(0,o.optLong("cleanAt"));
            }catch(Exception ignored){}
            return s;
        }
        void regenerate(long now,int today){
            if(day!=today){day=today;dailyCount=0;}
            if(energyAt<0||energyAt>now)energyAt=now;
            if(healthAt<0||healthAt>now)healthAt=now;
            if(energy<100){long n=(now-energyAt)/E_PERIOD;if(n>0){energy=(int)Math.min(100,energy+n*5);energyAt=energy==100?now:energyAt+n*E_PERIOD;}}
            if(health<100){long n=(now-healthAt)/H_PERIOD;if(n>0){health=(int)Math.min(100,health+n*5);healthAt=health==100?now:healthAt+n*H_PERIOD;}}
        }
        boolean spendEnergy(int n,long now){if(energy<n)return false;if(energy==100)energyAt=now;energy-=n;return true;}
        void loseHealth(int n,long now){if(health==100)healthAt=now;health=Math.max(0,health-n);}
        void task(int exp,int rep){xp=Math.min(10000000,xp+exp);respect=Math.min(10000000,respect+rep);dailyCount++;totalTasks++;}
    }

    private static int today(){Calendar c=Calendar.getInstance();return c.get(Calendar.YEAR)*1000+c.get(Calendar.DAY_OF_YEAR);}
    private void refreshState(){State n=state.copy();n.regenerate(System.currentTimeMillis(),today());if(!n.json().toString().equals(state.json().toString()))persist(n,0,null);}
    /** Save game state, wallet and transaction history in one preferences transaction. */
    private boolean persist(State n,long rubDelta,String reason){
        double before=a.balance;double after=before+rubDelta;
        if(!Double.isFinite(before)||!Double.isFinite(after)||after<0||(rubDelta<0&&(before<-rubDelta||after>=before))||(rubDelta>0&&after<=before)){toast("Недостаточно средств или недопустимый баланс");return false;}
        ArrayList<String> history=new ArrayList<>(a.history);
        if(rubDelta!=0&&reason!=null)history.add(0,"Жухлая Тюряга · "+reason+" · "+(rubDelta>0?"+":"−")+a.rub(Math.abs(rubDelta)));
        SharedPreferences.Editor editor=prefs.edit().putString(KEY,n.json().toString());
        if(rubDelta!=0)editor.putLong("balanceBits",Double.doubleToLongBits(after)).putString("history",String.join("\n",history));
        if(!editor.commit()){toast("Не удалось сохранить прогресс");return false;}
        state=n;
        if(rubDelta!=0){a.balance=after;a.history.clear();a.history.addAll(history);}
        return true;
    }
    private void open(){
        dialog.setCancelable(true);dialog.setCanceledOnTouchOutside(false);dialog.setOnDismissListener(d->{closed=true;timer.removeCallbacks(tick);heroes=null;rooms=null;rooms2=null;rooms3=null;if(!a.isFinishing()&&!a.isDestroyed())a.show("Сайты");});
        if(state.name.isEmpty())createHero();else{refreshState();render(false);}
        dialog.show();timer.post(tick);Window w=dialog.getWindow();if(w!=null){w.setLayout(-1,-1);w.setBackgroundDrawableResource(android.R.color.transparent);w.setStatusBarColor(BG);w.setNavigationBarColor(BG);w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);}
    }
    private int dp(int n){return a.dp(n);}
    private void pad(View v,int l,int t,int r,int b){a.pad(v,l,t,r,b);}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(a);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));return t;}
    private GradientDrawable shape(int color,int r){return a.shape(color,r);}
    private GradientDrawable box(int c1,int c2,int radius,int border){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{c1,c2});d.setCornerRadius(dp(radius));if(border!=0)d.setStroke(dp(1),border);return d;}
    private LinearLayout col(){LinearLayout l=new LinearLayout(a);l.setOrientation(1);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(a);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private void add(LinearLayout l,View v){l.addView(v,new LinearLayout.LayoutParams(-1,-2));}
    private void gap(LinearLayout l,int n){l.addView(new View(a),new LinearLayout.LayoutParams(1,dp(n)));}
    private void toast(String s){if(!closed)Toast.makeText(a,s,Toast.LENGTH_SHORT).show();}
    private TextView button(LinearLayout l,String label,boolean primary,Runnable action){TextView v=text(label,15,primary?BG:PAPER,true);v.setGravity(Gravity.CENTER);pad(v,10,13,10,13);v.setBackground(box(primary?0xffe9c07d:0xff354346,primary?0xffb78342:0xff202d32,12,primary?0xffe8c48d:0xff526064));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(8);l.addView(v,lp);v.setOnClickListener(x->action.run());return v;}
    private void smallButton(LinearLayout l,String label,Runnable action){TextView b=text(label,14,ACCENT,true);b.setGravity(Gravity.CENTER);pad(b,8,7,8,7);b.setBackground(box(PANEL,BG,10,0xff556064));l.addView(b,new LinearLayout.LayoutParams(-2,-2));b.setOnClickListener(v->action.run());}
    private void closeBtn(LinearLayout l){TextView x=text("×",29,PAPER,true);x.setGravity(Gravity.CENTER);x.setContentDescription("Выйти из игры");x.setBackground(box(PANEL,BG,12,0xff526064));l.addView(x,new LinearLayout.LayoutParams(dp(42),dp(42)));x.setOnClickListener(v->dialog.dismiss());}
    private void title(LinearLayout l,String s){TextView t=text(s,21,PAPER,true);pad(t,1,12,0,9);add(l,t);}
    private LinearLayout card(LinearLayout host){LinearLayout c=col();pad(c,14,13,14,14);c.setBackground(box(0xff293638,0xff1a2529,15,0xff445257));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(10);host.addView(c,lp);return c;}
    private void pageHeader(LinearLayout l,String a1,String b){add(l,text(a1,19,PAPER,true));gap(l,4);add(l,text(b,13,MUTED,false));}

    private void createHero(){
        LinearLayout root=col();root.setBackgroundColor(BG);pad(root,16,12,16,12);LinearLayout top=row();TextView brand=text("ЖУХЛАЯ ТЮРЯГА",22,ACCENT,true);top.addView(brand,new LinearLayout.LayoutParams(0,-2,1));closeBtn(top);add(root,top);
        ScrollView sv=new ScrollView(a);root.addView(sv,new LinearLayout.LayoutParams(-1,0,1));LinearLayout inner=col();pad(inner,0,5,0,16);sv.addView(inner);title(inner,"Выбери персонажа");add(inner,text("Создай героя и придумай ему имя.",13,MUTED,false));gap(inner,12);
        LinearLayout picks=row();picks.setGravity(Gravity.TOP);add(inner,picks);LinearLayout[] cells=new LinearLayout[2];TextView[] names=new TextView[2];
        for(int i=0;i<2;i++){final int id=i;LinearLayout c=col();pad(c,6,6,6,9);cells[i]=c;LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(i==0)lp.rightMargin=dp(9);picks.addView(c,lp);c.setBackground(box(PANEL,BG,14,i==selection?ACCENT:0xff465257));State sample=new State();sample.hero=i;Scene scene=new Scene(sample,true);c.addView(scene,new LinearLayout.LayoutParams(-1,dp(195)));names[i]=text(i==0?"Мужчина":"Женщина",15,PAPER,true);names[i].setGravity(Gravity.CENTER);add(c,names[i]);c.setOnClickListener(v->{selection=id;for(int z=0;z<2;z++)cells[z].setBackground(box(PANEL,BG,14,z==id?ACCENT:0xff465257));});}
        gap(inner,22);add(inner,text("Имя или прозвище",14,ACCENT,true));gap(inner,7);EditText name=new EditText(a);name.setSingleLine(true);name.setHint("Например, Жухлый");name.setHintTextColor(MUTED);name.setTextColor(PAPER);name.setTextSize(17);name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(24)});name.setBackground(box(PANEL,BG,11,0xff526064));pad(name,12,13,12,13);add(inner,name);
        button(inner,"Начать путь",true,()->{String n=name.getText().toString().trim();if(n.length()<2){name.setError("Минимум 2 символа");return;}State next=new State();next.name=n;next.hero=selection;next.day=today();if(persist(next,0,null)){((android.view.inputmethod.InputMethodManager)a.getSystemService(android.content.Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(name.getWindowToken(),0);tab=0;render(false);}});
        dialog.setContentView(root);
    }

    private void render(boolean keepScroll){
        if(closed)return;int y=keepScroll&&scroll!=null?scroll.getScrollY():0;refreshState();
        trainButton=workButton=cleanButton=null;healthValue=energyValue=recoveryText=null;healthBar=energyBar=null;shell=col();shell.setBackgroundColor(BG);pad(shell,12,10,12,8);header=col();
        LinearLayout top=row();LinearLayout info=col();top.addView(info,new LinearLayout.LayoutParams(0,-2,1));add(info,text("ЖУХЛАЯ ТЮРЯГА",12,ACCENT,true));TextView nm=text(state.name+"  ·  Ур. "+state.level(),25,PAPER,true);nm.setMaxLines(1);nm.setEllipsize(android.text.TextUtils.TruncateAt.END);add(info,nm);closeBtn(top);add(header,top);gap(header,8);
        LinearLayout metrics=row();metric(metrics,"ЗДОРОВЬЕ",state.health+"/100",0xffdf7e72,state.health);metric(metrics,"ЭНЕРГИЯ",state.energy+"/100",0xff83dbac,state.energy);metric(metrics,"АВТОРИТЕТ",String.valueOf(state.respect),ACCENT,-1);add(header,metrics);recoveryText=text("",11,MUTED,false);pad(recoveryText,2,4,0,3);add(header,recoveryText);gap(header,4);
        LinearLayout money=row();money.setBackground(box(PANEL,BG,10,0xff3d4b4d));pad(money,10,7,10,7);TextView amount=text("Банк  ·  "+a.rub(a.balance),14,GREEN,true);money.addView(amount,new LinearLayout.LayoutParams(0,-2,1));money.addView(text("XP "+(state.xp%100)+"/100",12,ACCENT,true));add(header,money);gap(header,5);LinearLayout cans=row();pad(cans,9,6,9,6);cans.setBackground(box(PANEL,BG,10,0xff3d4b4d));TextView canBalance=text("Сгущёнка  ·  "+state.cans+" бан.",14,ACCENT,true);cans.addView(canBalance,new LinearLayout.LayoutParams(0,-2,1));smallButton(cans,"Пополнить",()->buyCansDialog());add(header,cans);gap(header,8);add(shell,header);
        scroll=new ScrollView(a);scroll.setFillViewport(true);shell.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));content=col();pad(content,0,0,0,10);scroll.addView(content);
        if(tab==0)room();else if(tab==1)yard();else if(tab==2)tasks();else if(tab==3)bosses();else shop();
        LinearLayout nav=row();pad(nav,0,7,0,0);for(int i=0;i<TABS.length;i++){final int t=i;boolean active=i==tab;TextView v=text(TABS[i],13,active?BG:PAPER,true);v.setGravity(Gravity.CENTER);pad(v,1,14,1,14);v.setBackground(box(active?0xffdfb572:PANEL,active?0xffb38243:BG,9,active?ACCENT:0xff3b494d));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(i!=TABS.length-1)lp.rightMargin=dp(4);nav.addView(v,lp);v.setOnClickListener(x->{tab=t;render(false);});}add(shell,nav);
        dialog.setContentView(shell);updateTimers();if(y>0){ScrollView sc=scroll;sc.post(()->sc.scrollTo(0,y));}
    }
    private void metric(LinearLayout l,String title,String value,int color,int progress){LinearLayout c=col();pad(c,9,8,9,8);c.setBackground(box(PANEL,BG,10,0xff3b494d));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(l.getChildCount()<2)lp.rightMargin=dp(5);l.addView(c,lp);TextView label=text(title,10,MUTED,true);add(c,label);gap(c,3);TextView v=text(value,17,color,true);add(c,v);if(title.equals("ЗДОРОВЬЕ"))healthValue=v;else if(title.equals("ЭНЕРГИЯ"))energyValue=v;if(progress>=0){ProgressBar p=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);p.setMax(100);p.setProgress(progress);p.setProgressTintList(ColorStateList.valueOf(color));c.addView(p,new LinearLayout.LayoutParams(-1,dp(4)));if(title.equals("ЗДОРОВЬЕ"))healthBar=p;else if(title.equals("ЭНЕРГИЯ"))energyBar=p;}else gap(c,4);}
    private void room(){
        LinearLayout sceneBox=col();sceneBox.setBackground(box(PANEL,BG,16,0xff586164));sceneBox.setClipToOutline(true);add(content,sceneBox);Scene scene=new Scene(state,false);sceneBox.addView(scene,new LinearLayout.LayoutParams(-1,dp(305)));scene.setOnClickListener(v->{if(scene.tapX<.28f)rest();else if(scene.tapX>.76f){if(state.room==11){if(state.energy==100&&state.health==100){toast("Силы уже восстановлены");return;}buy("Обед на кухне",350,n->{n.energy=Math.min(100,n.energy+20);n.health=Math.min(100,n.health+10);});}else if(state.radio)inventory();else{tab=4;render(false);}}else handPicker();});
        LinearLayout nameRow=row();pad(nameRow,13,10,13,10);TextView name=text(ROOM[state.room]+"  ·  "+(state.hero==0?"Мужчина":"Женщина"),16,PAPER,true);nameRow.addView(name,new LinearLayout.LayoutParams(0,-2,1));smallButton(nameRow,"Улучшить ›",()->{tab=4;render(false);});add(sceneBox,nameRow);
        title(content,"Персонаж");LinearLayout stats=card(content);pageHeader(stats,"Сила  "+state.strength,"Заданий выполнено: "+state.totalTasks+" · Побед над боссами: "+state.cleared+"/"+BOSS.length);button(stats,"Двор и тренировки",false,()->{tab=1;render(false);});button(stats,"Инвентарь и экипировка",false,()->inventory());
        title(content,"Предмет в руке");LinearLayout held=card(content);pageHeader(held,HAND[state.hand],"Видимый предмет и анимация в правой руке героя.");button(held,"Выбрать предмет",false,()->handPicker());title(content,"Моя камера");LinearLayout rest=card(content);pageHeader(rest,"Отдых","Здоровье и энергия восстанавливаются со временем. В камере можно отдохнуть мгновенно за виртуальные рубли.");button(rest,"Отдохнуть · 500 ₽",true,()->rest());
    }
    private void rest(){refreshState();if(state.health==100&&state.energy==100){toast("Уже всё восстановлено");return;}buy("Отдых",500,n->{n.energy=Math.min(100,n.energy+30);n.health=Math.min(100,n.health+20);n.energyAt=n.healthAt=System.currentTimeMillis();});}
    private void yard(){title(content,"Тюремный двор");LinearLayout t=card(content);pageHeader(t,"Тренировка","Сила +2 · опыт +15 · авторитет +3\nЭнергия −10 · каждые 2 минуты");trainButton=button(t,"Тренироваться"+cooldown(state.trainAt),true,()->task(0));gap(content,4);LinearLayout p=card(content);pageHeader(p,"Мастерская","Опыт +20 · авторитет +5 · награда  1 800 ₽\nЭнергия −15 · каждые 3 минуты");workButton=button(p,"Работать"+cooldown(state.workAt),true,()->task(1));}
    private void tasks(){title(content,"Дела на сегодня");LinearLayout d=card(content);pageHeader(d,"Ежедневное задание","Выполни 3 действия во дворе или камере.");ProgressBar bar=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(3);bar.setProgress(Math.min(3,state.dailyCount));bar.setProgressTintList(ColorStateList.valueOf(ACCENT));add(d,bar);add(d,text(Math.min(3,state.dailyCount)+"/3 · Награда 5 000 ₽ и 40 XP",14,ACCENT,true));button(d,state.claimedDay==state.day?"Награда получена":state.dailyCount>=3?"Забрать награду":"Продолжай выполнять дела",state.claimedDay!=state.day&&state.dailyCount>=3,()->{refreshState();if(state.claimedDay==state.day||state.dailyCount<3){toast("Награда пока недоступна");return;}State n=state.copy();n.claimedDay=n.day;n.xp=Math.min(10000000,n.xp+40);n.respect+=8;if(persist(n,5000,"Ежедневное задание")){toast("Награда получена");render(true);}});
        LinearLayout clean=card(content);pageHeader(clean,"Навести порядок","Опыт +12 · авторитет +2 · награда  450 ₽\nЭнергия −8 · каждые 60 секунд");cleanButton=button(clean,"Прибраться"+cooldown(state.cleanAt),true,()->task(2));button(content,"Во двор",false,()->{tab=1;render(false);});}
    private void updateTimers(){if(healthValue!=null){healthValue.setText(state.health+"/100");if(healthBar!=null)healthBar.setProgress(state.health);}if(energyValue!=null){energyValue.setText(state.energy+"/100");if(energyBar!=null)energyBar.setProgress(state.energy);}if(recoveryText!=null){String e=state.energy>=100?"полная":"+5"+cooldown(state.energyAt+E_PERIOD);String h=state.health>=100?"полное":"+5"+cooldown(state.healthAt+H_PERIOD);recoveryText.setText("Энергия: "+e+" · Здоровье: "+h);}if(trainButton!=null)trainButton.setText("Тренироваться"+cooldown(state.trainAt));if(workButton!=null)workButton.setText("Работать"+cooldown(state.workAt));if(cleanButton!=null)cleanButton.setText("Прибраться"+cooldown(state.cleanAt));}
    private String cooldown(long until){long s=(Math.max(0,until-System.currentTimeMillis())+999)/1000;return s>0?"  ·  "+(s/60)+":"+String.format(Locale.US,"%02d",s%60):"";}
    private void task(int kind){
        refreshState();long now=System.currentTimeMillis();long until=kind==0?state.trainAt:kind==1?state.workAt:state.cleanAt;if(now<until){toast("Подожди"+cooldown(until));render(true);return;}State n=state.copy();int cost=kind==0?10:kind==1?15:8;if(!n.spendEnergy(cost,now)){toast("Недостаточно энергии");return;}
        long reward=0;String reason="";if(kind==0){n.strength=Math.min(10000,n.strength+2);n.task(15,3);n.trainAt=now+120000L;reason="Тренировка";}else if(kind==1){n.task(20,5);n.workAt=now+180000L;reward=1800;reason="Работа в мастерской";}else{n.task(12,2);n.cleanAt=now+60000L;reward=450;reason="Порядок в камере";}if(persist(n,reward,reason)){toast(reward>0?"Выполнено · +"+a.rub(reward):"Сила +2");render(true);}
    }
    private void bosses(){title(content,"Авторитеты района");for(int i=0;i<BOSS.length;i++){final int id=i;LinearLayout c=card(content);boolean won=i<state.cleared,active=i==state.cleared&&state.level()>=BOSS_LEVEL[i];pageHeader(c,BOSS[i]+(won?"  ✓":""),"Уровень "+BOSS_LEVEL[i]+" · Награда "+a.rub(BOSS_PRIZE[i])+" · "+(won?"Побеждён":active?"Доступен":"Закрыт"));int hp=won?0:i==state.cleared?state.bossHp:BOSS_HP[i];ProgressBar bar=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(BOSS_HP[i]);bar.setProgress(hp);bar.setProgressTintList(ColorStateList.valueOf(0xffd06a56));add(c,bar);add(c,text("Выносливость соперника "+hp+"/"+BOSS_HP[i],12,MUTED,false));if(active){add(c,text("Действие: −8 энергии · сила "+state.strength,13,ACCENT,true));button(c,"Бросить вызов",true,()->fight(id));}else if(!won)add(c,text("Повышай уровень и проходи предыдущие испытания.",12,MUTED,false));}}
    private void fight(int id){refreshState();if(id!=state.cleared||id>=BOSS.length||state.level()<BOSS_LEVEL[id])return;if(state.health<15){toast("Недостаточно здоровья");return;}long now=System.currentTimeMillis();State n=state.copy();if(!n.spendEnergy(8,now)){toast("Недостаточно энергии");return;}int damage=Math.max(1,n.strength+n.level()*3);n.bossHp=Math.max(0,n.bossHp-damage);long reward=0;if(n.bossHp==0){reward=BOSS_PRIZE[id];n.cleared++;n.xp=Math.min(10000000,n.xp+80+id*40);n.respect+=25+id*15;n.bossHp=n.cleared<BOSS.length?BOSS_HP[n.cleared]:0;}else n.loseHealth(5+id*3,now);if(persist(n,reward,"Победа над "+BOSS[id])){toast(reward>0?"Победа! +"+a.rub(reward):"Соперник потерял "+damage+" выносливости");render(true);}}
    private void shop(){title(content,"Лавка");
        LinearLayout canShop=card(content);pageHeader(canShop,"Сгущёнка · "+state.cans+" бан.","Валюта для приобретения камер. Одна банка = "+a.rub(CAN_PRICE)+" с текущего счёта.");
        button(canShop,"Купить сгущёнку",true,()->buyCansDialog());
        LinearLayout c=card(content);pageHeader(c,"Каталог камер · "+(state.unlockedRoom+1)+"/"+ROOM.length,ROOM[state.room]+" · следующие камеры приобретаются за сгущёнку.");
        for(int i=0;i<ROOM.length;i++){final int tier=i;boolean owned=tier<=state.unlockedRoom;LinearLayout line=row();pad(line,0,9,0,5);RoomPreview preview=new RoomPreview(tier);LinearLayout.LayoutParams previewLp=new LinearLayout.LayoutParams(dp(54),dp(54));previewLp.rightMargin=dp(9);line.addView(preview,previewLp);TextView title=text(ROOM[tier],15,owned?GREEN:PAPER,true);line.addView(title,new LinearLayout.LayoutParams(0,-2,1));line.addView(text(owned?(tier==state.room?"Текущая":"Куплено"):ROOM_COST[tier-1]+" бан.",13,owned?GREEN:ACCENT,true));add(c,line);if(owned&&tier!=state.room)button(c,"Зайти в камеру",false,()->{State n=state.copy();n.room=tier;if(persist(n,0,null)){tab=0;render(false);}});else if(!owned)button(c,tier==state.unlockedRoom+1?"Приобрести":"Сначала предыдущая камера",tier==state.unlockedRoom+1,()->{if(tier!=state.unlockedRoom+1){toast("Сначала улучши предыдущий уровень");return;}buyRoom(tier);});}
        if(state.unlockedRoom==ROOM.length-1)add(c,text("Максимальный уровень камеры",14,GREEN,true));
        LinearLayout outfits=card(content);pageHeader(outfits,"Одежда и татуировки","Изменяют внешний вид героя на экране камеры.");
        button(outfits,state.boughtOutfit?(state.outfit==1?"Надет бордовый жилет":"Надеть бордовый жилет"):"Бордовый жилет · 8 000 ₽",!state.boughtOutfit,()->{if(state.boughtOutfit)equip(1,state.tattoo);else buy("Бордовый жилет",8000,n->{n.boughtOutfit=true;n.outfit=1;});});
        button(outfits,"Надеть базовую одежду",false,()->equip(0,state.tattoo));
        button(outfits,state.boughtTattoo?(state.tattoo?"Скрыть татуировку":"Показать татуировку"):"Декоративная татуировка · 4 500 ₽",!state.boughtTattoo,()->{if(state.boughtTattoo)equip(state.outfit,!state.tattoo);else buy("Декоративная татуировка",4500,n->{n.boughtTattoo=true;n.tattoo=true;});});
        LinearLayout hand=card(content);pageHeader(hand,"Предметы в руке","Чётки, чай, кастет и фирменное Жухлое молоко.");for(int i=1;i<HAND.length;i++){final int id=i;boolean owned=(state.handOwned&(1<<(id-1)))!=0;button(hand,owned?(state.hand==id?HAND[id]+" · надето":HAND[id]+" · взять"):HAND[id]+" · "+a.rub(HAND_PRICE[id]),!owned,()->{if((state.handOwned&(1<<(id-1)))!=0)hold(id);else buy(HAND[id],HAND_PRICE[id],n->{n.handOwned|=1<<(id-1);n.hand=id;});});}button(hand,"Убрать предмет",false,()->hold(0));
        LinearLayout goods=card(content);pageHeader(goods,"Предметы для камеры","Укрась комнату или пополни силы.");
        button(goods,state.radio?"Радиоприёмник установлен":"Радиоприёмник · 3 500 ₽",!state.radio,()->{if(state.radio){toast("Уже установлен");return;}buy("Радиоприёмник",3500,n->n.radio=true);});
        button(goods,"Аптечка +50 здоровья · 1 200 ₽",true,()->{if(state.health==100){toast("Здоровье уже полное");return;}buy("Аптечка",1200,n->n.health=Math.min(100,n.health+50));});
        button(goods,"Чай +50 энергии · 900 ₽",true,()->{if(state.energy==100){toast("Энергия уже полная");return;}buy("Чай",900,n->n.energy=Math.min(100,n.energy+50));});}
    private void buyRoom(int tier){
        if(tier!=state.unlockedRoom+1||tier>=ROOM.length)return;int price=ROOM_COST[tier-1];
        if(state.cans<price){toast("Не хватает "+(price-state.cans)+" банок сгущёнки");buyCansDialog();return;}
        new android.app.AlertDialog.Builder(a).setTitle(ROOM[tier]).setMessage("Приобрести камеру за "+price+" банок сгущёнки?").setNegativeButton("Отмена",null).setPositiveButton("Купить",(d,w)->{if(closed||tier!=state.unlockedRoom+1||state.cans<price)return;State n=state.copy();n.cans-=price;n.room=tier;n.unlockedRoom=tier;if(persist(n,0,null)){toast("Новая камера открыта!");tab=0;render(false);}}).show();
    }
    private void buyCansDialog(){
        LinearLayout wrap=col();pad(wrap,16,10,16,16);add(wrap,text("Цена банки: "+a.rub(CAN_PRICE),15,BG,true));gap(wrap,5);add(wrap,text("Доступно на текущем счёте: "+a.rub(a.balance),14,BG,false));gap(wrap,10);
        EditText quantity=new EditText(a);quantity.setSingleLine(true);quantity.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);quantity.setFilters(new InputFilter[]{new InputFilter.LengthFilter(7)});quantity.setHint("Количество банок");quantity.setText("10");add(wrap,quantity);
        LinearLayout choices=row();for(int count:new int[]{10,50,100,500}){final int n=count;TextView v=text(String.valueOf(n),14,ACCENT,true);v.setGravity(Gravity.CENTER);pad(v,3,8,3,8);v.setBackground(shape(PANEL,8));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.rightMargin=dp(4);choices.addView(v,lp);v.setOnClickListener(x->quantity.setText(String.valueOf(n)));}gap(wrap,6);add(wrap,choices);gap(wrap,10);TextView total=text("К оплате: "+a.rub(10L*CAN_PRICE),15,BG,true);add(wrap,total);
        quantity.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence t,int st,int c,int af){}public void onTextChanged(CharSequence t,int st,int before,int count){try{long n=Long.parseLong(t.toString());total.setText("К оплате: "+a.rub(n*CAN_PRICE));}catch(Exception e){total.setText("Укажи количество");}}public void afterTextChanged(android.text.Editable e){}});
        android.app.AlertDialog d=new android.app.AlertDialog.Builder(a).setTitle("Купить сгущёнку").setView(wrap).setNegativeButton("Отмена",null).setPositiveButton("Купить",null).create();d.setOnShowListener(x->d.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{if(closed){d.dismiss();return;}try{int count=Integer.parseInt(quantity.getText().toString());if(count<=0||count>MAX_CANS-state.cans){quantity.setError("Проверь количество");return;}long price=(long)count*CAN_PRICE;if(a.balance<price||!Double.isFinite(a.balance)){quantity.setError("Недостаточно рублей на счёте");return;}State n=state.copy();n.cans+=count;if(persist(n,-price,"Покупка сгущёнки ×"+count)){d.dismiss();toast("Получено "+count+" банок");render(true);}}catch(Exception e){quantity.setError("Введи целое число");}}));d.show();
    }
    interface Edit { void apply(State n); }
    private void buy(String label,int price,Edit edit){
        if(!Double.isFinite(a.balance)||a.balance<price){toast("На текущем счёте не хватает средств");return;}
        new android.app.AlertDialog.Builder(a).setTitle(label).setMessage("Списать "+a.rub(price)+" с виртуального текущего счёта?").setNegativeButton("Отмена",null).setPositiveButton("Купить",(d,w)->{if(closed)return;State n=state.copy();edit.apply(n);if(persist(n,-price,label)){toast("Куплено: "+label);render(true);}}).show();
    }
    private void equip(int clothes,boolean tattoo){State n=state.copy();n.outfit=n.boughtOutfit?clothes:0;n.tattoo=n.boughtTattoo&&tattoo;if(persist(n,0,null))render(true);}
    private void hold(int id){if(id<0||id>=HAND.length||id>0&&(state.handOwned&(1<<(id-1)))==0)return;State n=state.copy();n.hand=id;if(persist(n,0,null))render(true);}
    private void handPicker(){ArrayList<String> labels=new ArrayList<>();ArrayList<Integer> ids=new ArrayList<>();for(int i=0;i<HAND.length;i++)if(i==0||(state.handOwned&(1<<(i-1)))!=0){ids.add(i);labels.add((state.hand==i?"✓  ":"")+HAND[i]);}new android.app.AlertDialog.Builder(a).setTitle("Что держать в руке").setItems(labels.toArray(new String[0]),(d,w)->hold(ids.get(w))).setNegativeButton("Закрыть",null).setPositiveButton("В лавку",(d,w)->{tab=4;render(false);}).show();}
    private void inventory(){LinearLayout items=col();pad(items,15,10,15,15);add(items,text("Базовая одежда: есть",16,BG,true));add(items,text("Бордовый жилет: "+(state.boughtOutfit?"есть":"не куплен"),15,BG,false));add(items,text("Татуировка: "+(state.boughtTattoo?"есть":"не куплена"),15,BG,false));add(items,text("Радиоприёмник: "+(state.radio?"установлен":"не куплен"),15,BG,false));add(items,text("В правой руке: "+HAND[state.hand],15,BG,true));for(int i=1;i<HAND.length;i++)if((state.handOwned&(1<<(i-1)))!=0)add(items,text("• "+HAND[i],14,BG,false));new android.app.AlertDialog.Builder(a).setTitle("Инвентарь").setView(items).setNegativeButton("Закрыть",null).setPositiveButton("Открыть лавку",(d,w)->{tab=4;render(false);}).show();}

    static final class Badge extends View {
        final Paint p=new Paint(3);Badge(android.content.Context c){super(c);}
        @Override protected void onDraw(Canvas c){super.onDraw(c);float z=Math.min(getWidth(),getHeight())/100f;c.save();c.translate((getWidth()-100*z)/2,(getHeight()-100*z)/2);c.scale(z,z);p.setShader(new LinearGradient(0,0,100,100,0xff657678,0xff16292c,Shader.TileMode.CLAMP));c.drawRoundRect(2,2,98,98,22,22,p);p.setShader(null);p.setColor(0xffbaa16e);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);c.drawRoundRect(5,5,95,95,20,20,p);p.setStyle(Paint.Style.FILL);p.setColor(0xff263638);c.drawRoundRect(19,15,81,85,6,6,p);p.setShader(new LinearGradient(20,0,78,0,0xffbbbfb4,0xff677c7c,Shader.TileMode.CLAMP));for(int x=23;x<80;x+=12)c.drawRoundRect(x,18,x+5,82,2,2,p);c.drawRoundRect(20,27,82,32,1,1,p);c.drawRoundRect(20,68,82,73,1,1,p);p.setShader(null);p.setColor(0xffdbad68);c.drawRoundRect(39,44,63,64,5,5,p);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(4);c.drawArc(43,32,59,48,180,180,false,p);p.setStyle(Paint.Style.FILL);p.setColor(0xff2a2a27);c.drawCircle(51,53,3,p);c.drawRect(49.5f,53,52.5f,59,p);c.restore();}
    }

    private final class RoomPreview extends View {
        final int tier;final Paint p=new Paint(3);RoomPreview(int tier){super(a);this.tier=tier;}
        @Override protected void onDraw(Canvas c){Bitmap art=tier>=8&&rooms3!=null?rooms3:tier>=4&&rooms2!=null?rooms2:rooms;if(art==null)return;int w=art.getWidth()/2,h=art.getHeight()/2,i=tier%4;Rect src=new Rect(i%2*w+2,i/2*h+2,(i%2+1)*w-2,(i/2+1)*h-2);p.setFilterBitmap(true);c.drawBitmap(art,src,new RectF(0,0,getWidth(),getHeight()),p);}
    }

    /** Hand-rendered, original layered cell illustration and optional painted character atlas. */
    private final class Scene extends View {
        float tapX=.5f;final State s; final boolean selectionOnly; final Paint p=new Paint(3);final Rect src=new Rect();final RectF dst=new RectF();final java.util.Random rnd=new java.util.Random(27);
        Scene(State s,boolean sel){super(a);this.s=s;selectionOnly=sel;setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
        @Override public boolean onTouchEvent(MotionEvent e){if(e.getActionMasked()==MotionEvent.ACTION_UP&&getWidth()>0)tapX=e.getX()/getWidth();return super.onTouchEvent(e);}
        void fill(int color){p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(color);}
        void grad(float x1,float y1,float x2,float y2,int c1,int c2){p.setStyle(Paint.Style.FILL);p.setShader(new LinearGradient(x1,y1,x2,y2,c1,c2,Shader.TileMode.CLAMP));}
        void rect(Canvas c,float x,float y,float w,float h,float r,int color){fill(color);c.drawRoundRect(x,y,x+w,y+h,r,r,p);}
        void oval(Canvas c,float x,float y,float w,float h,int color){fill(color);c.drawOval(x,y,x+w,y+h,p);}
        void line(Canvas c,float x1,float y1,float x2,float y2,float stroke,int color){fill(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(stroke);p.setStrokeCap(Paint.Cap.ROUND);c.drawLine(x1,y1,x2,y2,p);p.setStyle(Paint.Style.FILL);}
        void poly(Canvas c,int color,float... q){fill(color);Path path=new Path();path.moveTo(q[0],q[1]);for(int i=2;i<q.length;i+=2)path.lineTo(q[i],q[i+1]);path.close();c.drawPath(path,p);}
        @Override protected void onDraw(Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight();if(w<=0||h<=0)return;c.save();c.drawColor(BG);float scale=Math.min(w/(selectionOnly?280f:440f),h/340f);c.translate((w-440*scale)/2,(h-340*scale)/2);c.scale(scale,scale);
            grad(0,0,350,260,s.room>=2?0xff536359:0xff38464a,s.room>=2?0xff263a39:0xff17272c);c.drawRect(0,0,440,340,p);
            Bitmap stage=s.room>=8&&rooms3!=null?rooms3:s.room>=4&&rooms2!=null?rooms2:rooms;
            if(!selectionOnly&&stage!=null&&!stage.isRecycled()){
                int rw=stage.getWidth()/2,rh=stage.getHeight()/2;int ri=s.room>=8&&rooms3==null?3:s.room>=4&&rooms2==null?3:s.room%4;int col=ri%2,row=ri/2;Rect region=new Rect(col*rw+2,row*rh+2,(col+1)*rw-2,(row+1)*rh-2);fill(Color.WHITE);p.setFilterBitmap(true);c.drawBitmap(stage,region,new RectF(0,0,440,340),p);p.setFilterBitmap(false);
                if(s.radio&&s.room<8){rect(c,350,165,48,20,3,0xff292e2d);rect(c,353,168,26,13,2,0xff161e20);for(int i=0;i<3;i++)line(c,357,171+i*4,377,171+i*4,1,0xff7c8278);oval(c,384,170,9,9,0xffaea994);line(c,387,165,397,143,1.3f,0xffaeb9a3);}
            }else if(!selectionOnly){
                // masonry, plaster, window with metal bars, floor planes and hanging lamp
                for(int y=16;y<230;y+=26){line(c,0,y,440,y,1,0x243b2622);for(int x=(y%52==16?0:38);x<440;x+=74)line(c,x,y,x,y+26,1,0x20402018);}
                rnd.setSeed(27);for(int i=0;i<280;i++){float x=rnd.nextFloat()*440,y=rnd.nextFloat()*235;oval(c,x,y,1+rnd.nextFloat()*3,1,0x164c3827);}
                rect(c,25,26,94,105,4,0xff111d25);rect(c,31,32,82,92,3,0xff294c60);for(int x=41;x<110;x+=18)line(c,x,34,x,120,4,0xff121b20);line(c,33,78,111,78,4,0xff172229);rect(c,20,127,104,7,2,0xff74736b);
                poly(c,s.room>=2?0xff5b5144:0xff3e3a34,0,233,440,233,440,340,0,340);for(int y=251;y<340;y+=17)line(c,0,y,440,y,1,0xff272d2c);for(int i=-4;i<=6;i++)line(c,220+i*42,233,220+i*86,340,1,0x44332e2a);
                // bed, built in steel or wood, with pillow and blankets
                rect(c,16,174,155,14,3,0xff10191a);line(c,24,167,24,257,7,0xff677477);line(c,156,167,156,257,7,0xff677477);line(c,24,179,156,179,7,0xff677477);
                rect(c,20,177,142,24,5,s.room==0?0xff737b73:0xffb6ac8b);rect(c,24,178,38,19,7,0xffe0dfd1);rect(c,65,181,96,23,4,s.room>=1?0xff836f47:0xff4c6968);for(int x=74;x<160;x+=12)line(c,x,185,x,198,1,0x60b5b39a);
                // side table and drawer geometry
                int wood=s.room>=1?0xffa07b4b:0xff5d675f;rect(c,330,169,93,13,3,wood);rect(c,335,182,83,70,2,0xff26312e);rect(c,341,185,71,26,3,wood);rect(c,341,215,71,29,3,wood);rect(c,372,195,11,3,1,0xffdbcb9b);rect(c,372,225,11,3,1,0xffdbcb9b);
                rect(c,343,152,16,17,3,0xffb9b8a6);line(c,359,156,365,160,2,0xffb9b8a6);line(c,365,160,359,166,2,0xffb9b8a6);
                if(s.radio){rect(c,370,139,47,30,4,0xff2a2e2f);rect(c,373,143,27,21,2,0xff161e20);for(int i=0;i<4;i++)line(c,378,148+i*4,395,148+i*4,1,0xff737d76);oval(c,403,148,9,9,0xffaea994);line(c,406,139,413,116,2,0xffaeb9a3);}
                if(s.room>=2){rect(c,326,55,94,53,4,0xff836a48);rect(c,330,59,86,45,2,0xff344a43);poly(c,0xff71867d,333,100,354,73,371,97,389,67,413,100);oval(c,395,65,11,11,0xffd5bd79);oval(c,382,251,34,11,0xff4c4031);rect(c,391,225,16,28,2,0xff8a704a);for(int j=0;j<4;j++)line(c,399,233,387+j*8,214-j*2,4,0xff628f58);}
                if(s.room>=3){rect(c,112,252,205,70,13,0xff714b3e);rect(c,119,259,191,56,10,0xff9b674d);for(int i=0;i<8;i++)line(c,139+i*22,265,139+i*22,308,1,0xffd2ac70);rect(c,173,164,92,105,27,0xff673a39);rect(c,179,168,80,87,23,0xffa76d52);}
                else{rect(c,180,212,80,18,4,0xff8d8875);line(c,186,225,181,274,7,0xff434b47);line(c,254,225,259,274,7,0xff434b47);line(c,181,264,259,264,5,0xff4b5851);}
                line(c,220,0,220,15,2,0xff11171a);poly(c,0xffb4a07d,204,16,236,16,248,32,192,32);oval(c,194,29,52,7,0xffe9ca8a);
                p.setStyle(Paint.Style.FILL);p.setShader(new RadialGradient(220,42,170,new int[]{0x33f6c97b,0x00f6c97b},null,Shader.TileMode.CLAMP));c.drawCircle(220,42,170,p);p.setShader(null);
            }else{rect(c,50,22,340,296,22,0x293d5053);}
            if(!selectionOnly){if(s.room<=1)poorRoomMotion(c);if(s.room==8&&rooms3!=null)catTail(c);if(s.room==9&&rooms3!=null)television(c);if(s.room==10&&rooms3!=null)flagMotion(c);if(s.room==11&&rooms3!=null)kitchenSteam(c);}
            float move=(float)Math.sin(SystemClock.uptimeMillis()/1150.0)*1.3f;
            c.save();c.translate(!selectionOnly&&s.room>=4&&s.room<8&&rooms2!=null?49:0,move);oval(c,139,295,162,20,0x70111818);
            if(heroes!=null&&!heroes.isRecycled()){
                int sw=heroes.getWidth()/2,sh=heroes.getHeight()/2;src.set(s.outfit*sw,s.hero*sh,(s.outfit+1)*sw,(s.hero+1)*sh);if(!selectionOnly&&rooms!=null)dst.set(95,76,345,326);else dst.set(80,35,360,315);
                fill(Color.WHITE);p.setFilterBitmap(true);c.drawBitmap(heroes,src,dst,p);p.setFilterBitmap(false);
                if(s.tattoo){float tx=rooms!=null&&!selectionOnly?178:177,ty=rooms!=null&&!selectionOnly?194:181;fill(0xff26373a);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.7f);c.drawCircle(tx,ty,5,p);c.drawCircle(tx,ty,2,p);p.setStyle(Paint.Style.FILL);}
            }else drawPerson(c);
            if(!selectionOnly)drawHand(c);
            c.restore();c.restore();if(isShown())postInvalidateDelayed(40);
        }
        private void poorRoomMotion(Canvas c){
            float t=SystemClock.uptimeMillis()/1000f;
            // Small corroded pipe and water droplets, then ripples on the floor.
            line(c,410,-2,410,67,9,0xff293233);line(c,407,-2,407,66,2,0xff7c8581);line(c,410,66,385,66,9,0xff4c5550);line(c,385,66,385,78,8,0xff454e4a);rect(c,402,26,16,6,2,0xff676e66);rect(c,378,74,14,7,2,0xff6d7770);
            for(int i=0;i<2;i++){float phase=(t*.63f+i*.50f)%1f;float y=82+phase*phase*172;oval(c,383,y,4,8,Color.argb((int)(210*(1-phase*.3f)),137,193,206));line(c,384,y+1,384,y+4,1,0xffd0ece8);}
            oval(c,369,253,34,8,0x765c8d90);for(int i=0;i<2;i++){float phase=(t*.63f+i*.5f)%1;fill(Color.argb((int)(130*(1-phase)),158,204,205));p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1);c.drawOval(386-phase*18,257-phase*4,386+phase*18,257+phase*4,p);p.setStyle(Paint.Style.FILL);}
            // Original small rats cross the foreground in opposite directions.
            float progress=(t*.115f)%1f,other=(t*.09f+.45f)%1f;
            rat(c,-34+progress*508,288+(float)Math.sin(t*2)*2,false,t);
            rat(c,474-other*508,315+(float)Math.sin(t*1.6)*2,true,t+1.9f);
        }
        private void rat(Canvas c,float x,float y,boolean left,float t){
            c.save();c.translate(x,y);if(left)c.scale(-1,1);
            oval(c,-14,9,35,5,0x75131a19);
            Path tail=new Path();tail.moveTo(-11,5);tail.cubicTo(-22,8,-27,3+(float)Math.sin(t*7)*4,-33,2+(float)Math.sin(t*6)*3);
            fill(0xff927e70);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.7f);p.setStrokeCap(Paint.Cap.ROUND);c.drawPath(tail,p);p.setStyle(Paint.Style.FILL);
            grad(-12,-7,15,12,0xff918a7f,0xff424745);c.drawOval(-13,-6,13,10,p);oval(c,8,-5,13,10,0xff73746b);poly(c,0xff77776e,16,-3,24,1,15,5);oval(c,10,-10,7,8,0xff94887c);oval(c,12,-8,3,4,0xff65584f);oval(c,17,-2,2,2,0xff121716);
            line(c,22,1,26,0,1,0xffab8b7b);for(int i=0;i<2;i++){float f=(float)Math.sin(t*19+i*Math.PI)*4;line(c,-5+i*13,6,-5+i*13+f,12,1.8f,0xffa09882);}
            c.restore();
        }
        private void catTail(Canvas c){
            float t=SystemClock.uptimeMillis()/1000f;
            // A soft swish from the tail on the cushion, kept in the cat's original color palette.
            float sway=(float)Math.sin(t*1.6f)*5;
            Path tail=new Path();tail.moveTo(20,174);tail.cubicTo(5,178,4,191+sway,19,191+sway);tail.quadTo(33,192+sway,39,184+sway*.5f);
            fill(0xff9a4f20);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(8);c.drawPath(tail,p);
            p.setColor(0xffd48a43);p.setStrokeWidth(5);c.drawPath(tail,p);
            p.setColor(0xffb16a32);p.setStrokeWidth(2);c.drawPath(tail,p);p.setStyle(Paint.Style.FILL);
        }
        private void television(Canvas c){
            float t=SystemClock.uptimeMillis()/1000f;
            // Animated fictional in-game bank advertisement on the actual TV screen.
            c.save();Matrix m=new Matrix();float[] from={0,0,200,0,200,100,0,100};float[] to={269,49,430,28,430,114,269,116};m.setPolyToPoly(from,0,to,0,4);c.concat(m);c.clipRect(0,0,200,100);
            grad(0,0,200,100,0xff5d0c28,0xff0f1929);c.drawRect(0,0,200,100,p);
            float sweep=(t*38)%245-45;grad(sweep,0,sweep+45,0,0x00ffffff,0x22ffb3a5);c.drawRect(sweep,0,sweep+45,100,p);
            for(int i=0;i<15;i++){float x=(i*41+t*6)%200,y=8+(i*19)%84;oval(c,x,y,1.4f,1.4f,0x80eac78b);}
            fill(Color.WHITE);p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));p.setTextAlign(Paint.Align.CENTER);
            int phase=(int)(t/4)%3;
            if(phase==0){rect(c,82,9,36,36,8,0xffd2294d);fill(Color.WHITE);p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));p.setTextSize(27);c.drawText("Ж",100,36,p);p.setTextSize(16);c.drawText("ЖУХЛЫЙ БАНК",100,66,p);p.setTextSize(9);c.drawText("ТВОИ ВИРТУАЛЬНЫЕ ВОЗМОЖНОСТИ",100,82,p);}
            else if(phase==1){rect(c,57,9,86,42,7,0xff9c2145);rect(c,64,17,13,10,2,0xffe6c690);fill(Color.WHITE);p.setTextSize(17);c.drawText("Ж",126,36,p);p.setTextSize(18);c.drawText("ЛУЧШИЙ БАНК",100,70,p);p.setTextSize(15);c.drawText("РОССИИ",100,89,p);}
            else{fill(0xffe0bc79);p.setTextSize(22);c.drawText("ЖУХЛЫЙ",100,37,p);p.setTextSize(22);c.drawText("БАНК",100,62,p);p.setTextSize(10);c.drawText("ИГРАЙ • КОПИ • РАЗВИВАЙСЯ",100,84,p);}
            p.setTextAlign(Paint.Align.LEFT);c.restore();
        }
        private void flagMotion(Canvas c){
            float t=SystemClock.uptimeMillis()/1000f;
            // A hanging tricolor, rippling gently as if air comes through the window.
            float startY=27, height=184;
            int[] colors={0xffeeeeeb,0xff2253ad,0xffb7222e};
            for(int band=0;band<3;band++){
                float top=startY+height*band/3f,bottom=startY+height*(band+1)/3f;
                Path cloth=new Path();
                for(int j=0;j<=12;j++){float u=j/12f;float edge=378+5*u;float span=9+42*((top-startY)/height);float x=edge+span*u+(float)Math.sin(t*2.7+u*5+band*.6)*5*u;float y=top+u*8+(float)Math.sin(t*2.8+u*6+band)*4*u;if(j==0)cloth.moveTo(x,y);else cloth.lineTo(x,y);}
                for(int j=12;j>=0;j--){float u=j/12f;float edge=378+5*u;float span=9+42*((bottom-startY)/height);float x=edge+span*u+(float)Math.sin(t*2.7+u*5+(band+1)*.6)*5*u;float y=bottom+u*8+(float)Math.sin(t*2.8+u*6+band+1)*4*u;cloth.lineTo(x,y);}cloth.close();
                int col=colors[band];grad(378,top,427,bottom,col,BankAppearance.blend(col,0xff18231f,.31f));c.drawPath(cloth,p);
            }
            line(c,378,20,378,215,1.2f,0xffb5a16f);
        }
        private void kitchenSteam(Canvas c){float t=SystemClock.uptimeMillis()/1000f;for(int i=0;i<6;i++){float phase=(t*.55f+i*.17f)%1f;float y=136-phase*62;float x=407+(float)Math.sin(t*1.3+i)*8;float r=4+phase*12;fill(Color.argb((int)(35*(1-phase)),222,229,227));p.setShader(new RadialGradient(x,y,r,new int[]{p.getColor(),0x00ffffff},null,Shader.TileMode.CLAMP));c.drawCircle(x,y,r,p);p.setShader(null);}float stir=(float)Math.sin(t*2.7)*3;line(c,395+stir*.3f,102,402+stir,131,2.1f,0xffaa784e);oval(c,392+stir*.3f,100,5,5,0xffc19b7c);}
        private void drawHand(Canvas c){
            if(s.hand==0)return;
            float time=SystemClock.uptimeMillis()/1000f;
            float x=heroes!=null?(rooms!=null?201:197):163,y=heroes!=null?(rooms!=null?215:190):207;
            c.save();c.translate(x,y);c.rotate((float)Math.sin(time*1.7)*3f);
            if(s.hand==1){
                // loop rotates slowly through the hand while its tail swings
                float phase=time*2.7f;
                fill(0xff5d4834);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.3f);c.drawOval(-8,-2,8,22,p);p.setStyle(Paint.Style.FILL);
                for(int i=0;i<13;i++){double a=i*Math.PI*2/13+phase;float xx=(float)Math.cos(a)*7,yy=10+(float)Math.sin(a)*12;oval(c,xx-2,yy-2,4,4,0xff463025);oval(c,xx-1.6f,yy-1.5f,1.7f,1.5f,0xffd0ad7b);}
                float end=(float)Math.sin(time*2.2)*4;line(c,0,22,end,31,1.6f,0xffad8650);oval(c,end-2.5f,28,5,5,0xff9a6943);
            }else if(s.hand==2){
                c.translate(-5,-6);
                fill(0xffa4aba1);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3.5f);c.drawOval(9,-7,22,10,p);p.setStyle(Paint.Style.FILL);
                grad(-12,-13,15,12,0xffe6e2d4,0xff7c948f);c.drawRoundRect(-13,-12,14,15,5,5,p);oval(c,-13,-15,27,7,0xff583221);line(c,-9,-9,10,-9,1,0xffc7cfbc);
                for(int i=0;i<3;i++){float shift=(time*9+i*7)%21;int alpha=(int)(125*(1-shift/21));line(c,-6+i*6,-15-shift,-8+i*6+(float)Math.sin(time+i)*3,-21-shift,1.3f,Color.argb(alpha,228,235,222));}
            }else if(s.hand==3){
                c.translate(-3,-2);c.rotate(-12);grad(-13,-9,18,14,0xffd4ba7e,0xff775933);c.drawRoundRect(-15,-8,16,11,5,5,p);for(int i=0;i<4;i++){oval(c,-12+i*7,-5,5,6,0xff3a3028);line(c,-10+i*7,4,-7+i*7,4,1,0xffe4c78c);}rect(c,-11,11,23,4,2,0xff9e8659);
            }else if(s.hand==4){
                c.translate(-7,-12);c.rotate((float)Math.sin(time*1.5)*5);
                grad(-10,-19,10,22,0xfff8f2d8,0xffb5c3c0);c.drawRoundRect(-10,-13,10,22,5,5,p);rect(c,-5,-22,10,10,3,0xffe9e9d8);rect(c,-6,-25,12,5,2,0xff9b3446);rect(c,-10,-4,20,19,1,0xff9b3446);
                fill(Color.WHITE);p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));p.setTextAlign(Paint.Align.CENTER);p.setTextSize(5.2f);c.drawText("ЖУХЛОЕ",0,3,p);c.drawText("МОЛОКО",0,9,p);p.setTextAlign(Paint.Align.LEFT);
            }
            c.restore();
        }
        private void drawPerson(Canvas c){
            int skin=s.hero==0?0xffc28c65:0xffad795a, lightSkin=s.hero==0?0xffe8bc92:0xffd8ab85, shade=0xff704a38;
            // original character rendered from layered contours, not a copied character
            int shirt=s.outfit==1?0xff783244:s.hero==0?0xff454a47:0xff314c60, pants=s.outfit==1?0xff242929:s.hero==0?0xff796d52:0xff59636a;
            oval(c,173,93,94,117,0xff182427);
            if(s.hero==1){oval(c,188,42,63,92,0xff242029);oval(c,241,73,10,77,0xff31272a);}
            poly(c,shade,207,112,233,112,235,139,205,139);
            grad(190,130,257,209,shirt,0xff202b31);Path torso=new Path();torso.moveTo(196,125);torso.quadTo(220,143,244,125);torso.quadTo(263,134,265,157);torso.lineTo(252,207);torso.quadTo(220,218,188,207);torso.lineTo(176,157);torso.quadTo(179,135,196,125);torso.close();c.drawPath(torso,p);
            line(c,191,144,177,171,18,shirt);line(c,249,144,263,171,18,shirt);
            line(c,177,171,162,210,17,shade);line(c,263,171,278,210,17,shade);line(c,177,170,162,209,13,skin);line(c,263,170,278,209,13,skin);
            poly(c,pants,189,200,250,200,284,239,265,255,225,231,215,231,174,255,156,240);line(c,170,238,156,283,24,0xff313c3d);line(c,269,238,284,283,24,0xff313c3d);line(c,170,236,156,281,18,pants);line(c,269,236,284,281,18,pants);
            oval(c,139,274,32,21,0xff1b2225);oval(c,272,274,34,21,0xff1b2225);line(c,143,290,169,290,3,0xff918a7a);line(c,276,290,303,290,3,0xff918a7a);
            oval(c,151,202,25,14,lightSkin);oval(c,266,202,25,14,lightSkin);
            oval(c,186,74,13,22,skin);oval(c,241,74,13,22,skin);
            grad(194,50,250,110,lightSkin,skin);c.drawRoundRect(195,51,245,119,22,22,p);
            if(s.hero==0){poly(c,0xff2d2b29,193,78,194,55,203,44,226,43,241,49,248,62,244,74,237,59,209,58,199,76);poly(c,0x663b302c,202,100,213,111,227,111,239,99,235,116,220,122,207,116);}
            else{poly(c,0xff30262b,192,83,190,63,197,47,212,38,230,41,247,53,250,82,243,79,238,60,225,53,210,58,200,80);line(c,245,77,249,122,9,0xff30262b);}
            line(c,203,79,214,77,2.4f,0xff4b3631);line(c,226,77,237,79,2.4f,0xff4b3631);
            oval(c,205,81,9,5,0xffeee1d1);oval(c,227,81,9,5,0xffeee1d1);oval(c,209,81,4,5,0xff394142);oval(c,230,81,4,5,0xff394142);line(c,221,84,219,94,2,shade);line(c,217,96,222,96,1.5f,shade);line(c,213,104,227,104,2,0xff774a45);
            if(s.tattoo){fill(0xff26373a);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);c.drawCircle(168,196,5,p);c.drawCircle(168,196,2,p);c.drawCircle(271,191,4,p);p.setStyle(Paint.Style.FILL);}
        }
    }
}
